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
 * - A result is handled in two steps. [claim], on the main thread the moment the result
 *   arrives, takes the waiting shot (a later [take] then only concerns a new shot); the
 *   [Claim]'s [Claim.process], on IO, does the file work for that captured shot only.
 * - A result no shot is waiting for (Android recreated the process while the camera was open)
 *   is never uploaded: it removes the files no shot owns, including that photo.
 * - [discardLeftovers] at start removes what a stopped process left behind.
 *
 * [take] and [claim] run on the main thread; [Claim.process] and [discardLeftovers] block on
 * file work: call them on IO.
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
     * The camera app's answer ([saved] is false when the user cancelled), claimed for the shot
     * waiting now. Call it when the result arrives, before switching threads.
     */
    fun claim(saved: Boolean): Claim {
        val request = pending
        pending = null
        return when {
            request == null -> Unclaimed(capture)
            saved -> Read(capture, request)
            else -> Discard(capture, request)
        }
    }

    fun discardLeftovers() = capture.discardUnowned()

    /** What one result does; [process] leaves no file of its shot behind. */
    sealed interface Claim {
        /** The photo to hand to the page (on the main thread), or null when there is none. */
        fun process(): Delivered?
    }

    /** A saved shot: read, downscaled and deleted. */
    private class Read(private val capture: CameraCapture, private val request: Request) : Claim {
        override fun process() = Delivered(capture.read(request.file, request.maxBytes), request.onTaken)
    }

    /** A cancelled shot: its file is deleted. */
    private class Discard(private val capture: CameraCapture, private val request: Request) : Claim {
        override fun process(): Delivered? {
            capture.discard(request.file)
            return null
        }
    }

    /** Asked for by an earlier process: nobody is waiting for it, so files no shot owns are deleted. */
    private class Unclaimed(private val capture: CameraCapture) : Claim {
        override fun process(): Delivered? {
            capture.discardUnowned()
            return null
        }
    }

    /** A read photo and the page callback it goes to (on the main thread). */
    class Delivered(val photo: PickedFile, val onTaken: (PickedFile) -> Unit) {
        fun hand() = onTaken(photo)
    }

    private class Request(val file: File, val maxBytes: Long, val onTaken: (PickedFile) -> Unit)
}
