package com.moxietech.family_tree.auth

import kotlin.coroutines.cancellation.CancellationException

/**
 * FT-020/FT-021: a file chosen in a native photo picker, as [readPicked] needs it. Each call
 * may throw (the provider failed: an unreadable item, a cloud photo that can't be downloaded).
 */
interface PickedSource {
    fun contentType(): String

    /** The reported size in bytes, or -1 when the provider doesn't say. */
    fun size(): Long

    /** The bytes, or null when the content turns out larger than [maxBytes]. */
    fun read(maxBytes: Long): ByteArray?
}

/**
 * A picked file as the controller expects it. Like the browser, the bytes are read only when
 * the reported size is within [maxBytes] and the type is one of [accept]. A provider that
 * fails gives a file marked [PickedFile.readFailed] instead of an exception; cancellation
 * still propagates.
 */
fun readPicked(source: PickedSource, accept: List<String>, maxBytes: Long): PickedFile = try {
    val type = source.contentType()
    val size = source.size()
    val readable = size in 0..maxBytes && type in accept
    PickedFile(type, size, if (readable) source.read(maxBytes) else null)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    PickedFile(contentType = "", size = -1, bytes = null, readFailed = true)
}
