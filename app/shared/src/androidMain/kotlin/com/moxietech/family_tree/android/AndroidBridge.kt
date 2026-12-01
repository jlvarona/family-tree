package com.moxietech.family_tree.android

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.browser.customtabs.CustomTabsIntent
import com.moxietech.family_tree.auth.BrowserBridge
import com.moxietech.family_tree.auth.BrowserFeatureException
import com.moxietech.family_tree.auth.PickedFile
import com.moxietech.family_tree.navigation.AppHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * FT-020: the [BrowserBridge] of the Android app, so the controller and the sign-in run
 * unchanged from the web:
 * - URLs and history come from [AppHistory] (no address bar; the system Back button walks
 *   it, [back]); the base is the app's OAuth redirect URI.
 * - What the web keeps in sessionStorage is kept encrypted in [SecureStore], so a sign-in
 *   started before the process was stopped (while the browser was open) can still finish.
 * - [navigate] opens Keycloak (sign-in, sign-out) in a Chrome Custom Tab; the redirect
 *   comes back to the activity, which hands it to [deliverRedirect].
 * - Random bytes from [SecureRandom], SHA-256 from [MessageDigest].
 * - [pickFile] opens the system photo picker through the activity ([attach]).
 */
class AndroidBridge internal constructor(
    redirectUri: String,
    private val context: Context,
    private val secure: SecureStore,
) : BrowserBridge {
    private val history = AppHistory(redirectUri)
    private val listeners = mutableListOf<() -> Unit>()
    private val random = SecureRandom()
    private var activity: Activity? = null
    private var launchPicker: (() -> Unit)? = null
    private var pendingPick: PickRequest? = null

    override val origin: String = redirectUri

    /** The current activity, which opens Custom Tabs and the photo picker; [detach] when it goes. */
    fun attach(activity: Activity, launchPicker: () -> Unit) {
        this.activity = activity
        this.launchPicker = launchPicker
    }

    fun detach(activity: Activity) {
        if (this.activity === activity) {
            this.activity = null
            launchPicker = null
        }
    }

    override fun currentUrl(): String = history.currentUrl()

    override fun replaceUrl(url: String) = history.replace(url)

    override fun navigate(url: String) {
        val uri = Uri.parse(url)
        val current = activity
        if (current != null) {
            try {
                CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(current, uri)
                return
            } catch (e: ActivityNotFoundException) {
                // No browser supports Custom Tabs: open it in whatever handles the link.
            }
        }
        val view = Intent(Intent.ACTION_VIEW, uri).apply { if (current == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        (current ?: context).startActivity(view)
    }

    override fun setHash(hash: String) = history.push(hash)

    override fun onHashChange(listener: () -> Unit) {
        listeners += listener
    }

    /** The system Back button: the previous route, or false when there is none (leave the app). */
    fun back(): Boolean {
        if (!history.back()) return false
        listeners.forEach { it() }
        return true
    }

    /** An OAuth redirect delivered to the activity, presented as the current URL until the sign-in consumes it. */
    fun deliverRedirect(url: String) = history.deliverRedirect(url)

    override fun sessionGet(key: String): String? = try {
        secure.get(key)
    } catch (e: Exception) {
        throw BrowserFeatureException("secure storage")
    }

    override fun sessionSet(key: String, value: String) = try {
        secure.put(key, value)
    } catch (e: Exception) {
        throw BrowserFeatureException("secure storage")
    }

    override fun sessionRemove(key: String) {
        runCatching { secure.remove(key) }
    }

    override fun randomBytes(count: Int): ByteArray = ByteArray(count).also(random::nextBytes)

    override suspend fun sha256(text: String): ByteArray = MessageDigest.getInstance("SHA-256").digest(text.encodeToByteArray())

    override fun pickFile(accept: List<String>, maxBytes: Long, onPicked: (PickedFile) -> Unit) {
        val launch = launchPicker ?: return
        pendingPick = PickRequest(accept, maxBytes, onPicked)
        launch()
    }

    /**
     * The photo picker's answer: [uri] is null when the user cancelled. Read on IO through
     * [readPicked], so a provider that fails reports an unreadable file instead of throwing.
     */
    suspend fun deliverPick(uri: Uri?, resolver: ContentResolver) {
        val request = pendingPick ?: return
        pendingPick = null
        if (uri == null) return
        val picked = withContext(Dispatchers.IO) { readPicked(ResolverSource(resolver, uri), request.accept, request.maxBytes) }
        request.onPicked(picked)
    }

    private class PickRequest(val accept: List<String>, val maxBytes: Long, val onPicked: (PickedFile) -> Unit)

    /** A picked URI through its content provider. */
    private class ResolverSource(private val resolver: ContentResolver, private val uri: Uri) : PickedSource {
        override fun contentType(): String = resolver.getType(uri).orEmpty()

        override fun size(): Long = resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
        } ?: -1L

        override fun open(): InputStream =
            resolver.openInputStream(uri) ?: throw java.io.FileNotFoundException("The picked photo can't be opened")
    }
}

/** FT-020: what [readPicked] needs from a picked file; each call may throw (the provider failed). */
internal interface PickedSource {
    fun contentType(): String

    /** The reported size in bytes, or -1 when the provider doesn't say. */
    fun size(): Long

    fun open(): InputStream
}

/**
 * FT-020: a picked file as the controller expects it. Like the browser, the bytes are read
 * only when the reported size is within [maxBytes] and the type is one of [accept], and
 * reading gives null if the content turns out larger than reported. A provider that fails
 * (an unreadable URI, a cloud file that can't be downloaded) gives a file marked
 * [PickedFile.readFailed] instead of an exception; cancellation still propagates.
 */
internal fun readPicked(source: PickedSource, accept: List<String>, maxBytes: Long): PickedFile = try {
    val type = source.contentType()
    val size = source.size()
    val readable = size in 0..maxBytes && type in accept
    val bytes = if (readable) source.open().use { it.readAtMost(maxBytes) } else null
    PickedFile(type, size, bytes)
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    PickedFile(contentType = "", size = -1, bytes = null, readFailed = true)
}

/** The stream's bytes, or null when it holds more than [max]. */
internal fun InputStream.readAtMost(max: Long): ByteArray? {
    val bytes = readNBytesCompat(max + 1)
    return if (bytes.size > max) null else bytes
}

private fun InputStream.readNBytesCompat(limit: Long): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (total < limit) {
        val read = read(buffer, 0, minOf(buffer.size.toLong(), limit - total).toInt())
        if (read < 0) break
        out.write(buffer, 0, read)
        total += read
    }
    return out.toByteArray()
}
