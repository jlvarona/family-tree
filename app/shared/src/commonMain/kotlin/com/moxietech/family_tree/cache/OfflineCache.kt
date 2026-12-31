package com.moxietech.family_tree.cache

import app.cash.sqldelight.db.SqlDriver
import com.moxietech.family_tree.cache.db.OfflineDatabase
import com.moxietech.family_tree.cache.db.OfflineQueries
import com.moxietech.family_tree.client.ApiException
import com.moxietech.family_tree.client.ApiFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlin.concurrent.Volatile
import kotlin.time.Clock

/**
 * FT-022: the mobile offline cache (decisions table, "Offline cache (FT-022)"). Network first:
 * every read the app makes goes to the server, and a successful answer is saved exactly as the
 * server sent it; when the server can't be reached ([ApiFailure.UNAVAILABLE]) the last saved
 * answer is returned instead, and the read's [CacheOrigin] (if any) learns from when.
 * Read-only: writes never queue.
 *
 * - **One account.** Rows belong to the signed-in account (the ID token's subject). Signing in
 *   deletes every other account's rows; signing out, or the session ending, deletes all.
 * - **Lost access.** A `403` or `404` never falls back: it deletes that answer, and for the tree
 *   itself (its record, bundle or capabilities) every answer and photo of the tree; so does a
 *   tree list without the tree ([keepOnlyTrees]).
 * - **Photos.** Profile photo bytes up to [photoCapBytes], least recently used out first.
 *
 * Database work runs on [io], one operation at a time. A save checks, under the same lock, that
 * its account is still the signed-in one and that its tree wasn't forgotten while the request was
 * on its way (each tree has a generation, noted before the request and advanced by every deletion
 * of the tree's data), so a late answer never brings back data that was deleted. FT-149: nor does
 * a late refusal or tree list delete what was saved after the whole tree was deleted (joining it
 * by invitation, say): it is about the access from before. And an answer never replaces one that
 * was asked for later. Failures of the
 * cache itself never fail a request: it then just answers as if nothing were saved.
 */
class OfflineCache(
    driver: SqlDriver,
    private val io: CoroutineDispatcher,
    private val scope: CoroutineScope,
    private val photoCapBytes: Long = DEFAULT_PHOTO_CAP_BYTES,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private val queries = OfflineDatabase(driver).offlineQueries
    private val lock = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var account: String? = null

    /**
     * Counts a tree's deletions: [any] of its data (an earlier answer isn't saved), and of the
     * [whole] tree (an earlier refusal deletes nothing). One answer's refusal doesn't advance
     * [whole], so a refusal of the tree itself that was on its way then still deletes everything.
     */
    private data class Generation(val any: Long = 0, val whole: Long = 0)

    /** Per tree, advanced whenever its saved data is deleted. Only read or changed under [lock]. */
    private val generations = mutableMapOf<String, Generation>()

    /** FT-149: numbers the reads in the order they are asked. Only changed under [lock]. */
    private var requests = 0L

    /** FT-149: per key, the read whose answer is saved. Only read or changed under [lock]. */
    private val savedRequests = mutableMapOf<String, Long>()

    /** FT-161: per key, the latest [change], [until] when a read begun may carry the value before it. Only under [lock]. */
    private class Change(val until: Long, val onto: (String) -> String)

    private val changes = mutableMapOf<String, Change>()

    /** A session for [subject] started (or was restored): other accounts' data goes. */
    fun onSignedIn(subject: String) {
        if (account == subject) return
        account = subject
        background { deleteOtherAccounts(subject) }
    }

    /** No session (signed out, ended, or never signed in): everything goes. */
    fun onSignedOut() {
        account = null
        background {
            forgetTrees(generations.keys)
            deleteAll()
        }
    }

    /**
     * [call]'s answer, saved under [key]; or, when the server can't be reached, the saved one.
     * [treeId] ties the answer to a tree (deleted with it); [treeRecord] marks the tree's own
     * record, bundle or capabilities, whose `403`/`404` means the tree is gone for this account.
     */
    suspend fun <T> read(
        key: String,
        treeId: String?,
        serializer: KSerializer<T>,
        treeRecord: Boolean = false,
        call: suspend () -> T,
    ): T {
        val owner = account ?: return call()
        val request = guarded { ++requests }
        val generation = treeId?.let { generationOf(it) }
        val value = try {
            call()
        } catch (e: ApiException) {
            when (e.failure) {
                ApiFailure.UNAVAILABLE -> return saved(owner, key, serializer) ?: throw e
                ApiFailure.FORBIDDEN, ApiFailure.NOT_FOUND -> {
                    forget(owner, key, treeId, generation, wholeTree = treeRecord)
                    throw e
                }
                else -> throw e
            }
        }
        val body = json.encodeToString(serializer, value)
        write(owner, treeId, generation) {
            // The same read asked again (after joining a tree, say) may have been answered first.
            if (request != null && request > (savedRequests[key] ?: 0L)) {
                saveResponse(owner, key, treeId, changes[key]?.takeIf { request < it.until }?.onto?.invoke(body) ?: body, now())
                savedRequests[key] = request
            }
        }
        return value
    }

    /**
     * FT-158: [call] changes the account's own record on the server, whose answer is saved under
     * [key]. A read begun before that answer may carry the old value: it never replaces it.
     * FT-161: but one begun while [call] was on its way may be newer in everything else, whichever
     * is answered first: it is what is saved, with the change put on it by [onto]. One begun
     * before [call] isn't saved. Online only: a failure changes nothing saved.
     */
    suspend fun <T> change(key: String, serializer: KSerializer<T>, onto: (newer: T, answer: T) -> T, call: suspend () -> T): T {
        val owner = account ?: return call()
        val asked = guarded { ++requests }
        val value = call()
        write(owner) {
            val answer = json.encodeToString(serializer, value)
            val changed = { newer: String ->
                runCatching { json.encodeToString(serializer, onto(json.decodeFromString(serializer, newer), value)) }.getOrDefault(answer)
            }
            val newer = if (asked != null && (savedRequests[key] ?: 0L) > asked) response(owner, key).executeAsOneOrNull()?.body else null
            saveResponse(owner, key, null, if (newer == null) answer else changed(newer), now())
            if (newer == null && asked != null) savedRequests[key] = asked
            changes[key] = Change(++requests, changed)
        }
        return value
    }

    /** FT-149: how often each tree was deleted whole, noted before the tree list is requested, for [keepOnlyTrees]. */
    suspend fun treeDeletions(): Map<String, Long>? = guarded { generations.mapValues { it.value.whole } }

    /**
     * After the tree list loaded: trees no longer listed (access revoked, deleted) are forgotten,
     * except those deleted since [asked] was noted: what is saved of them is newer than the list.
     */
    suspend fun keepOnlyTrees(treeIds: Collection<String>, asked: Map<String, Long>? = null) {
        val owner = account ?: return
        write(owner) {
            val newer = if (asked == null) emptySet() else generations.filter { (id, it) -> it.whole != (asked[id] ?: 0L) }.keys
            val kept = treeIds.toSet() + newer
            // Also trees with a request on its way, so its answer isn't saved afterwards.
            forgetTrees(generations.keys - kept)
            transaction {
                deleteResponsesOutside(owner, kept)
                deletePhotosOutside(owner, kept)
            }
        }
    }

    /** FT-149: everything saved of [treeId], and answers on their way, when the account's access to it changed. */
    suspend fun forgetTree(treeId: String) {
        val owner = account ?: return
        write(owner) {
            forgetTrees(listOf(treeId))
            transaction {
                deleteTreeResponses(owner, treeId)
                deleteTreePhotos(owner, treeId)
            }
        }
    }

    /** A profile photo's bytes from [fetch], kept for offline use; or the kept copy when offline. */
    suspend fun photo(treeId: String, mediaId: String, fetch: suspend () -> ByteArray): ByteArray {
        val owner = account ?: return fetch()
        val generation = generationOf(treeId)
        val bytes = try {
            fetch()
        } catch (e: ApiException) {
            when (e.failure) {
                ApiFailure.UNAVAILABLE -> return savedPhoto(owner, treeId, mediaId) ?: throw e
                ApiFailure.FORBIDDEN, ApiFailure.NOT_FOUND -> {
                    write(owner) { if (!isOutdated(treeId, generation)) deletePhoto(owner, treeId, mediaId) }
                    throw e
                }
                else -> throw e
            }
        }
        if (bytes.size <= photoCapBytes) {
            write(owner, treeId, generation) {
                transaction {
                    savePhoto(owner, treeId, mediaId, bytes, bytes.size.toLong(), now())
                    evictPhotos()
                }
            }
        }
        return bytes
    }

    private suspend fun generationOf(treeId: String): Generation? = guarded { generations.getOrPut(treeId) { Generation() } }

    private fun forgetTrees(treeIds: Collection<String>, whole: Boolean = true) {
        treeIds.toList().forEach { id ->
            val before = generations[id] ?: Generation()
            generations[id] = Generation(before.any + 1, if (whole) before.whole + 1 else before.whole)
        }
    }

    /** FT-149: [tree] was deleted whole since [noted]. Unknown (null) counts as current, so a refusal still deletes. */
    private fun isOutdated(tree: String, noted: Generation?): Boolean = noted != null && generations[tree]?.whole != noted.whole

    private suspend fun <T> saved(owner: String, key: String, serializer: KSerializer<T>): T? {
        val row = query(owner) { response(owner, key).executeAsOneOrNull() } ?: return null
        val value = runCatching { json.decodeFromString(serializer, row.body) }.getOrNull() ?: return null
        currentCoroutineContext()[CacheOrigin]?.servedFrom(row.saved_at)
        return value
    }

    private suspend fun savedPhoto(owner: String, treeId: String, mediaId: String): ByteArray? = query(owner) {
        photo(owner, treeId, mediaId).executeAsOneOrNull()?.also { touchPhoto(now(), owner, treeId, mediaId) }
    }

    /** Deletes the answer under [key]; with [wholeTree], everything of [tree]. Answers on their way for [tree] aren't saved. */
    private suspend fun forget(owner: String, key: String, tree: String?, noted: Generation?, wholeTree: Boolean) = write(owner) {
        if (tree != null) {
            if (isOutdated(tree, noted)) return@write
            forgetTrees(listOf(tree), whole = wholeTree)
        }
        transaction {
            deleteResponse(owner, key)
            if (tree != null && wholeTree) {
                deleteTreeResponses(owner, tree)
                deleteTreePhotos(owner, tree)
            }
        }
    }

    /** Oldest photos out until the kept bytes fit the cap. */
    private fun evictPhotos() {
        val photos = queries.photosByAge().executeAsList()
        var total = photos.sumOf { it.size }
        for (photo in photos) {
            if (total <= photoCapBytes) break
            queries.deletePhoto(photo.account, photo.tree_id, photo.media_id)
            total -= photo.size
        }
    }

    private suspend fun <T> query(owner: String, block: OfflineQueries.() -> T): T? =
        guarded { if (account == owner) queries.block() else null }

    /**
     * Runs [block] if [owner] is still signed in and, for a [tree], its data wasn't forgotten
     * since [generation] was noted (null when it couldn't be: then nothing is saved).
     */
    private suspend fun write(owner: String, tree: String? = null, generation: Generation? = null, block: OfflineQueries.() -> Unit) {
        guarded {
            val current = tree == null || (generation != null && generations[tree]?.any == generation.any)
            if (account == owner && current) queries.block()
        }
    }

    private fun background(block: OfflineQueries.() -> Unit) {
        scope.launch { guarded { queries.block() } }
    }

    private suspend fun <T> guarded(block: () -> T): T? = try {
        withContext(io) { lock.withLock { block() } }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // A cache that fails (disk full, a corrupt file) only costs the offline copy.
        null
    }

    companion object {
        /** Profile photos kept for offline use (decisions table, "Offline cache (FT-022)"). */
        const val DEFAULT_PHOTO_CAP_BYTES: Long = 50L * 1024 * 1024

        /** The database file's name on Android and iOS. */
        const val DATABASE_NAME = "family_tree_offline.db"
    }
}
