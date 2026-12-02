package com.moxietech.family_tree.cache

import kotlin.concurrent.Volatile
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/**
 * FT-022: put in the coroutine context of one load, it learns whether [OfflineCache] answered
 * any of that load's reads from its saved copy, and from when ([savedAt], the oldest such saved
 * time in epoch milliseconds; null when everything came from the server). The controller keeps
 * it with the loaded value (`Loadable.Ready.savedAt`), so the offline banner follows what is on
 * screen, not the last request made.
 */
class CacheOrigin : AbstractCoroutineContextElement(Key) {
    @Volatile
    var savedAt: Long? = null
        private set

    internal fun servedFrom(saved: Long) {
        savedAt = savedAt?.let { minOf(it, saved) } ?: saved
    }

    companion object Key : CoroutineContext.Key<CacheOrigin>
}
