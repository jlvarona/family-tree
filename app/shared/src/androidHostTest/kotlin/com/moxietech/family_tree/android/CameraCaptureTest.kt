package com.moxietech.family_tree.android

import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-023: the camera's capture file is read through the size cap and never kept. */
class CameraCaptureTest {
    private val root: File = Files.createTempDirectory("camera-test").toFile()
    private val dir = File(root, CameraCapture.DIRECTORY)
    private val encoded = ByteArray(10) { it.toByte() }

    @AfterTest
    fun cleanUp() {
        root.deleteRecursively()
    }

    private fun capture(encode: (File) -> ByteArray = { encoded }) = CameraCapture(dir, encode)

    @Test
    fun aTakenPhotoIsEncodedReadAndDeleted() {
        val capture = capture()
        capture.newTarget().writeBytes(ByteArray(100))

        val photo = capture.read(maxBytes = 20)

        assertEquals("image/jpeg", photo.contentType)
        assertEquals(10, photo.size)
        assertContentEquals(encoded, photo.bytes)
        assertFalse(capture.file.exists(), "the photo isn't kept")
    }

    @Test
    fun anEncodedPhotoOverTheCapIsHandedOverUnread() {
        val capture = capture()
        capture.newTarget().writeBytes(ByteArray(100))

        val photo = capture.read(maxBytes = 9)

        assertEquals(10, photo.size)
        assertNull(photo.bytes)
        assertFalse(photo.readFailed)
        assertFalse(capture.file.exists())
    }

    @Test
    fun aPhotoThatCantBeDecodedIsUnreadableAndDeleted() {
        val capture = capture { throw java.io.IOException("not an image") }
        capture.newTarget().writeBytes(ByteArray(100))

        val photo = capture.read(maxBytes = 20)

        assertTrue(photo.readFailed)
        assertFalse(capture.file.exists())
    }

    @Test
    fun aCameraThatWroteNothingIsUnreadable() {
        val capture = capture()
        capture.newTarget()

        assertTrue(capture.read(maxBytes = 20).readFailed)
    }

    @Test
    fun aNewShotStartsFromAnEmptyDirectoryAndDiscardDeletes() {
        dir.mkdirs()
        File(dir, "left-behind.jpg").writeBytes(ByteArray(5))
        val capture = capture()

        val target = capture.newTarget()
        assertEquals(emptyList(), dir.list()!!.toList(), "a stopped process's photo is removed")

        target.writeBytes(ByteArray(5))
        capture.discard()
        assertFalse(target.exists())
    }
}
