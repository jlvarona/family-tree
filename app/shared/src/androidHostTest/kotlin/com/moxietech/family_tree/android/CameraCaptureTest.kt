package com.moxietech.family_tree.android

import com.moxietech.family_tree.auth.PickedFile
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-023: each camera shot's file is read through the size cap and never kept. */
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
        val target = capture.newTarget().apply { writeBytes(ByteArray(100)) }

        val photo = capture.read(target, maxBytes = 20)

        assertEquals("image/jpeg", photo.contentType)
        assertEquals(10, photo.size)
        assertContentEquals(encoded, photo.bytes)
        assertFalse(target.exists(), "the photo isn't kept")
    }

    @Test
    fun anEncodedPhotoOverTheCapIsHandedOverUnread() {
        val capture = capture()
        val target = capture.newTarget().apply { writeBytes(ByteArray(100)) }

        val photo = capture.read(target, maxBytes = 9)

        assertEquals(10, photo.size)
        assertNull(photo.bytes)
        assertFalse(photo.readFailed)
        assertFalse(target.exists())
    }

    @Test
    fun aPhotoThatCantBeDecodedIsUnreadableAndDeleted() {
        val capture = capture { throw java.io.IOException("not an image") }
        val target = capture.newTarget().apply { writeBytes(ByteArray(100)) }

        val photo = capture.read(target, maxBytes = 20)

        assertTrue(photo.readFailed)
        assertFalse(target.exists())
    }

    @Test
    fun aCameraThatWroteNothingIsUnreadable() {
        val capture = capture()
        val target = capture.newTarget()

        assertTrue(capture.read(target, maxBytes = 20).readFailed)
    }

    @Test
    fun eachShotHasItsOwnFileAndDiscardDeletesOnlyThatOne() {
        val capture = capture()
        val first = capture.newTarget().apply { writeBytes(ByteArray(5)) }
        val second = capture.newTarget().apply { writeBytes(ByteArray(5)) }
        assertNotEquals(first, second)

        capture.discard(first)

        assertFalse(first.exists())
        assertTrue(second.exists(), "another shot's file is left alone")
    }

    @Test
    fun aNewShotRemovesFilesNoShotOwnsButKeepsOwnedOnes() {
        dir.mkdirs()
        val leftOver = File(dir, "capture-left-behind.jpg").apply { writeBytes(ByteArray(5)) }
        val capture = capture()
        val owned = capture.newTarget().apply { writeBytes(ByteArray(5)) }

        capture.newTarget()

        assertFalse(leftOver.exists(), "a stopped process's photo is removed")
        assertTrue(owned.exists(), "a shot still in progress keeps its file")
    }

    /** Review fix (PR #36): a shot taken while the previous one is still encoding keeps its file. */
    @Test
    fun aSecondShotSurvivesTheFirstShotsCleanUp() {
        val encoding = CountDownLatch(1)
        val release = CountDownLatch(1)
        var calls = 0
        val capture = capture { file ->
            if (calls++ == 0) {
                encoding.countDown()
                check(release.await(5, TimeUnit.SECONDS))
            }
            file.readBytes()
        }
        val first = capture.newTarget().apply { writeBytes(byteArrayOf(1, 1, 1)) }
        val executor = Executors.newSingleThreadExecutor()
        try {
            val firstRead = executor.submit<PickedFile> { capture.read(first, maxBytes = 20) }
            assertTrue(encoding.await(5, TimeUnit.SECONDS))

            // The camera closed and "Take photo" was tapped again before the first finished.
            val second = capture.newTarget().apply { writeBytes(byteArrayOf(2, 2)) }
            release.countDown()
            val firstPhoto = firstRead.get(5, TimeUnit.SECONDS)

            assertContentEquals(byteArrayOf(1, 1, 1), firstPhoto.bytes)
            assertFalse(first.exists())
            assertTrue(second.exists(), "the first shot's clean-up left the second shot's file")
            assertContentEquals(byteArrayOf(2, 2), capture.read(second, maxBytes = 20).bytes)
            assertFalse(second.exists())
        } finally {
            release.countDown()
            executor.shutdownNow()
        }
    }
}
