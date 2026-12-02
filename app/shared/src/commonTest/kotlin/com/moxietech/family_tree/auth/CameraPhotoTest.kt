package com.moxietech.family_tree.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** FT-023: the sizes a camera photo is decoded and scaled to before upload. */
class CameraPhotoTest {
    @Test
    fun aPhoneShotIsScaledToTheLongEdgeKeepingItsShape() {
        assertEquals(2048 to 1536, CameraPhoto.scaledSize(4032, 3024))
        assertEquals(1536 to 2048, CameraPhoto.scaledSize(3024, 4032), "portrait")
        assertEquals(2048 to 1152, CameraPhoto.scaledSize(3840, 2160))
        assertEquals(2048 to 2048, CameraPhoto.scaledSize(3000, 3000))
    }

    @Test
    fun aSmallPhotoIsNeverEnlarged() {
        assertEquals(1600 to 1200, CameraPhoto.scaledSize(1600, 1200))
        assertEquals(2048 to 10, CameraPhoto.scaledSize(2048, 10))
    }

    @Test
    fun aVeryThinPhotoKeepsAtLeastOnePixel() {
        assertEquals(2048 to 1, CameraPhoto.scaledSize(100_000, 2))
    }

    @Test
    fun theDecoderSubsamplesOnlyWhileTheLongEdgeStaysAtLeastTheTarget() {
        assertEquals(1, CameraPhoto.sampleSize(1600, 1200))
        assertEquals(1, CameraPhoto.sampleSize(4000, 3000), "half would be 2000, under 2048")
        assertEquals(2, CameraPhoto.sampleSize(4096, 3072))
        assertEquals(4, CameraPhoto.sampleSize(3000, 8192))
        assertEquals(4, CameraPhoto.sampleSize(12000, 9000))
    }

    @Test
    fun emptyDimensionsAreRefused() {
        assertFailsWith<IllegalArgumentException> { CameraPhoto.scaledSize(0, 100) }
    }
}
