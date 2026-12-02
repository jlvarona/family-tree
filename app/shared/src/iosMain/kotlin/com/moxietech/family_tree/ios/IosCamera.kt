@file:OptIn(ExperimentalForeignApi::class)

package com.moxietech.family_tree.ios

import com.moxietech.family_tree.auth.CameraPhoto
import com.moxietech.family_tree.auth.PickedFile
import com.moxietech.family_tree.auth.PickedSource
import com.moxietech.family_tree.auth.readPicked
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.DISPATCH_QUEUE_PRIORITY_DEFAULT
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_global_queue
import platform.darwin.dispatch_get_main_queue

/**
 * FT-023: the iOS camera (`UIImagePickerController` in camera mode, which asks for camera access
 * with the app's `NSCameraUsageDescription`). The photo is never saved to the photo library: it
 * is redrawn at most [CameraPhoto.MAX_EDGE] on its long edge (drawing applies its orientation,
 * and nothing of its metadata is kept) and encoded as JPEG, away from the main thread.
 */
internal class IosCamera {
    // Held while the camera is open: the picker keeps only a weak reference to its delegate.
    private var delegate: CameraDelegate? = null

    val isAvailable: Boolean
        get() = UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)

    fun open(presenter: UIViewController, maxBytes: Long, onTaken: (PickedFile) -> Unit) {
        if (!isAvailable) return
        val handler = CameraDelegate { image ->
            delegate = null
            if (image != null) deliver(image, maxBytes, onTaken)
        }
        delegate = handler
        val picker = UIImagePickerController()
        picker.sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        picker.delegate = handler
        presenter.presentViewController(picker, animated = true, completion = null)
    }

    private fun deliver(image: UIImage, maxBytes: Long, onTaken: (PickedFile) -> Unit) {
        dispatch_async(dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT.toLong(), 0u)) {
            val photo = readPicked(DownscaledSource(image), listOf(CameraPhoto.CONTENT_TYPE), maxBytes)
            dispatch_async(dispatch_get_main_queue()) { onTaken(photo) }
        }
    }

    private class DownscaledSource(image: UIImage) : PickedSource {
        private val jpeg: ByteArray by lazy {
            val (width, height) = image.size.useContents { width.toInt() to height.toInt() }
            val (targetWidth, targetHeight) = CameraPhoto.scaledSize(width, height)
            val format = UIGraphicsImageRendererFormat().apply { scale = 1.0 }
            val renderer = UIGraphicsImageRenderer(size = CGSizeMake(targetWidth.toDouble(), targetHeight.toDouble()), format = format)
            val drawn = renderer.imageWithActions { _ ->
                image.drawInRect(CGRectMake(0.0, 0.0, targetWidth.toDouble(), targetHeight.toDouble()))
            }
            val data = UIImageJPEGRepresentation(drawn, CameraPhoto.JPEG_QUALITY / 100.0)
                ?: throw IllegalStateException("The photo can't be encoded")
            data.toByteArray()
        }

        override fun contentType(): String = CameraPhoto.CONTENT_TYPE

        override fun size(): Long = jpeg.size.toLong()

        override fun read(maxBytes: Long): ByteArray? = jpeg.takeIf { it.size <= maxBytes }
    }

    private class CameraDelegate(private val onResult: (UIImage?) -> Unit) :
        NSObject(),
        UIImagePickerControllerDelegateProtocol,
        UINavigationControllerDelegateProtocol {
        override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
            picker.dismissViewControllerAnimated(true, completion = null)
            onResult(didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage)
        }

        override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
            picker.dismissViewControllerAnimated(true, completion = null)
            onResult(null)
        }
    }
}
