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
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-023: what each camera result does with the shot's file, including after process recreation. */
class CameraShotsTest {
    private val root: File = Files.createTempDirectory("camera-shots-test").toFile()
    private val dir = File(root, CameraCapture.DIRECTORY)

    @AfterTest
    fun cleanUp() {
        root.deleteRecursively()
    }

    /** A process's camera glue over the shared cache directory; the "link" is the file itself. */
    private fun process() = CameraShots(CameraCapture(dir) { it.readBytes() }) { it }

    private fun files() = dir.listFiles()?.map { it.name }.orEmpty()

    /** Starts a shot and lets the "camera app" write [bytes] into the file it was given. */
    private fun CameraShots<File>.shoot(bytes: ByteArray = byteArrayOf(1, 2, 3), onTaken: (PickedFile) -> Unit = {}): File {
        var target: File? = null
        take(launch = { file -> target = file; file.writeBytes(bytes) }, maxBytes = 100, onTaken = onTaken)
        return target!!
    }

    @Test
    fun aSavedShotIsHandedToThePageAndItsFileDeleted() {
        val shots = process()
        val taken = mutableListOf<PickedFile>()
        val file = shots.shoot(onTaken = { taken += it })

        shots.deliver(saved = true)!!.hand()

        assertContentEquals(byteArrayOf(1, 2, 3), taken.single().bytes)
        assertFalse(file.exists())
    }

    @Test
    fun aCancelledShotDeletesItsFileAndHandsNothing() {
        val shots = process()
        val file = shots.shoot(onTaken = { error("nothing is handed over") })

        assertNull(shots.deliver(saved = false))
        assertFalse(file.exists())
    }

    @Test
    fun aCameraThatCantOpenReleasesTheShotsFile() {
        val shots = process()
        var target: File? = null
        shots.take(launch = { file -> target = file; file.writeBytes(byteArrayOf(1)); throw IllegalStateException("no camera") }, maxBytes = 100) {}

        assertFalse(target!!.exists())
        assertNull(shots.deliver(saved = true), "no shot is waiting")
    }

    /** Review fix (PR #36): the camera's photo is deleted when its result reaches a recreated process. */
    @Test
    fun aSavedResultDeliveredToARecreatedProcessIsDeletedNotUploaded() {
        val earlier = process().shoot()

        val recreated = process()
        assertNull(recreated.deliver(saved = true), "nobody is waiting for it")

        assertFalse(earlier.exists())
        assertEquals(emptyList(), files())
    }

    @Test
    fun aCancelledResultDeliveredToARecreatedProcessIsDeletedToo() {
        val earlier = process().shoot()

        assertNull(process().deliver(saved = false))

        assertFalse(earlier.exists())
    }

    @Test
    fun aResultNobodyWaitsForLeavesAShotStillBeingReadAlone() {
        val encoding = CountDownLatch(1)
        val release = CountDownLatch(1)
        val shots = CameraShots(
            CameraCapture(dir) { file ->
                encoding.countDown()
                check(release.await(5, TimeUnit.SECONDS))
                file.readBytes()
            },
        ) { it }
        val current = shots.shoot(byteArrayOf(9))
        // A photo the camera wrote for an earlier process, left behind after this shot started.
        val earlier = File(dir, "capture-earlier.jpg").apply { writeBytes(byteArrayOf(5)) }
        val executor = Executors.newSingleThreadExecutor()
        try {
            // This process's shot is being read (no longer waiting, still owned)...
            val reading = executor.submit<CameraShots.Delivered?> { shots.deliver(saved = true) }
            assertTrue(encoding.await(5, TimeUnit.SECONDS))

            // ...when a result nobody waits for arrives: only the unowned file goes.
            assertNull(shots.deliver(saved = true))
            assertFalse(earlier.exists())
            assertTrue(current.exists(), "the shot being read keeps its file")

            release.countDown()
            assertContentEquals(byteArrayOf(9), reading.get(5, TimeUnit.SECONDS)!!.photo.bytes)
            assertFalse(current.exists())
        } finally {
            release.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun startUpRemovesLeftoversButNotAShotInProgress() {
        val earlier = process().shoot()
        val shots = process()
        val current = shots.shoot()

        shots.discardLeftovers()

        assertFalse(earlier.exists(), "a stopped process's photo is removed")
        assertTrue(current.exists(), "a shot in progress keeps its file")
    }
}
