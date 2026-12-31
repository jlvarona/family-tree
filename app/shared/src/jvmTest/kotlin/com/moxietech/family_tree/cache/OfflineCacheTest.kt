package com.moxietech.family_tree.cache

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.cache.db.OfflineDatabase
import com.moxietech.family_tree.client.ApiException
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.client.FamilyTreeApi
import com.moxietech.family_tree.graph
import com.moxietech.family_tree.person
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.serializer
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** FT-022: the offline cache against a real (in-memory) SQLite database. */
@OptIn(ExperimentalCoroutinesApi::class)
class OfflineCacheTest {
    private var clock = 1_000L

    private fun TestScope.newCache(photoCap: Long = OfflineCache.DEFAULT_PHOTO_CAP_BYTES): OfflineCache {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OfflineDatabase.Schema.create(driver)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        return OfflineCache(driver, io = dispatcher, scope = CoroutineScope(dispatcher), photoCapBytes = photoCap, now = { clock })
    }

    private val offline: suspend () -> String = { throw ApiException(ApiFailure.UNAVAILABLE) }

    private suspend fun OfflineCache.text(key: String, tree: String? = "t1", treeRecord: Boolean = false, call: suspend () -> String) =
        read(key, tree, String.serializer(), treeRecord, call)

    /** [block]'s value and, from its [CacheOrigin], when the saved copy it was served from was saved. */
    private suspend fun <T> origin(block: suspend () -> T): Pair<T, Long?> {
        val origin = CacheOrigin()
        val value = withContext(origin) { block() }
        return value to origin.savedAt
    }

    @Test
    fun anAnswerIsSavedAndReturnedWhenTheServerCannotBeReached() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        assertEquals("fresh" to null, origin { cache.text("k") { "fresh" } })

        clock = 5_000L
        // The saved copy, marked with when it was saved, not when it was read.
        assertEquals("fresh" to 1_000L, origin { cache.text("k", call = offline) })

        // The server again: online, and the newer answer replaces the saved one.
        assertEquals("newer" to null, origin { cache.text("k") { "newer" } })
        assertEquals("newer" to 5_000L, origin { cache.text("k", call = offline) })
    }

    /** PR #98 review: the same read asked twice, the first answered last. */
    @Test
    fun anAnswerNeverReplacesOneAskedForLater() = runTest {
        for (tree in listOf(null, "t1")) {
            val cache = newCache()
            cache.onSignedIn("user-1")
            val release = CompletableDeferred<String>()
            val first = async { cache.text("k", tree) { release.await() } }
            runCurrent()
            cache.text("k", tree) { "newer" }
            release.complete("older")
            assertEquals("older", first.await())
            assertEquals("newer", cache.text("k", tree, call = offline), "tree=$tree")
        }
    }

    @Test
    fun aLateAnswerIsStillSavedWhenTheReadAskedForLaterFailed() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        val release = CompletableDeferred<String>()
        val first = async { cache.text("k", tree = null) { release.await() } }
        runCurrent()
        assertFailsWith<ApiException> { cache.text("k", tree = null, call = offline) }
        release.complete("late")
        first.await()
        assertEquals("late", cache.text("k", tree = null, call = offline))
    }

    @Test
    fun nothingSavedMeansTheFailureStands() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        val failure = assertFailsWith<ApiException> { cache.text("never-read", call = offline) }
        assertEquals(ApiFailure.UNAVAILABLE, failure.failure)
    }

    @Test
    fun anAnswerArrivingAfterItsTreeWasForgottenIsNotSaved() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        cache.text("person/t1/p1") { "before" }
        // A person read for t1 is on its way when the tree's bundle is refused.
        val release = CompletableDeferred<String>()
        val pending = async { cache.text("person/t1/p1") { release.await() } }
        runCurrent()
        assertFailsWith<ApiException> { cache.text("graph/t1", treeRecord = true) { throw ApiException(ApiFailure.FORBIDDEN) } }
        release.complete("private, from before the revocation")
        assertEquals("private, from before the revocation", pending.await())
        // Not saved: offline, nothing of t1 is left.
        assertFailsWith<ApiException> { cache.text("person/t1/p1", call = offline) }
        // A request started after the deletion is saved again.
        cache.text("person/t1/p1") { "after" }
        assertEquals("after", cache.text("person/t1/p1", call = offline))
    }

    @Test
    fun anAnswerArrivingAfterItsTreeLeftTheListIsNotSaved() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        // Never saved before: the request alone ties the tree to it.
        val release = CompletableDeferred<String>()
        val pending = async { cache.text("graph/t9", tree = "t9") { release.await() } }
        runCurrent()
        cache.keepOnlyTrees(listOf("t1"))
        release.complete("t9's bundle")
        pending.await()
        assertFailsWith<ApiException> { cache.text("graph/t9", tree = "t9", call = offline) }
    }

    @Test
    fun aPhotoArrivingAfterItsTreeWasForgottenIsNotKept() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        val release = CompletableDeferred<ByteArray>()
        val pending = async { cache.photo("t1", "m1") { release.await() } }
        runCurrent()
        assertFailsWith<ApiException> { cache.text("tree/t1", treeRecord = true) { throw ApiException(ApiFailure.NOT_FOUND) } }
        release.complete(byteArrayOf(7))
        pending.await()
        assertFailsWith<ApiException> { cache.photo("t1", "m1") { throw ApiException(ApiFailure.UNAVAILABLE) } }
    }

    private val refused: suspend () -> Nothing = { throw ApiException(ApiFailure.FORBIDDEN) }

    /** PR #98 review: refusals asked for before the tree was forgotten (joined) and read again. */
    @Test
    fun aRefusalFromBeforeTheTreeWasForgottenDeletesNothingSavedSince() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        val release = CompletableDeferred<Unit>()
        val pending = listOf(
            async { runCatching { cache.text("graph/t1", treeRecord = true) { release.await(); refused() } } },
            async { runCatching { cache.text("person/t1/p1") { release.await(); refused() } } },
            async { runCatching { cache.photo("t1", "m1") { release.await(); refused() } } },
        )
        runCurrent()
        cache.forgetTree("t1")
        cache.text("graph/t1", treeRecord = true) { "joined" }
        cache.text("person/t1/p1") { "p1" }
        cache.photo("t1", "m1") { byteArrayOf(1) }

        release.complete(Unit)
        pending.forEach { assertEquals(ApiFailure.FORBIDDEN, (it.await().exceptionOrNull() as ApiException).failure) }
        assertEquals("joined", cache.text("graph/t1", call = offline))
        assertEquals("p1", cache.text("person/t1/p1", call = offline))
        assertContentEquals(byteArrayOf(1), cache.photo("t1", "m1") { throw ApiException(ApiFailure.UNAVAILABLE) })

        // A refusal asked for now still deletes the tree.
        assertFailsWith<ApiException> { cache.text("graph/t1", treeRecord = true, call = refused) }
        assertFailsWith<ApiException> { cache.text("person/t1/p1", call = offline) }
    }

    @Test
    fun aTreesRefusalStillDeletesItAfterOneOfItsAnswersWasRefusedMeanwhile() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        cache.text("person/t1/p2") { "p2" }
        val release = CompletableDeferred<Unit>()
        val pending = async { runCatching { cache.text("graph/t1", treeRecord = true) { release.await(); refused() } } }
        runCurrent()
        assertFailsWith<ApiException> { cache.text("person/t1/p1", call = refused) }
        release.complete(Unit)
        pending.await()
        assertFailsWith<ApiException> { cache.text("person/t1/p2", call = offline) }
    }

    @Test
    fun withoutASessionNothingIsSaved() = runTest {
        val cache = newCache()
        assertEquals("fresh", cache.text("k") { "fresh" })
        cache.onSignedIn("user-1")
        assertFailsWith<ApiException> { cache.text("k", call = offline) }
    }

    @Test
    fun otherFailuresNeverFallBack() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        cache.text("k") { "saved" }
        for (failure in listOf(ApiFailure.SESSION_EXPIRED, ApiFailure.SERVER, ApiFailure.INVALID)) {
            assertEquals(failure, assertFailsWith<ApiException> { cache.text("k") { throw ApiException(failure) } }.failure)
        }
        // Still saved: those failures don't say the data is gone.
        assertEquals("saved", cache.text("k", call = offline))
    }

    @Test
    fun aMissingRecordForgetsOnlyThatAnswer() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        cache.text("person/t1/p1") { "p1" }
        cache.text("person/t1/p2") { "p2" }
        assertFailsWith<ApiException> { cache.text("person/t1/p1") { throw ApiException(ApiFailure.NOT_FOUND) } }
        assertFailsWith<ApiException> { cache.text("person/t1/p1", call = offline) }
        assertEquals("p2", cache.text("person/t1/p2", call = offline))
    }

    @Test
    fun aTreeThatIsNoLongerReadableForgetsEverythingOfIt() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        cache.text("graph/t1", treeRecord = true) { "bundle" }
        cache.text("person/t1/p1") { "p1" }
        cache.text("person/t2/p9", tree = "t2") { "other tree" }
        cache.photo("t1", "m1") { byteArrayOf(1) }

        val refused = assertFailsWith<ApiException> {
            cache.text("graph/t1", treeRecord = true) { throw ApiException(ApiFailure.FORBIDDEN) }
        }
        assertEquals(ApiFailure.FORBIDDEN, refused.failure)
        assertFailsWith<ApiException> { cache.text("person/t1/p1", call = offline) }
        assertFailsWith<ApiException> { cache.photo("t1", "m1") { throw ApiException(ApiFailure.UNAVAILABLE) } }
        assertEquals("other tree", cache.text("person/t2/p9", tree = "t2", call = offline))
    }

    @Test
    fun treesNoLongerListedAreForgotten() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        cache.text("graph/t1") { "one" }
        cache.text("graph/t2", tree = "t2") { "two" }
        cache.text("me", tree = null) { "account" }
        cache.keepOnlyTrees(listOf("t2"))
        assertFailsWith<ApiException> { cache.text("graph/t1", call = offline) }
        assertEquals("two", cache.text("graph/t2", tree = "t2", call = offline))
        assertEquals("account", cache.text("me", tree = null, call = offline))
    }

    @Test
    fun signingOutForgetsEverything() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        cache.text("k") { "saved" }
        cache.photo("t1", "m1") { byteArrayOf(1) }
        cache.onSignedOut()
        cache.onSignedIn("user-1")
        assertFailsWith<ApiException> { cache.text("k", call = offline) }
        assertFailsWith<ApiException> { cache.photo("t1", "m1") { throw ApiException(ApiFailure.UNAVAILABLE) } }
    }

    @Test
    fun anotherAccountNeverSeesTheFirstOnesData() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        cache.text("k") { "user 1's" }
        cache.onSignedIn("user-2")
        assertFailsWith<ApiException> { cache.text("k", call = offline) }
        cache.onSignedIn("user-1")
        // user-2 signing in deleted it for good.
        assertFailsWith<ApiException> { cache.text("k", call = offline) }
    }

    @Test
    fun anAnswerArrivingAfterSignOutIsNotSaved() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        val release = CompletableDeferred<String>()
        val pending = async { cache.text("k") { release.await() } }
        cache.onSignedOut()
        release.complete("late")
        assertEquals("late", pending.await())
        cache.onSignedIn("user-1")
        assertFailsWith<ApiException> { cache.text("k", call = offline) }
    }

    @Test
    fun photosAreKeptWithinTheCapLeastRecentlyUsedFirstOut() = runTest {
        val cache = newCache(photoCap = 10)
        cache.onSignedIn("user-1")
        val unavailable: suspend () -> ByteArray = { throw ApiException(ApiFailure.UNAVAILABLE) }
        clock = 1; cache.photo("t1", "a") { ByteArray(4) { 1 } }
        clock = 2; cache.photo("t1", "b") { ByteArray(4) { 2 } }
        clock = 3; assertContentEquals(ByteArray(4) { 1 }, cache.photo("t1", "a", unavailable)) // a used again
        clock = 4; cache.photo("t1", "c") { ByteArray(4) { 3 } } // 12 bytes: b, the oldest used, goes
        assertFailsWith<ApiException> { cache.photo("t1", "b", unavailable) }
        assertContentEquals(ByteArray(4) { 1 }, cache.photo("t1", "a", unavailable))
        assertContentEquals(ByteArray(4) { 3 }, cache.photo("t1", "c", unavailable))
        // Larger than the cap on its own: shown, never kept.
        assertEquals(11, cache.photo("t1", "big") { ByteArray(11) }.size)
        assertFailsWith<ApiException> { cache.photo("t1", "big", unavailable) }
    }

    /** Every call fails unless the test overrides it. */
    private val unusedApi = Proxy.newProxyInstance(FamilyTreeApi::class.java.classLoader, arrayOf(FamilyTreeApi::class.java)) { _, method, _ ->
        error("unexpected call: ${method.name}")
    } as FamilyTreeApi

    /** FT-149: a list from before joining t2, answered late or saved, doesn't delete t2's new copy. */
    @Test
    fun aTreeListFromBeforeJoiningDeletesNothingOfTheTreeJoined() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        val release = CompletableDeferred<Unit>()
        var reachable = true
        val server = object : FamilyTreeApi by unusedApi {
            override suspend fun trees(): List<TreeDto> {
                release.await()
                return if (reachable) listOf(TreeDto("t1", "Ours", "owner", 1)) else throw ApiException(ApiFailure.UNAVAILABLE)
            }
        }
        val api = CachingFamilyTreeApi(server, cache)
        val pending = async { api.trees() }
        runCurrent()
        cache.forgetTree("t2")
        cache.text("graph/t2", tree = "t2", treeRecord = true) { "joined" }
        release.complete(Unit)
        pending.await()
        assertEquals("joined", cache.text("graph/t2", tree = "t2", call = offline))

        reachable = false
        assertEquals(listOf("t1"), api.trees().map { it.id })
        assertEquals("joined", cache.text("graph/t2", tree = "t2", call = offline))
    }

    @Test
    fun theCachingApiServesSavedReadsAndForgetsTreesNoLongerListed() = runTest {
        val cache = newCache()
        cache.onSignedIn("user-1")
        var reachable = true
        var trees = listOf(TreeDto("t1", "Ours", "owner", 1), TreeDto("t2", "Theirs", "owner", 1))
        val bundle = graph(listOf("p1", "p2"))
        val server = object : FamilyTreeApi by unusedApi {
            override suspend fun trees(): List<TreeDto> = if (reachable) trees else throw ApiException(ApiFailure.UNAVAILABLE)

            override suspend fun graph(treeId: String) = if (reachable) bundle else throw ApiException(ApiFailure.UNAVAILABLE)

            override suspend fun person(treeId: String, personId: String) =
                if (reachable) person(personId) else throw ApiException(ApiFailure.UNAVAILABLE)
        }
        val api = CachingFamilyTreeApi(server, cache)
        api.trees()
        api.graph("t2")
        api.person("t2", "p1")

        reachable = false
        assertEquals(listOf("t1", "t2"), api.trees().map { it.id })
        assertEquals(bundle, api.graph("t2"))
        assertEquals("p1", api.person("t2", "p1").id)
        assertFailsWith<ApiException> { api.person("t2", "p2") }

        // t2 is gone from the list: its saved data goes with it.
        reachable = true
        trees = listOf(TreeDto("t1", "Ours", "owner", 1))
        api.trees()
        reachable = false
        assertFailsWith<ApiException> { api.graph("t2") }
        assertFailsWith<ApiException> { api.person("t2", "p1") }
    }

    @Test
    fun aSavedDateFormatStaysOfflineAlsoOverAnOlderRead() = runTest {
        val before = com.moxietech.family_tree.api.AccountDto("a1", "dev@example.com", "Dev", "en")
        val oldRead = CompletableDeferred<Unit>()
        var reads = 0
        var reachable = true
        val server = object : FamilyTreeApi by unusedApi {
            override suspend fun me() = when {
                !reachable -> throw ApiException(ApiFailure.UNAVAILABLE)
                reads++ == 0 -> before.also { oldRead.await() }
                else -> before
            }

            override suspend fun updateDateFormat(dateFormat: String) =
                if (reachable) before.copy(dateFormat = dateFormat) else throw ApiException(ApiFailure.UNAVAILABLE)
        }
        val cache = newCache()
        cache.onSignedIn("u1")
        val api = CachingFamilyTreeApi(server, cache)
        val slow = async { api.me() }
        runCurrent()
        api.updateDateFormat("MONTH_NAME")
        oldRead.complete(Unit)
        slow.await()

        reachable = false
        assertFailsWith<ApiException> { api.updateDateFormat("DAY_MONTH_YEAR") }
        assertEquals("MONTH_NAME", api.me().dateFormat, "neither the older read nor the failed change replaced it")
    }

    /** PR #109 review: the read of a profile edit, begun while a format change was on its way and answered after it. */
    @Test
    fun aReadBegunDuringADateFormatChangeKeepsItsDetailsAndTheNewFormat() = runTest {
        val before = com.moxietech.family_tree.api.AccountDto("u1", "old@example.com", "Old", "en", emailVerified = true)
        val edited = before.copy(email = "new@example.com", displayName = "New", emailVerified = false)
        val answers = ArrayDeque<Pair<com.moxietech.family_tree.api.AccountDto, CompletableDeferred<Unit>>>()
        val changed = CompletableDeferred<Unit>()
        val server = object : FamilyTreeApi by unusedApi {
            override suspend fun me(): com.moxietech.family_tree.api.AccountDto {
                val (answer, gate) = answers.removeFirstOrNull() ?: throw ApiException(ApiFailure.UNAVAILABLE)
                gate.await()
                return answer
            }

            override suspend fun updateDateFormat(dateFormat: String): com.moxietech.family_tree.api.AccountDto {
                changed.await()
                return before.copy(dateFormat = dateFormat)
            }
        }
        val cache = newCache()
        cache.onSignedIn("u1")
        val api = CachingFamilyTreeApi(server, cache)
        val (earlier, during, after) = List(3) { CompletableDeferred<Unit>() }
        answers += before to earlier
        val earlierRead = async { api.me() }
        runCurrent()
        val change = async { api.updateDateFormat("MONTH_NAME") }
        runCurrent()
        answers += edited to during
        val duringRead = async { api.me() }
        runCurrent()
        changed.complete(Unit)
        change.await()
        during.complete(Unit)
        duringRead.await()
        assertEquals(edited.copy(dateFormat = "MONTH_NAME"), api.me())
        earlier.complete(Unit)
        earlierRead.await()
        assertEquals(edited.copy(dateFormat = "MONTH_NAME"), api.me(), "the read from before the change isn't saved")

        // One begun after the change carries the format as it is by then, set on another device, say.
        answers += edited.copy(dateFormat = "YEAR_MONTH_DAY") to after
        after.complete(Unit)
        api.me()
        assertEquals("YEAR_MONTH_DAY", api.me().dateFormat)
    }

    /** FT-161: the change's late answer carries the details from before a profile edit read meanwhile. */
    @Test
    fun aDateFormatAnswerKeepsDetailsReadSinceItWasSent() = runTest {
        val before = com.moxietech.family_tree.api.AccountDto("u1", "old@example.com", "Old", "en")
        val changed = CompletableDeferred<Unit>()
        var reachable = true
        val server = object : FamilyTreeApi by unusedApi {
            override suspend fun me() = if (reachable) before.copy(email = "new@example.com", displayName = "New") else throw ApiException(ApiFailure.UNAVAILABLE)

            override suspend fun updateDateFormat(dateFormat: String): com.moxietech.family_tree.api.AccountDto {
                changed.await()
                return before.copy(dateFormat = dateFormat)
            }
        }
        val cache = newCache()
        cache.onSignedIn("u1")
        val api = CachingFamilyTreeApi(server, cache)
        val change = async { api.updateDateFormat("MONTH_NAME") }
        runCurrent()
        api.me()
        changed.complete(Unit)
        change.await()
        reachable = false
        assertEquals(before.copy(email = "new@example.com", displayName = "New", dateFormat = "MONTH_NAME"), api.me())
    }
}
