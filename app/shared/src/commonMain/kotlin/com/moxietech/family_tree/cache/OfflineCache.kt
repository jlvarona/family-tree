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
 * of the tree's data), so a late answer never brings back data that was deleted. Failures of the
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

    /** Per tree, advanced whenever its saved data is deleted. Only read or changed under [lock]. */
    private val generations = mutableMapOf<String, Long>()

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
        val generation = treeId?.let { generationOf(it) }
        val value = try {
            call()
        } catch (e: ApiException) {
            when (e.failure) {
                ApiFailure.UNAVAILABLE -> return saved(owner, key, serializer) ?: throw e
                ApiFailure.FORBIDDEN, ApiFailure.NOT_FOUND -> {
                    forget(owner, key, treeId, wholeTree = treeRecord)
                    throw e
                }
                else -> throw e
            }
        }
        val body = json.encodeToString(serializer, value)
        write(owner, treeId, generation) { saveResponse(owner, key, treeId, body, now()) }
        return value
    }

    /** After the tree list loaded: trees no longer listed (access revoked, deleted) are forgotten. */
    suspend fun keepOnlyTrees(treeIds: Collection<String>) {
        val owner = account ?: return
        write(owner) {
            // Also trees with a request on its way, so its answer isn't saved afterwards.
            forgetTrees(generations.keys - treeIds.toSet())
            transaction {
                deleteResponsesOutside(owner, treeIds)
                deletePhotosOutside(owner, treeIds)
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
                    write(owner) { deletePhoto(owner, treeId, mediaId) }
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

    private suspend fun generationOf(treeId: String): Long? = guarded { generations.getOrPut(treeId) { 0L } }

    private fun forgetTrees(treeIds: Collection<String>) {
        treeIds.toList().forEach { generations[it] = (generations[it] ?: 0L) + 1 }
    }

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
    private suspend fun forget(owner: String, key: String, tree: String?, wholeTree: Boolean) = write(owner) {
        if (tree != null) forgetTrees(listOf(tree))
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
    private suspend fun write(owner: String, tree: String? = null, generation: Long? = null, block: OfflineQueries.() -> Unit) {
        guarded {
            val current = tree == null || (generation != null && generations[tree] == generation)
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
