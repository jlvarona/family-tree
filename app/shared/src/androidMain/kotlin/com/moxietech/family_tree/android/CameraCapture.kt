package com.moxietech.family_tree.android

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import com.moxietech.family_tree.auth.CameraPhoto
import com.moxietech.family_tree.auth.PickedFile
import com.moxietech.family_tree.auth.PickedSource
import com.moxietech.family_tree.auth.readPicked
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * FT-023: the files the system camera app writes photos into, in the app's private cache
 * ([dir], shared with the camera app only through a `FileProvider` grant for one shot).
 *
 * Each shot owns its own file from [newTarget] until [read] or [discard] deletes it, so a
 * second shot started while the first is still being encoded never touches the first's file,
 * nor the first's clean-up the second's. Photos are never kept: [discardUnowned] (also run by
 * [newTarget]) removes files no shot owns any more (left by a process stopped while the camera
 * was open).
 */
internal class CameraCapture(
    private val dir: File,
    /** The photo file as the JPEG to upload (Android: [downscaleCameraPhoto]); may throw. */
    private val encode: (File) -> ByteArray = ::downscaleCameraPhoto,
) {
    // Touched from the main thread (new shots) and IO (reading, clean-up).
    private val lock = Any()
    private val owned = mutableSetOf<String>()

    /** A new file for one shot, owned until [read] or [discard]; files no shot owns are removed first. */
    fun newTarget(): File = synchronized(lock) {
        discardUnowned()
        if (!dir.isDirectory && !dir.mkdirs()) throw IOException("The camera directory can't be created")
        val file = File(dir, "$PREFIX${UUID.randomUUID()}.jpg")
        owned += file.name
        file
    }

    /** [file]'s photo as the controller expects it (size cap, failures as an unreadable file), then deleted. */
    fun read(file: File, maxBytes: Long): PickedFile = try {
        readPicked(EncodedSource(file, encode), listOf(CameraPhoto.CONTENT_TYPE), maxBytes)
    } finally {
        discard(file)
    }

    /** Deletes [file] and releases it; no other shot's file is touched. */
    fun discard(file: File) {
        synchronized(lock) {
            file.delete()
            owned -= file.name
        }
    }

    /**
     * Deletes every file no shot owns (a shot of a stopped or recreated process), never one a
     * shot in progress still owns.
     */
    fun discardUnowned() {
        synchronized(lock) {
            dir.listFiles()?.filter { it.name !in owned }?.forEach { it.delete() }
        }
    }

    /** The encoded photo, made once on first use, so its size is known before it is "read". */
    private class EncodedSource(private val file: File, encode: (File) -> ByteArray) : PickedSource {
        private val bytes by lazy {
            if (!file.isFile || file.length() == 0L) throw IOException("The camera wrote no photo")
            encode(file)
        }

        override fun contentType(): String = CameraPhoto.CONTENT_TYPE

        override fun size(): Long = bytes.size.toLong()

        override fun read(maxBytes: Long): ByteArray? = bytes.takeIf { it.size <= maxBytes }
    }

    companion object {
        const val DIRECTORY = "camera"
        private const val PREFIX = "capture-"
    }
}

/**
 * FT-023: decodes the camera's photo subsampled ([CameraPhoto.sampleSize]), applies its Exif
 * orientation (the re-encoded file has no Exif), scales it to fit [CameraPhoto.MAX_EDGE] and
 * encodes it as JPEG at [CameraPhoto.JPEG_QUALITY]. Location and other metadata aren't copied.
 */
internal fun downscaleCameraPhoto(file: File): ByteArray {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("The camera photo can't be decoded")
    val options = BitmapFactory.Options().apply { inSampleSize = CameraPhoto.sampleSize(bounds.outWidth, bounds.outHeight) }
    val decoded = BitmapFactory.decodeFile(file.path, options) ?: throw IOException("The camera photo can't be decoded")
    val orientation = runCatching {
        ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val (width, height) = CameraPhoto.scaledSize(decoded.width, decoded.height)
    val matrix = Matrix().apply {
        postScale(width.toFloat() / decoded.width, height.toFloat() / decoded.height)
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(-90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(-90f)
        }
    }
    val output = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    try {
        return ByteArrayOutputStream().use { out ->
            if (!output.compress(Bitmap.CompressFormat.JPEG, CameraPhoto.JPEG_QUALITY, out)) throw IOException("The photo can't be encoded")
            out.toByteArray()
        }
    } finally {
        if (output !== decoded) output.recycle()
        decoded.recycle()
    }
}
