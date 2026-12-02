@file:OptIn(ExperimentalForeignApi::class)

package com.moxietech.family_tree.ios

import com.moxietech.family_tree.auth.BrowserBridge
import com.moxietech.family_tree.auth.BrowserFeatureException
import com.moxietech.family_tree.auth.PickedFile
import com.moxietech.family_tree.auth.PickedSource
import com.moxietech.family_tree.auth.readPicked
import com.moxietech.family_tree.navigation.AppHistory
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.usePinned
import platform.AuthenticationServices.ASPresentationAnchor
import platform.AuthenticationServices.ASWebAuthenticationPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * FT-021: the [BrowserBridge] of the iOS app, so the controller and the sign-in run unchanged
 * from the web and Android:
 * - URLs and history come from [AppHistory] (no address bar); the base is the app's OAuth
 *   redirect URI. [back] walks it (the edge-swipe back gesture).
 * - What the web keeps in sessionStorage is kept in the [Keychain].
 * - [navigate] opens Keycloak (sign-in, sign-out) in an `ASWebAuthenticationSession` sheet,
 *   which hands the redirect back to [onRedirect], or reports a closed sheet to [onCancelled].
 * - Random bytes from `SecRandomCopyBytes`, SHA-256 from CommonCrypto.
 * - [pickFile] opens the system photo picker (`PHPickerViewController`, images only).
 * - [takePhoto] (FT-023) opens the camera ([IosCamera]).
 *
 * Everything here runs on the main thread; platform callbacks are moved onto it.
 */
class IosBridge internal constructor(
    private val redirectUri: String,
    private val keychain: Keychain,
) : BrowserBridge {
    private val history = AppHistory(redirectUri)
    private val listeners = mutableListOf<() -> Unit>()
    private var viewController: UIViewController? = null

    // Held while their sheet is open: the system keeps only weak references to them.
    private var authSession: ASWebAuthenticationSession? = null
    private val anchor = AnchorProvider { viewController?.view?.window }
    private var pickerDelegate: PickerDelegate? = null
    private val camera = IosCamera()

    /** The redirect URL from the sign-in sheet (sign-in or sign-out finished). */
    var onRedirect: (String) -> Unit = {}

    /** The sheet was closed, or failed, without a redirect. */
    var onCancelled: () -> Unit = {}

    override val origin: String = redirectUri

    /** The app's root view controller, which presents the sign-in sheet and the photo picker. */
    fun attach(viewController: UIViewController) {
        this.viewController = viewController
    }

    override fun currentUrl(): String = history.currentUrl()

    override fun replaceUrl(url: String) = history.replace(url)

    override fun navigate(url: String) {
        val target = NSURL.URLWithString(url) ?: return onCancelled()
        authSession?.cancel()
        val session = ASWebAuthenticationSession(
            uRL = target,
            callbackURLScheme = redirectUri.substringBefore(':'),
            completionHandler = { callback: NSURL?, _: NSError? ->
                val redirect = callback?.absoluteString
                dispatch_async(dispatch_get_main_queue()) {
                    authSession = null
                    if (redirect != null) onRedirect(redirect) else onCancelled()
                }
            },
        )
        session.presentationContextProvider = anchor
        // Shares the Keycloak session with Safari, so sign-out in the sheet ends it there too.
        session.prefersEphemeralWebBrowserSession = false
        authSession = session
        if (!session.start()) {
            authSession = null
            onCancelled()
        }
    }

    override fun setHash(hash: String) = history.push(hash)

    override fun onHashChange(listener: () -> Unit) {
        listeners += listener
    }

    /** The back gesture: the previous route, or false when there is none. */
    fun back(): Boolean {
        if (!history.back()) return false
        listeners.forEach { it() }
        return true
    }

    /** An OAuth redirect from the sheet, presented as the current URL until the sign-in consumes it. */
    fun deliverRedirect(url: String) = history.deliverRedirect(url)

    override fun sessionGet(key: String): String? = keychain.get(key)

    override fun sessionSet(key: String, value: String) = try {
        keychain.put(key, value)
    } catch (e: Exception) {
        throw BrowserFeatureException("keychain")
    }

    override fun sessionRemove(key: String) {
        runCatching { keychain.remove(key) }
    }

    override fun randomBytes(count: Int): ByteArray {
        val bytes = ByteArray(count)
        if (count == 0) return bytes
        val status = bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, count.convert(), it.addressOf(0)) }
        if (status != errSecSuccess) throw BrowserFeatureException("secure random")
        return bytes
    }

    override suspend fun sha256(text: String): ByteArray = memScoped {
        val input = text.encodeToByteArray()
        val digest = allocArray<UByteVar>(CC_SHA256_DIGEST_LENGTH)
        if (input.isEmpty()) {
            CC_SHA256(null, 0u, digest)
        } else {
            input.usePinned { CC_SHA256(it.addressOf(0), input.size.convert(), digest) }
        }
        digest.readBytes(CC_SHA256_DIGEST_LENGTH)
    }

    override fun pickFile(accept: List<String>, maxBytes: Long, onPicked: (PickedFile) -> Unit) {
        val presenter = viewController ?: return
        val configuration = PHPickerConfiguration().apply {
            filter = PHPickerFilter.imagesFilter
            selectionLimit = 1
        }
        val delegate = PickerDelegate { result ->
            pickerDelegate = null
            if (result != null) deliverPick(result, accept, maxBytes, onPicked)
        }
        pickerDelegate = delegate
        val picker = PHPickerViewController(configuration = configuration)
        picker.delegate = delegate
        presenter.presentViewController(picker, animated = true, completion = null)
    }

    /** FT-023: a device with a camera (not the simulator). */
    override val canTakePhoto: Boolean get() = camera.isAvailable

    override fun takePhoto(maxBytes: Long, onTaken: (PickedFile) -> Unit) {
        val presenter = viewController ?: return
        camera.open(presenter, maxBytes, onTaken)
    }

    /**
     * Reads the picked item through a file representation, on the item provider's queue, through
     * [readPicked] (size and type first; failures give an unreadable file), then hands the result
     * to [onPicked] on the main thread. A JPEG or PNG is sent as it is; any other image (an iPhone
     * HEIC photo) is converted to JPEG, the format the server accepts.
     */
    private fun deliverPick(result: PHPickerResult, accept: List<String>, maxBytes: Long, onPicked: (PickedFile) -> Unit) {
        val provider = result.itemProvider
        val direct = PHOTO_FORMATS.firstOrNull { (uti, mime) -> mime in accept && provider.hasItemConformingToTypeIdentifier(uti) }
        val uti = direct?.first ?: ANY_IMAGE.takeIf { JPEG in accept && provider.hasItemConformingToTypeIdentifier(it) }
        if (uti == null) {
            // Not an image the server can take: reported as unsupported, nothing is read.
            onPicked(PickedFile(contentType = "", size = 0, bytes = null))
            return
        }
        provider.loadFileRepresentationForTypeIdentifier(uti) { url: NSURL?, _: NSError? ->
            // The file exists only during this callback, so it is read here.
            val source = if (direct != null) FileSource(url, direct.second) else ConvertedSource(url, maxBytes)
            val picked = readPicked(source, accept, maxBytes)
            dispatch_async(dispatch_get_main_queue()) { onPicked(picked) }
        }
    }

    /** A picked JPEG or PNG's temporary file. */
    private class FileSource(private val url: NSURL?, private val type: String) : PickedSource {
        override fun contentType(): String = type

        override fun size(): Long = fileSize(url)

        override fun read(maxBytes: Long): ByteArray? {
            val data = url?.let { NSData.dataWithContentsOfURL(it) } ?: throw IllegalStateException("The picked photo can't be read")
            return if (data.length.toLong() > maxBytes) null else data.toByteArray()
        }
    }

    /**
     * Another image format, converted to JPEG. Only a file within [maxBytes] is decoded; its
     * size is then the converted JPEG's, so the controller checks and uploads what it sends.
     */
    private class ConvertedSource(private val url: NSURL?, private val maxBytes: Long) : PickedSource {
        private val jpeg: ByteArray? by lazy {
            val original = fileSize(url)
            if (original !in 0..maxBytes) return@lazy null
            val image = UIImage(contentsOfFile = url?.path ?: throw IllegalStateException("The picked photo has no file"))
            val data = UIImageJPEGRepresentation(image, JPEG_QUALITY) ?: throw IllegalStateException("The picked photo can't be converted")
            data.toByteArray()
        }

        override fun contentType(): String = JPEG

        // Too large before converting: reported by the original size, never decoded.
        override fun size(): Long = jpeg?.size?.toLong() ?: fileSize(url)

        override fun read(maxBytes: Long): ByteArray? = jpeg?.takeIf { it.size <= maxBytes }
    }

    private class AnchorProvider(private val window: () -> UIWindow?) :
        NSObject(),
        ASWebAuthenticationPresentationContextProvidingProtocol {
        override fun presentationAnchorForWebAuthenticationSession(session: ASWebAuthenticationSession): ASPresentationAnchor =
            window() ?: UIWindow()
    }

    private class PickerDelegate(private val onResult: (PHPickerResult?) -> Unit) :
        NSObject(),
        PHPickerViewControllerDelegateProtocol {
        override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
            picker.dismissViewControllerAnimated(true, completion = null)
            onResult(didFinishPicking.firstOrNull() as? PHPickerResult)
        }
    }

    private companion object {
        /** Uniform type identifiers and MIME types the server accepts, in order of preference. */
        const val JPEG = "image/jpeg"
        val PHOTO_FORMATS = listOf("public.jpeg" to JPEG, "public.png" to "image/png")

        /** Any other image, converted to JPEG. */
        const val ANY_IMAGE = "public.image"
        const val JPEG_QUALITY = 0.9
    }
}

/** A picked photo file's size in bytes, or -1 when the system doesn't say. */
private fun fileSize(url: NSURL?): Long {
    val path = url?.path ?: throw IllegalStateException("The picked photo has no file")
    val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null)
        ?: throw IllegalStateException("The picked photo can't be read")
    return (attributes[NSFileSize] as? NSNumber)?.longLongValue ?: -1L
}
