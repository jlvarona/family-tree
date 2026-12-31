package com.moxietech.family_tree.android

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.moxietech.family_tree.auth.NativeAppConfig
import com.moxietech.family_tree.auth.SecretSessionStore
import com.moxietech.family_tree.auth.SessionManager
import com.moxietech.family_tree.cache.CachingFamilyTreeApi
import com.moxietech.family_tree.cache.OfflineCache
import com.moxietech.family_tree.cache.db.OfflineDatabase
import com.moxietech.family_tree.client.HttpFamilyTreeApi
import com.moxietech.family_tree.client.HttpMediaTransfer
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.ui.FamilyTreeApp
import com.moxietech.family_tree.ui.FamilyTreeTheme
import com.moxietech.family_tree.ui.MessagePane
import com.moxietech.family_tree.ui.Palette
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.config_error
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * FT-020: the Android app's session, API client and controller, kept across configuration
 * changes by the app module (a ViewModel owns it and its [scope]); [settings] come from the
 * app module's build configuration (`family-tree-android` client). The activity is a thin
 * entry point that forwards its intents, resumes, Back presses and picker results here.
 *
 * - [start] once, with the launching intent's data (a sign-in redirect, if the process was
 *   stopped while the browser was open), before the controller reads the URL.
 * - [onNewIntent] hands a redirect to the sign-in; [onResumed] treats a return to the app
 *   without one, while a sign-in was under way, as a cancelled sign-in.
 * - [onBack] closes an open pane, then goes back a route; false means leave the app.
 * - [backAvailable] says when [onBack] has something to do (FT-117, predictive Back).
 */
class FamilyTreeAndroid(context: Context, val settings: NativeAppConfig, private val scope: CoroutineScope) {
    private val appContext = context.applicationContext
    private val secure = SecureStore(appContext)
    val bridge = AndroidBridge(settings.redirectUri, appContext, secure)
    private val http = HttpClient(OkHttp)

    private val session: SessionManager? =
        if (settings.isUsable) SessionManager(settings.config, bridge, http, scope, store = SecretSessionStore(secure)) else null

    /** FT-022: what was read while online stays readable offline (app-private; backup is off). */
    private val offline = OfflineCache(
        driver = AndroidSqliteDriver(OfflineDatabase.Schema, appContext, OfflineCache.DATABASE_NAME),
        io = Dispatchers.IO,
        scope = scope,
    )

    /** Null when the build's settings aren't usable; the app then shows the configuration error. */
    val controller: FamilyTreeController? = session?.let {
        FamilyTreeController(
            session = it,
            api = CachingFamilyTreeApi(HttpFamilyTreeApi(http, settings.apiBaseUrl, it), offline),
            bridge = bridge,
            scope = scope,
            // FT-008: image bytes go straight to the object store, never with the session token.
            transfer = HttpMediaTransfer(HttpClient(OkHttp)),
            offline = offline,
        )
    }

    private var started = false
    private var redirectDelivered = false

    fun start(intentData: Uri?) {
        // Already running (a recreated activity): its old intent must never be replayed.
        if (started) return
        started = true
        // FT-023: a camera photo whose result never came back (the app was stopped meanwhile).
        scope.launch {
            try {
                bridge.discardCameraLeftovers()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Best effort: the next shot removes leftovers again.
            }
        }
        val controller = controller ?: return
        if (deliver(intentData)) redirectDelivered = true
        controller.start()
    }

    fun onNewIntent(data: Uri?) {
        // FT-160: signed in and waiting for nothing: not ours, and not worth losing the page for.
        if (session?.expectsRedirect == false || !deliver(data)) return
        redirectDelivered = true
        session?.let { scope.launch { it.start() } }
    }

    fun onResumed() {
        if (redirectDelivered) {
            redirectDelivered = false
        } else {
            session?.abandonRedirect()
        }
    }

    fun onBack(): Boolean = controller?.closeTopPane() == true || bridge.back()

    /**
     * FT-117: true while Back has something to do in the app: something open to close (the
     * editor, a search, a confirmation, a pane, a selection) or an earlier route. The activity
     * handles Back only then, so otherwise Android's own (predictive) Back leaves the app.
     * Every history change comes with a route change, so the state is what to watch.
     */
    val backAvailable: Flow<Boolean> = controller?.let { c ->
        c.state.map { c.hasOpenLayer(it) || bridge.canGoBack }.distinctUntilChanged()
    } ?: flowOf(false)

    fun attach(activity: Activity, launchPicker: () -> Unit, launchCamera: (Uri) -> Unit) = bridge.attach(activity, launchPicker, launchCamera)

    fun detach(activity: Activity) = bridge.detach(activity)

    fun onPhotoPicked(uri: Uri?) {
        // readPicked turns provider failures into an unreadable file; this catch is the last
        // resort, so nothing from the picker can take the app down (cancellation passes).
        scope.launch {
            try {
                bridge.deliverPick(uri, appContext.contentResolver)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Dropped: the photo control stays as it was and the user can pick again.
            }
        }
    }

    /** FT-023: the camera app's answer; the photo file is deleted whatever happens. */
    fun onPhotoTaken(saved: Boolean) {
        // Claimed here, in the activity-result callback, before any coroutine or thread switch:
        // a shot started afterwards is a new one and never receives this result.
        val claim = bridge.claimPhoto(saved)
        scope.launch {
            try {
                bridge.deliverPhoto(claim)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Dropped like a failed pick: the photo control stays as it was.
            }
        }
    }

    private fun deliver(data: Uri?): Boolean {
        val url = data?.toString() ?: return false
        if (!settings.isRedirect(url)) return false
        bridge.deliverRedirect(url)
        return true
    }
}

/** FT-020: the Android app's root: the shared app, or the configuration error. */
@Composable
fun FamilyTreeAndroidApp(app: FamilyTreeAndroid) {
    val controller = app.controller
    if (controller != null) {
        FamilyTreeApp(controller)
    } else {
        FamilyTreeTheme {
            Surface(Modifier.fillMaxSize(), color = Palette.background) { MessagePane(Res.string.config_error) }
        }
    }
}
