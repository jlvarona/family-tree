package com.moxietech.family_tree.android

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.FileProvider
import com.moxietech.family_tree.auth.BrowserBridge
import com.moxietech.family_tree.auth.BrowserFeatureException
import com.moxietech.family_tree.auth.PickedFile
import com.moxietech.family_tree.auth.PickedSource
import com.moxietech.family_tree.auth.readPicked
import com.moxietech.family_tree.navigation.AppHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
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
 * - [takePhoto] (FT-023) asks the system camera app for one photo, written to [CameraCapture]'s
 *   private file through a `FileProvider` grant; the app itself needs no camera permission.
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
    private var launchCamera: ((Uri) -> Unit)? = null
    private var pendingPick: PickRequest? = null
    private var pendingPhoto: PhotoRequest? = null
    private val capture = CameraCapture(File(context.cacheDir, CameraCapture.DIRECTORY))

    override val origin: String = redirectUri

    /** The current activity, which opens Custom Tabs, the photo picker and the camera; [detach] when it goes. */
    fun attach(activity: Activity, launchPicker: () -> Unit, launchCamera: (Uri) -> Unit) {
        this.activity = activity
        this.launchPicker = launchPicker
        this.launchCamera = launchCamera
    }

    fun detach(activity: Activity) {
        if (this.activity === activity) {
            this.activity = null
            launchPicker = null
            launchCamera = null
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

    /**
     * FT-023: a device with a camera and an app that takes pictures for others (`<queries>` in the
     * app's manifest makes the camera app visible on Android 11 and later).
     */
    override val canTakePhoto: Boolean by lazy {
        val packages = context.packageManager
        packages.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) &&
            Intent(MediaStore.ACTION_IMAGE_CAPTURE).resolveActivity(packages) != null
    }

    override fun takePhoto(maxBytes: Long, onTaken: (PickedFile) -> Unit) {
        val launch = launchCamera ?: return
        var target: File? = null
        try {
            val file = capture.newTarget().also { target = it }
            pendingPhoto = PhotoRequest(file, maxBytes, onTaken)
            launch(FileProvider.getUriForFile(context, cameraAuthority(context), file))
        } catch (e: Exception) {
            // No camera app after all, or the file can't be prepared: nothing opens.
            pendingPhoto = null
            target?.let(capture::discard)
        }
    }

    /**
     * The camera app's answer ([saved] is false when the user cancelled). The request's own file
     * is read and downscaled on IO, then deleted; no other shot's file is touched. A result for a
     * request this process didn't make (it was stopped while the camera was open) is dropped, and
     * its file is removed by the next shot as no shot owns it.
     */
    suspend fun deliverPhoto(saved: Boolean) {
        val request = pendingPhoto ?: return
        pendingPhoto = null
        if (!saved) {
            withContext(Dispatchers.IO) { capture.discard(request.file) }
            return
        }
        val photo = withContext(Dispatchers.IO) { capture.read(request.file, request.maxBytes) }
        request.onTaken(photo)
    }

    private class PhotoRequest(val file: File, val maxBytes: Long, val onTaken: (PickedFile) -> Unit)

    private class PickRequest(val accept: List<String>, val maxBytes: Long, val onPicked: (PickedFile) -> Unit)

    /** A picked URI through its content provider. */
    private class ResolverSource(private val resolver: ContentResolver, private val uri: Uri) : PickedSource {
        override fun contentType(): String = resolver.getType(uri).orEmpty()

        override fun size(): Long = resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
        } ?: -1L

        override fun read(maxBytes: Long): ByteArray? =
            (resolver.openInputStream(uri) ?: throw java.io.FileNotFoundException("The picked photo can't be opened"))
                .use { it.readAtMost(maxBytes) }
    }
}

/** FT-023: the `FileProvider` authority the app module's manifest declares for camera photos. */
internal fun cameraAuthority(context: Context): String = context.packageName + ".camera"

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
