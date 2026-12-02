package com.moxietech.family_tree.auth

/**
 * FT-023: how a camera photo is prepared before upload (decisions table, "Camera upload
 * (FT-023)"). A phone photo is shrunk so its long edge is at most [MAX_EDGE] and encoded as
 * JPEG at [JPEG_QUALITY]: a profile photo needs no more, and it uploads far faster on a mobile
 * connection. The platforms decode and encode; the sizes are decided here.
 */
object CameraPhoto {
    const val MAX_EDGE = 2048
    const val JPEG_QUALITY = 85
    const val CONTENT_TYPE = "image/jpeg"

    /**
     * The largest power-of-two decoder subsampling that keeps the long edge at least
     * [MAX_EDGE] (Android's `inSampleSize`), so the decode allocates little more than needed.
     */
    fun sampleSize(width: Int, height: Int): Int {
        val longEdge = maxOf(width, height)
        var sample = 1
        while (longEdge / (sample * 2) >= MAX_EDGE) sample *= 2
        return sample
    }

    /** [width] × [height] scaled to fit within [MAX_EDGE], keeping the aspect ratio; never enlarged. */
    fun scaledSize(width: Int, height: Int): Pair<Int, Int> {
        require(width > 0 && height > 0) { "Image dimensions must be positive" }
        val longEdge = maxOf(width, height)
        if (longEdge <= MAX_EDGE) return width to height
        val scale = MAX_EDGE.toDouble() / longEdge
        fun scaled(edge: Int) = if (edge == longEdge) MAX_EDGE else maxOf(1, kotlin.math.round(edge * scale).toInt())
        return scaled(width) to scaled(height)
    }
}
