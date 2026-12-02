package com.moxietech.family_tree.android

import com.moxietech.family_tree.auth.PickedFile
import java.io.File

/**
 * FT-023: the camera shots [AndroidBridge] asks the system camera app for: which shot is
 * waiting for its result, and what each result does with the files in [capture]. Kept apart
 * from the bridge (no `Context`) so the result paths are tested on the JVM.
 *
 * - [take] gives the shot its own file and opens the camera on it ([launch], with the link
 *   [toUri] makes for the camera app).
 * - [deliver] reads and deletes the waiting shot's file (or only deletes it on a cancel). A
 *   result no shot is waiting for (Android recreated the process while the camera was open)
 *   is never uploaded, and the files no shot owns are removed, including that photo.
 * - [discardLeftovers] at start removes what a stopped process left behind.
 *
 * File work in [deliver] and [discardLeftovers] blocks: call them on IO.
 */
internal class CameraShots<U>(
    private val capture: CameraCapture,
    private val toUri: (File) -> U,
) {
    private var pending: Request? = null

    /** Opens the camera for one shot; if it can't open, the shot's file is released at once. */
    fun take(launch: (U) -> Unit, maxBytes: Long, onTaken: (PickedFile) -> Unit) {
        var target: File? = null
        try {
            val file = capture.newTarget().also { target = it }
            pending = Request(file, maxBytes, onTaken)
            launch(toUri(file))
        } catch (e: Exception) {
            // No camera app after all, or the file can't be prepared: nothing opens.
            pending = null
            target?.let(capture::discard)
        }
    }

    /**
     * The camera app's answer ([saved] is false when the user cancelled): the photo to hand to
     * the page, or null when there is none. Every path leaves no file of this shot behind.
     */
    fun deliver(saved: Boolean): Delivered? {
        val request = pending
        pending = null
        if (request == null) {
            // Asked for by an earlier process: nobody is waiting for it, so it is only deleted.
            capture.discardUnowned()
            return null
        }
        if (!saved) {
            capture.discard(request.file)
            return null
        }
        return Delivered(capture.read(request.file, request.maxBytes), request.onTaken)
    }

    fun discardLeftovers() = capture.discardUnowned()

    /** A read photo and the page callback it goes to (on the main thread). */
    class Delivered(val photo: PickedFile, val onTaken: (PickedFile) -> Unit) {
        fun hand() = onTaken(photo)
    }

    private class Request(val file: File, val maxBytes: Long, val onTaken: (PickedFile) -> Unit)
}
