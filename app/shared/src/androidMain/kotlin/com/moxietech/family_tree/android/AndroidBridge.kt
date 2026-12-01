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
     * The photo picker's answer: [uri] is null when the user cancelled. Like the browser, the
     * bytes are read only when the reported size is within the cap and the type is accepted;
     * reading stops (and gives null) if the content turns out larger than reported.
     */
    suspend fun deliverPick(uri: Uri?, resolver: ContentResolver) {
        val request = pendingPick ?: return
        pendingPick = null
        if (uri == null) return
        val picked = withContext(Dispatchers.IO) {
            val type = resolver.getType(uri).orEmpty()
            val size = resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
            } ?: -1L
            val readable = size in 0..request.maxBytes && type in request.accept
            val bytes = if (readable) resolver.openInputStream(uri)?.use { it.readAtMost(request.maxBytes) } else null
            PickedFile(type, size, bytes)
        }
        request.onPicked(picked)
    }

    private class PickRequest(val accept: List<String>, val maxBytes: Long, val onPicked: (PickedFile) -> Unit)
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
