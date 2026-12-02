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

        shots.claim(saved = true).process()!!.hand()

        assertContentEquals(byteArrayOf(1, 2, 3), taken.single().bytes)
        assertFalse(file.exists())
    }

    @Test
    fun aCancelledShotDeletesItsFileAndHandsNothing() {
        val shots = process()
        val file = shots.shoot(onTaken = { error("nothing is handed over") })

        assertNull(shots.claim(saved = false).process())
        assertFalse(file.exists())
    }

    @Test
    fun aCameraThatCantOpenReleasesTheShotsFile() {
        val shots = process()
        var target: File? = null
        shots.take(launch = { file -> target = file; file.writeBytes(byteArrayOf(1)); throw IllegalStateException("no camera") }, maxBytes = 100) {}

        assertFalse(target!!.exists())
        assertNull(shots.claim(saved = true).process(), "no shot is waiting")
    }

    /** Review fix (PR #36): the camera's photo is deleted when its result reaches a recreated process. */
    @Test
    fun aSavedResultDeliveredToARecreatedProcessIsDeletedNotUploaded() {
        val earlier = process().shoot()

        val recreated = process()
        assertNull(recreated.claim(saved = true).process(), "nobody is waiting for it")

        assertFalse(earlier.exists())
        assertEquals(emptyList(), files())
    }

    @Test
    fun aCancelledResultDeliveredToARecreatedProcessIsDeletedToo() {
        val earlier = process().shoot()

        assertNull(process().claim(saved = false).process())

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
            // This process's shot is being read (claimed on the main thread, still owned)...
            val claim = shots.claim(saved = true)
            val reading = executor.submit<CameraShots.Delivered?> { claim.process() }
            assertTrue(encoding.await(5, TimeUnit.SECONDS))

            // ...when a result nobody waits for arrives: only the unowned file goes.
            assertNull(shots.claim(saved = true).process())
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

    // Review fix 3 (PR #36): a result is claimed when it arrives, so a shot started before its
    // file work begins (the IO step not yet started) is a new shot and keeps its own result.

    @Test
    fun aSavedResultKeepsItsShotWhenAnotherStartsBeforeTheFileWork() {
        val shots = process()
        val firstTaken = mutableListOf<PickedFile>()
        val secondTaken = mutableListOf<PickedFile>()
        val first = shots.shoot(byteArrayOf(1), onTaken = { firstTaken += it })

        val claim = shots.claim(saved = true)
        // Before the IO step starts, "Take photo" is tapped again and the camera writes the new shot.
        val second = shots.shoot(byteArrayOf(2), onTaken = { secondTaken += it })
        claim.process()!!.hand()

        assertContentEquals(byteArrayOf(1), firstTaken.single().bytes, "the first result goes to the first shot")
        assertTrue(secondTaken.isEmpty())
        assertFalse(first.exists())
        assertTrue(second.exists(), "the second shot keeps its file")

        // The second shot is still the one waiting: its own result reaches it.
        shots.claim(saved = true).process()!!.hand()
        assertContentEquals(byteArrayOf(2), secondTaken.single().bytes)
        assertEquals(emptyList(), files())
    }

    @Test
    fun aCancelledResultKeepsTheNextShotsFile() {
        val shots = process()
        val first = shots.shoot(byteArrayOf(1), onTaken = { error("the first shot was cancelled") })

        val claim = shots.claim(saved = false)
        val second = shots.shoot(byteArrayOf(2))
        assertNull(claim.process())

        assertFalse(first.exists())
        assertTrue(second.exists(), "the cancel deletes only its own shot's file")
    }

    @Test
    fun aResultNobodyWaitedForKeepsAShotStartedBeforeItsCleanUp() {
        val earlier = process().shoot()
        val shots = process()

        val claim = shots.claim(saved = true)
        val current = shots.shoot()
        assertNull(claim.process())

        assertFalse(earlier.exists())
        assertTrue(current.exists(), "the new shot owns its file")
    }
}
