package com.moxietech.family_tree.auth

import io.ktor.http.Parameters
import io.ktor.http.parseQueryString

/**
 * The few browser facilities the web workflow needs, behind an interface so the
 * sign-in, routing and state code stays in common code and is unit tested with
 * a fake. The js and wasmJs targets implement it over `window` (webMain
 * `WindowBridge`).
 *
 * Only short-lived values go into sessionStorage (per tab, cleared when the tab
 * closes): the one-time sign-in request (state, PKCE verifier, nonce, return
 * route) and a flag that this tab was signed in. Tokens are kept in memory only.
 *
 * Storage and crypto methods throw [BrowserFeatureException] when the browser
 * refuses them (blocked site data, an insecure context); the session turns that
 * into a recoverable, localized sign-in error.
 */
interface BrowserBridge {
    /** `location.origin`, e.g. `http://localhost:3000`. */
    val origin: String

    /** `location.href`. */
    fun currentUrl(): String

    /** `history.replaceState` to [url] (same origin), without reloading. */
    fun replaceUrl(url: String)

    /** Full-page navigation to [url] (the identity provider). */
    fun navigate(url: String)

    /** Sets `location.hash` (without the leading `#`), adding a history entry. */
    fun setHash(hash: String)

    /** Calls [listener] whenever `location.hash` changes (back/forward, typed URL). */
    fun onHashChange(listener: () -> Unit)

    /**
     * FT-116: true when the platform's own Back is the browser's history (the web), so an
     * open editor, pane or selection keeps one history entry of its own and browser Back
     * unwinds it before leaving the screen. The apps call `FamilyTreeController.closeTopPane`
     * from their Back instead, so the default is false.
     */
    val unwindsWithHistory: Boolean get() = false

    /** FT-116: `history.back()`, used only to remove the controller's own history entry. */
    fun historyBack() = Unit

    /**
     * FT-116: while [on], reloading or closing the tab asks first (the browser's own
     * "Leave site?" prompt); set while a relationship draft has unsaved changes.
     */
    fun setLeaveWarning(on: Boolean) = Unit

    /**
     * FT-116: says [text] to a screen reader politely. The apps' live regions do that
     * themselves; Compose's web DOM mirror (1.12) doesn't carry them, so the web writes the
     * text to a hidden `aria-live` element.
     */
    fun announce(text: String) = Unit

    fun sessionGet(key: String): String?

    fun sessionSet(key: String, value: String)

    /** Never throws: removing is best effort, so clean-up paths can't fail. */
    fun sessionRemove(key: String)

    /**
     * FT-133: a display preference remembered on this device or browser across sessions and
     * sign-ins (never account data). The apps' session stores already outlive the process, so
     * they keep it there; the web overrides this with `localStorage`. Null when unset or
     * unreadable: a preference never fails a page.
     */
    fun preferenceGet(key: String): String? = runCatching { sessionGet(key) }.getOrNull()

    /** FT-133: remembers [preferenceGet]'s value; best effort, never throws. */
    fun preferenceSet(key: String, value: String) {
        runCatching { sessionSet(key, value) }
    }

    /** Cryptographically secure random bytes (`crypto.getRandomValues`). */
    fun randomBytes(count: Int): ByteArray

    /** SHA-256 of the UTF-8 bytes of [text], from Web Crypto (`crypto.subtle.digest`). */
    suspend fun sha256(text: String): ByteArray

    /**
     * FT-008: opens the browser's file chooser for one file of the [accept] MIME types.
     * Must be called straight from a click handler (browsers require a user gesture).
     * [onPicked] runs later with the file, or not at all if the user cancels.
     *
     * The file's bytes are read only when its reported size is at most [maxBytes] and its
     * type is one of [accept]; otherwise [PickedFile.bytes] is null and nothing of the
     * file is opened, so an oversized selection is refused without allocating it. The
     * default (non-browser platforms) never offers a file.
     */
    fun pickFile(accept: List<String>, maxBytes: Long, onPicked: (PickedFile) -> Unit) = Unit

    /** FT-023: true when [takePhoto] can open a camera (the mobile apps on a device that has one). */
    val canTakePhoto: Boolean get() = false

    /**
     * FT-023: opens the camera for one photo. [onTaken] runs later with the photo as a JPEG
     * downscaled to [CameraPhoto.MAX_EDGE] (read like [pickFile]: bytes only within [maxBytes],
     * [PickedFile.readFailed] when it can't be read), or not at all if the user cancels. Nothing
     * is kept on the device. The default (no camera) does nothing.
     */
    fun takePhoto(maxBytes: Long, onTaken: (PickedFile) -> Unit) = Unit
}

/**
 * A file the user chose: its browser-reported MIME type and size, and its bytes when
 * they were read (within the size cap and an accepted type), else null.
 */
class PickedFile(
    val contentType: String,
    val size: Long,
    val bytes: ByteArray?,
    /** FT-020: the platform couldn't read the file (a provider failed to open or download it). */
    val readFailed: Boolean = false,
)

class BrowserFeatureException(feature: String) : Exception("Browser feature unavailable: $feature")

/**
 * A URL split at `?` and `#` without decoding anything; [query] and
 * [fragmentParameters] are decoded by Ktor's `parseQueryString`.
 */
internal class UrlParts(url: String) {
    /** Everything before `?` or `#`: origin and path, used as the redirect URI. */
    val base: String
    val query: String
    val fragment: String

    init {
        val beforeHash = url.substringBefore('#')
        fragment = if ('#' in url) url.substringAfter('#') else ""
        base = beforeHash.substringBefore('?')
        query = if ('?' in beforeHash) beforeHash.substringAfter('?') else ""
    }

    val queryParameters: Parameters get() = parseQueryString(query)

    /** The fragment read as `key=value&…`, for an authorization response in fragment mode. */
    val fragmentParameters: Parameters get() = parseQueryString(fragment)

    /** True when the fragment is an app route (`#/…`) rather than a sign-in response. */
    val fragmentIsRoute: Boolean get() = fragment.isEmpty() || fragment.startsWith('/')
}
