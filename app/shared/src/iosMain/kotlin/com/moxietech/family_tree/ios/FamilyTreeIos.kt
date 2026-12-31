package com.moxietech.family_tree.ios

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import app.cash.sqldelight.driver.native.NativeSqliteDriver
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
import io.ktor.client.engine.darwin.Darwin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.Foundation.NSBundle
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIViewController

/**
 * FT-021: the iOS app's session, API client and controller, created once for the process
 * ([MainViewController]). [settings] come from the app's `Info.plist` (`Config.xcconfig`,
 * `family-tree-ios` client).
 *
 * - [start] once, when the root view controller exists.
 * - The sign-in sheet hands its redirect to the sign-in ([IosBridge.onRedirect]); a sheet
 *   closed without one is a cancelled sign-in ([SessionManager.abandonRedirect], which only
 *   acts while waiting for the sheet).
 * - [onBack] (the edge-swipe back gesture) closes an open pane, then goes back a route.
 */
class FamilyTreeIos internal constructor(val settings: NativeAppConfig) {
    private val scope = MainScope()
    private val keychain = Keychain(KEYCHAIN_SERVICE).also(::forgetPreviousInstall)
    val bridge = IosBridge(settings.redirectUri, keychain)
    private val http = HttpClient(Darwin)

    private val session: SessionManager? =
        if (settings.isUsable) SessionManager(settings.config, bridge, http, scope, store = SecretSessionStore(keychain)) else null

    /**
     * FT-022: what was read while online stays readable offline. The database is in the app's
     * Caches directory, which isn't backed up (the system may also empty it when space runs out).
     */
    private val offline = OfflineCache(
        driver = NativeSqliteDriver(OfflineDatabase.Schema, OfflineCache.DATABASE_NAME, onConfiguration = { configuration ->
            val caches = NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).firstOrNull() as? String
            configuration.copy(extendedConfig = configuration.extendedConfig.copy(basePath = caches))
        }),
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
            transfer = HttpMediaTransfer(HttpClient(Darwin)),
            offline = offline,
        )
    }

    private var started = false

    init {
        bridge.onRedirect = { url ->
            if (settings.isRedirect(url) && session?.expectsRedirect != false) {
                bridge.deliverRedirect(url)
                session?.let { scope.launch { it.start() } }
            }
        }
        bridge.onCancelled = { session?.abandonRedirect() }
    }

    fun start(viewController: UIViewController) {
        bridge.attach(viewController)
        if (started) return
        started = true
        controller?.start()
    }

    fun onBack(): Boolean = controller?.closeTopPane() == true || bridge.back()

    internal companion object {
        const val KEYCHAIN_SERVICE = "com.moxietech.family_tree"
        private const val INSTALLED_KEY = "familyTree.installed"

        /** The settings `Info.plist` carries (from `Config.xcconfig`); missing keys read as blank. */
        fun settingsFromBundle(): NativeAppConfig {
            fun value(key: String) = (NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String).orEmpty().trim()
            return NativeAppConfig(
                issuer = value("FamilyTreeOidcIssuer"),
                clientId = value("FamilyTreeOidcClientId"),
                apiBaseUrl = value("FamilyTreeApiBaseUrl"),
                redirectUri = value("FamilyTreeOAuthRedirectUri"),
            )
        }

        /**
         * Keychain items outlive an uninstall, unlike the app's defaults: on the first launch
         * after an install, a session left by an earlier install is forgotten.
         */
        private fun forgetPreviousInstall(keychain: Keychain) {
            val defaults = NSUserDefaults.standardUserDefaults
            if (defaults.boolForKey(INSTALLED_KEY)) return
            runCatching { keychain.clearAll() }
            defaults.setBool(true, forKey = INSTALLED_KEY)
        }
    }
}

/** FT-021: the iOS app's root: the shared app with the back gesture, or the configuration error. */
@OptIn(ExperimentalComposeUiApi::class)
@Suppress("DEPRECATION") // BackHandler: NavigationEventHandler isn't a direct dependency yet.
@Composable
fun FamilyTreeIosApp(app: FamilyTreeIos) {
    val controller = app.controller
    if (controller != null) {
        BackHandler { app.onBack() }
        FamilyTreeApp(controller)
    } else {
        FamilyTreeTheme {
            Surface(Modifier.fillMaxSize(), color = Palette.background) { MessagePane(Res.string.config_error) }
        }
    }
}
