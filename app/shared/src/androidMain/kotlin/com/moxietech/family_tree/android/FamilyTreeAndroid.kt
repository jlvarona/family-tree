package com.moxietech.family_tree.android

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.moxietech.family_tree.auth.SessionManager
import com.moxietech.family_tree.auth.WebAppConfig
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
import kotlinx.coroutines.launch

/**
 * FT-020: the Android client's settings, from the app module's build configuration.
 * [redirectUri] is the custom-scheme redirect registered for the `family-tree-android`
 * Keycloak client and the activity's intent filter; [config] must name the API explicitly
 * (an app has no origin) and pass [WebAppConfig.isUsable] (HTTPS, or HTTP on loopback).
 */
class AndroidAppConfig(val issuer: String, val clientId: String, val apiBaseUrl: String, val redirectUri: String) {
    val config: WebAppConfig get() = WebAppConfig(issuer = issuer, clientId = clientId, apiBaseUrl = apiBaseUrl)

    val isUsable: Boolean get() = apiBaseUrl.isNotBlank() && redirectUri.isNotBlank() && config.isUsable()
}

/**
 * FT-020: the Android app's session, API client and controller, kept across configuration
 * changes by the app module (a ViewModel owns it and its [scope]). The activity is a thin
 * entry point that forwards its intents, resumes, Back presses and picker results here.
 *
 * - [start] once, with the launching intent's data (a sign-in redirect, if the process was
 *   stopped while the browser was open), before the controller reads the URL.
 * - [onNewIntent] hands a redirect to the sign-in; [onResumed] treats a return to the app
 *   without one, while a sign-in was under way, as a cancelled sign-in.
 * - [onBack] closes an open pane, then goes back a route; false means leave the app.
 */
class FamilyTreeAndroid(context: Context, val settings: AndroidAppConfig, private val scope: CoroutineScope) {
    private val appContext = context.applicationContext
    private val secure = SecureStore(appContext)
    val bridge = AndroidBridge(settings.redirectUri, appContext, secure)
    private val http = HttpClient(OkHttp)

    private val session: SessionManager? =
        if (settings.isUsable) SessionManager(settings.config, bridge, http, scope, store = AndroidSessionStore(secure)) else null

    /** Null when the build's settings aren't usable; the app then shows the configuration error. */
    val controller: FamilyTreeController? = session?.let {
        FamilyTreeController(
            session = it,
            api = HttpFamilyTreeApi(http, settings.apiBaseUrl, it),
            bridge = bridge,
            scope = scope,
            // FT-008: image bytes go straight to the object store, never with the session token.
            transfer = HttpMediaTransfer(HttpClient(OkHttp)),
        )
    }

    private var started = false
    private var redirectDelivered = false

    fun start(intentData: Uri?) {
        // Already running (a recreated activity): its old intent must never be replayed.
        if (started) return
        started = true
        val controller = controller ?: return
        if (deliver(intentData)) redirectDelivered = true
        controller.start()
    }

    fun onNewIntent(data: Uri?) {
        if (!deliver(data)) return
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

    fun attach(activity: Activity, launchPicker: () -> Unit) = bridge.attach(activity, launchPicker)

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

    private fun deliver(data: Uri?): Boolean {
        val url = data?.toString() ?: return false
        if (!isRedirect(url, settings.redirectUri)) return false
        bridge.deliverRedirect(url)
        return true
    }
}

/** Whether [url] is [redirectUri] itself, with only a query or fragment after it. */
internal fun isRedirect(url: String, redirectUri: String): Boolean =
    url == redirectUri || url.startsWith("$redirectUri#") || url.startsWith("$redirectUri?")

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
