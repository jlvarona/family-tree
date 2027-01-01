package com.moxietech.family_tree.cache

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.moxietech.family_tree.FakeBridge
import com.moxietech.family_tree.FakeTransfer
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.CitationDto
import com.moxietech.family_tree.api.EventDto
import com.moxietech.family_tree.api.MediaDownloadDto
import com.moxietech.family_tree.api.MemberDto
import com.moxietech.family_tree.api.RedeemInvitationResponse
import com.moxietech.family_tree.api.SourceDto
import com.moxietech.family_tree.api.TreeCapabilitiesDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.auth.AuthSession
import com.moxietech.family_tree.auth.AuthState
import com.moxietech.family_tree.auth.AccountAction
import com.moxietech.family_tree.auth.AccountActionOutcome
import com.moxietech.family_tree.auth.AccountActionResult
import com.moxietech.family_tree.cache.db.OfflineDatabase
import com.moxietech.family_tree.client.ApiException
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.client.FamilyTreeApi
import com.moxietech.family_tree.domain.CitationTarget
import com.moxietech.family_tree.graph
import com.moxietech.family_tree.navigation.Route
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.api.UpdateUnionRequest
import com.moxietech.family_tree.client.WriteResult
import com.moxietech.family_tree.domain.UnionType
import com.moxietech.family_tree.state.AccountMessage
import com.moxietech.family_tree.state.EditorAction
import com.moxietech.family_tree.state.EditorError
import com.moxietech.family_tree.state.EditorStart
import com.moxietech.family_tree.union
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.Loadable
import com.moxietech.family_tree.state.PhotoKey
import com.moxietech.family_tree.state.valueOrNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** FT-022: the controller with the offline cache: the banner, "Try again", sign-out, photos and scans. */
@OptIn(ExperimentalCoroutinesApi::class)
class OfflineControllerTest {
    private class Session : AuthSession {
        override val state = MutableStateFlow<AuthState>(AuthState.Starting)

        override suspend fun start() {
            state.value = AuthState.SignedIn("user-1")
        }

        override suspend fun signIn(returnRoute: String) = Unit

        override val accountAction = MutableStateFlow<AccountActionResult?>(null)

        override fun accountActionShown() = Unit

        override suspend fun renew() = true

        override suspend fun openAccountAction(action: AccountAction, returnRoute: String, wanted: () -> Boolean) = false

        override fun signOut() {
            state.value = AuthState.SignedOut()
        }
    }

    private val unusedApi = Proxy.newProxyInstance(FamilyTreeApi::class.java.classLoader, arrayOf(FamilyTreeApi::class.java)) { _, method, _ ->
        error("unexpected call: ${method.name}")
    } as FamilyTreeApi

    private val unavailable = ApiException(ApiFailure.UNAVAILABLE)

    /**
     * A server whose reads succeed while [reachable]; [graphGate] and [capabilitiesGate], when
     * set, hold that response until the test completes them (a value, or [unavailable]).
     */
    private inner class Server : FamilyTreeApi by unusedApi {
        var reachable = true
        var graphGate: CompletableDeferred<TreeGraphDto>? = null
        var capabilitiesGate: CompletableDeferred<TreeCapabilitiesDto>? = null
        var bundle = graph(listOf("p1", "p2"))

        /** FT-114: the versions each partnership update was sent with; the first [updateConflicts] are `409`s. */
        val updateVersions = mutableListOf<Long>()
        var updateConflicts = 0

        override suspend fun updateUnion(treeId: String, unionId: String, request: UpdateUnionRequest): WriteResult<UnionDto> = online {
            updateVersions += request.version
            if (updateConflicts > 0) {
                updateConflicts--
                throw ApiException(ApiFailure.CONFLICT)
            }
            WriteResult.Applied(bundle.unions.single { it.id == unionId })
        }

        private fun <T> online(value: () -> T): T = if (reachable) value() else throw unavailable

        /** FT-149: joining succeeds, then the server can't be reached (unless [reachableAfterJoining]). */
        var reachableAfterJoining = false

        override suspend fun redeemInvitation(treeId: String, token: String) = online {
            RedeemInvitationResponse(MemberDto(treeId, "a1", "Dev", null, "ACTIVE", 1), emptyList())
        }.also { reachable = reachableAfterJoining }

        var account = AccountDto("a1", "dev@example.com", "Dev", "en", matchesSignIn = true)

        /** FT-161: each account read takes the next one, if any, and waits for its answer (or [unavailable]). */
        val meGates = ArrayDeque<CompletableDeferred<AccountDto>>()

        override suspend fun me() = meGates.removeFirstOrNull()?.await() ?: online { account }

        /** When set, holds the tree list until the test completes it. */
        var treesGate: CompletableDeferred<List<TreeDto>>? = null

        override suspend fun trees() = treesGate?.await() ?: online { listOf(TreeDto("t1", "Ours", "a1", 1), TreeDto(TREE_ID, "Person page tree", "a1", 1)) }

        /** Citations only: false makes just that endpoint unreachable. */
        var citationsReachable = true

        override suspend fun tree(treeId: String) = online { TreeDto(treeId, "Ours", "a1", 1) }

        override suspend fun graph(treeId: String) = graphGate?.await() ?: online { bundle }

        override suspend fun capabilities(treeId: String) = capabilitiesGate?.await() ?: online {
            TreeCapabilitiesDto(treeId, isOwner = true, canEdit = true, canWriteTreeWide = true, canReview = true, proposals = false)
        }

        override suspend fun person(treeId: String, personId: String) = online { com.moxietech.family_tree.person(personId) }

        override suspend fun events(treeId: String, personId: String) = online { emptyList<EventDto>() }

        override suspend fun sources(treeId: String) = online { emptyList<SourceDto>() }

        override suspend fun citations(treeId: String, target: CitationTarget) =
            if (citationsReachable) online { emptyList<CitationDto>() } else throw unavailable

        override suspend fun mediaDownload(treeId: String, mediaId: String) =
            online { MediaDownloadDto(mediaId, "https://store.example/$mediaId", "image/jpeg", "2026-12-02T00:05:00Z") }
    }

    private class Setup(val cache: OfflineCache, val database: OfflineDatabase, val scope: CoroutineScope)

    private fun TestScope.setup(): Setup {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OfflineDatabase.Schema.create(driver)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val scope = CoroutineScope(dispatcher)
        return Setup(OfflineCache(driver, io = dispatcher, scope = scope, now = { 42_000L }), OfflineDatabase(driver), scope)
    }

    private fun Setup.controller(server: Server, session: Session = Session(), transfer: FakeTransfer = FakeTransfer(), bridge: FakeBridge = FakeBridge()) =
        FamilyTreeController(session, CachingFamilyTreeApi(server, cache), bridge, scope, transfer = transfer, offline = cache)

    /** PR #109 review: *Try again* on the banner, answered from the saved copy while a profile edit is being read. */
    @Test
    fun aSavedCopyNeverStandsInForTheConfirmedProfileWhicheverAnswerComesFirst() = runTest {
        for (copyFirst in listOf(true, false)) {
            val server = Server()
            val session = Session()
            val setup = setup()
            setup.cache.onSignedIn("user-1")
            CachingFamilyTreeApi(server, setup.cache).me()
            server.reachable = false
            val controller = setup.controller(server, session)
            controller.start()
            fun shown() = controller.state.value.account as Loadable.Ready
            assertEquals("dev@example.com" to 42_000L, shown().value.email to shown().savedAt)

            server.reachable = true
            val edited = server.account.copy(email = "new@example.com", emailVerified = false)
            val edit = CompletableDeferred<AccountDto>()
            val retry = CompletableDeferred<AccountDto>()
            server.meGates += listOf(edit, retry)
            session.accountAction.value = AccountActionResult(AccountAction.EDIT_PROFILE, AccountActionOutcome.CHANGED)
            controller.refresh()
            assertEquals(0, server.meGates.size, "both are on their way")
            assertEquals(AccountMessage.PROFILE_CHECKING, controller.state.value.accountMessage)
            if (copyFirst) {
                retry.completeExceptionally(unavailable)
                assertEquals(AccountMessage.PROFILE_CHECKING, controller.state.value.accountMessage)
                edit.complete(edited)
            } else {
                edit.complete(edited)
                retry.completeExceptionally(unavailable)
            }
            assertEquals(Loadable.Ready(edited), shown())
            assertEquals(AccountMessage.PROFILE_CONFIRMED, controller.state.value.accountMessage)

            // The saved copy still shows once nothing else came since.
            server.reachable = false
            controller.refresh()
            assertEquals("new@example.com" to 42_000L, shown().value.email to shown().savedAt)
        }
    }

    @Test
    fun reviewingAConflictOfflineKeepsTheConflictAndNeverTakesTheSavedCopyForTheLatest() = runTest {
        val server = Server()
        server.bundle = graph(listOf("p1", "p2"), union("u1", "p1", "p2").copy(version = 3))
        val controller = setup().controller(server)
        controller.start()
        controller.navigate(Route.Tree(TREE_ID))
        controller.openRelationshipEditor(EditorStart.EditPartnership("u1"))
        controller.editRelationship(EditorAction.SetType(UnionType.PARTNERS))
        server.updateConflicts = 1
        controller.saveRelationship()
        assertEquals(EditorError.CHANGED, controller.state.value.editor?.error)

        // PR #41 review: offline, the only answer is the saved copy (still version 3).
        server.reachable = false
        server.bundle = graph(listOf("p1", "p2"), union("u1", "p1", "p2").copy(version = 4))
        controller.reloadForReview()
        assertEquals(EditorError.CHANGED_OFFLINE, controller.state.value.editor?.error, "the conflict stays open")
        assertNull((controller.state.value.treeScreen?.graph as Loadable.Ready).savedAt, "the screen still shows what the server sent")
        assertNull(controller.state.value.offlineSince)

        // Online again: the latest version is read, the choices are kept and the save uses it.
        server.reachable = true
        controller.reloadForReview()
        assertNull(controller.state.value.editor?.error)
        assertEquals(UnionType.PARTNERS, controller.state.value.editor?.partnership?.type)
        controller.saveRelationship()
        assertEquals(listOf(3L, 4L), server.updateVersions)
        assertNull(controller.state.value.editor)
    }

    /** FT-157: the people, the lines and the count offline all come from the latest saved tree. */
    @Test
    fun bloodlineOfflineFollowsTheTreeSavedLastNotTheOneItWasViewedWith() = runTest {
        val server = Server()
        val people = listOf("ana", "luis", "eva")
        val family = union("U", "ana", null, "eva")
        val other = union("L", "luis", null).copy(children = listOf(family.children.single().copy(parents = emptyList())))
        server.bundle = graph(people, family, other)
        val controller = setup().controller(server)
        fun shown() = controller.state.value.treeScreen!!.let { com.moxietech.family_tree.tree.TreeSlicer.bloodline(it.graph.valueOrNull!!, it.rootPersonId!!) }
        controller.start()
        controller.navigate(Route.Tree(TREE_ID, com.moxietech.family_tree.navigation.TreeViewKind.BLOODLINE, "ana"))
        assertEquals(listOf("ana", "eva"), shown().personIds)
        assertEquals(0, shown().notSpecifiedLinks, "Luis isn't an ancestor of Ana")

        // The only biological link becomes Step, seen in Whole tree.
        controller.navigate(Route.Tree(TREE_ID, rootPersonId = "ana"))
        server.bundle = graph(people, family.copy(children = family.children.map { c -> c.copy(parents = c.parents.map { it.copy(relation = "STEP") }) }), other)
        controller.refresh()

        server.reachable = false
        controller.navigate(Route.Trees)
        controller.navigate(Route.Tree(TREE_ID, com.moxietech.family_tree.navigation.TreeViewKind.BLOODLINE, "ana"))
        controller.refresh()
        assertEquals(42_000L, controller.state.value.offlineSince)
        assertEquals(listOf("ana"), shown().personIds)
        assertEquals(emptyList(), shown().unions)
        // From Eva, the same saved tree: the Step parent is out, the Not specified one is counted.
        controller.centerOn("eva")
        assertEquals(listOf("eva"), shown().personIds)
        assertEquals(1, shown().notSpecifiedLinks)
    }

    /** FT-162: the calendar reads the saved tree, says so, and follows a correction once online again. */
    @Test
    fun theCalendarIsReadableOfflineAndFollowsTheNextRefresh() = runTest {
        val server = Server()
        fun born(date: String) = listOf(com.moxietech.family_tree.api.LifeEventDto("e", "p1", "BIRTH", com.moxietech.family_tree.api.GedcomDateDto(date, null, null)))
        val viewer = com.moxietech.family_tree.state.Viewer(TreeDto(TREE_ID, "Ours", "a1", 1), server.account)
        server.bundle = graph(listOf("p1", "p2")).copy(lifeEvents = born("1901-03-12"))
        val controller = setup().controller(server)
        fun birthdays() = com.moxietech.family_tree.state.Anniversaries.of(controller.state.value.treeScreen!!.graph.valueOrNull!!, viewer)
            // 2027-03-12 and 13.
            .let { all -> listOf(20889L, 20890L).map { all.on(it).size } }
        controller.start()
        controller.navigate(Route.Tree(TREE_ID))
        controller.navigate(Route.Trees)
        server.reachable = false
        server.bundle = server.bundle.copy(lifeEvents = born("1901-03-13"))
        controller.navigate(Route.Tree(TREE_ID))
        controller.openCalendar()
        assertEquals(42_000L, controller.state.value.offlineSince)
        assertEquals(listOf(1, 0), birthdays())

        server.reachable = true
        controller.refresh()
        assertNull(controller.state.value.offlineSince)
        assertEquals(listOf(0, 1), birthdays())
        assertNotNull(controller.state.value.treeScreen?.calendar)
    }

    @Test
    fun aCopySavedBeforeJoiningIsNeverShownAsTheTreeJoined() = runTest {
        val server = Server()
        val bridge = FakeBridge()
        val controller = setup().controller(server, bridge = bridge)
        controller.start()
        controller.navigate(Route.Tree("t1"))
        controller.navigate(Route.Tree(TREE_ID))
        bridge.changeHash("/trees/$TREE_ID/join?token=${"A".repeat(42)}b")
        controller.acceptInvitation()

        assertEquals(Route.Tree(TREE_ID), controller.state.value.route)
        assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), controller.state.value.treeScreen?.graph)
        assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), controller.state.value.treeScreen?.tree)

        server.reachable = true
        controller.retry()
        assertEquals(server.bundle, controller.state.value.treeScreen?.graph?.valueOrNull)

        // Another tree's copy is still there offline.
        server.reachable = false
        controller.navigate(Route.Tree("t1"))
        assertEquals(42_000L, controller.state.value.offlineSince)
        assertEquals(server.bundle, controller.state.value.treeScreen?.graph?.valueOrNull)
    }

    /** PR #98 review: the bundle's refusal from before joining arrives after the joined tree was saved. */
    @Test
    fun aRefusalFromBeforeJoiningLeavesTheJoinedTreeReadableOffline() = runTest {
        val server = Server().apply { reachableAfterJoining = true }
        val bridge = FakeBridge()
        val setup = setup()
        val controller = setup.controller(server, bridge = bridge)
        controller.start()
        val gate = CompletableDeferred<TreeGraphDto>().also { server.graphGate = it }
        controller.navigate(Route.Tree(TREE_ID))
        bridge.changeHash("/trees/$TREE_ID/join?token=${"A".repeat(42)}b")
        server.graphGate = null
        controller.acceptInvitation()
        gate.completeExceptionally(ApiException(ApiFailure.FORBIDDEN))
        assertEquals(server.bundle, controller.state.value.treeScreen?.graph?.valueOrNull)

        server.reachable = false
        val restarted = setup.controller(server)
        restarted.start()
        restarted.navigate(Route.Tree(TREE_ID))
        assertEquals(server.bundle, restarted.state.value.treeScreen?.graph?.valueOrNull)
        assertEquals(TREE_ID, restarted.state.value.treeScreen?.tree?.valueOrNull?.id)
    }

    /** PR #98 review: *My trees* offline lists the tree joined, whichever list was answered first. */
    @Test
    fun theTreeJoinedIsListedOfflineWhicheverListIsAnsweredFirst() = runTest {
        for (oldListFirst in listOf(true, false)) {
            val server = Server().apply { reachableAfterJoining = true }
            val bridge = FakeBridge()
            val setup = setup()
            val before = CompletableDeferred<List<TreeDto>>().also { server.treesGate = it }
            val controller = setup.controller(server, bridge = bridge)
            controller.start()
            assertEquals(Loadable.Loading, controller.state.value.trees)

            bridge.changeHash("/trees/$TREE_ID/join?token=${"A".repeat(42)}b")
            val after = CompletableDeferred<List<TreeDto>>().also { server.treesGate = it }
            controller.acceptInvitation()
            val joined = listOf(TreeDto(TREE_ID, "Joined", "a1", 1))
            if (oldListFirst) before.complete(emptyList())
            after.complete(joined)
            if (!oldListFirst) before.complete(emptyList())
            assertEquals(joined, controller.state.value.trees.valueOrNull, "oldListFirst=$oldListFirst")

            server.treesGate = null
            server.reachable = false
            val restarted = setup.controller(server)
            restarted.start()
            assertEquals(joined, restarted.state.value.trees.valueOrNull, "oldListFirst=$oldListFirst")
            restarted.navigate(Route.Tree(TREE_ID))
            assertEquals(TREE_ID, restarted.state.value.treeScreen?.tree?.valueOrNull?.id)
            assertEquals(server.bundle, restarted.state.value.treeScreen?.graph?.valueOrNull)
        }
    }

    @Test
    fun savedDataIsShownOfflineWithItsDateAndForgottenOnSignOut() = runTest {
        val server = Server()
        val session = Session()
        val controller = setup().controller(server, session)

        controller.start()
        assertEquals(listOf("t1", TREE_ID), controller.state.value.trees.valueOrNull?.map { it.id })
        assertNull(controller.state.value.offlineSince)

        // Offline: the same screen from the saved copy, saying when it was saved.
        server.reachable = false
        controller.refresh()
        assertEquals(listOf("t1", TREE_ID), controller.state.value.trees.valueOrNull?.map { it.id })
        assertEquals(42_000L, controller.state.value.offlineSince)

        // Back online: "Try again" reads everything from the server and the banner goes.
        server.reachable = true
        controller.refresh()
        assertNull(controller.state.value.offlineSince)

        // Signed out and back in while offline: nothing was kept.
        controller.signOut()
        server.reachable = false
        session.state.value = AuthState.SignedIn("user-1")
        assertIs<Loadable.Failed>(controller.state.value.trees)
        assertNull(controller.state.value.offlineSince)
    }

    @Test
    fun theBannerStaysWhileAnyShownDataIsTheSavedCopyWhateverOrderAnswersArriveIn() = runTest {
        for (graphFirst in listOf(true, false)) {
            val server = Server()
            val controller = setup().controller(server)
            controller.start()
            controller.navigate(Route.Tree("t1"))
            assertNull(controller.state.value.offlineSince, "graphFirst=$graphFirst")

            // Read again: the bundle can't be fetched (saved copy), the capabilities can.
            val graphGate = CompletableDeferred<TreeGraphDto>().also { server.graphGate = it }
            val capabilitiesGate = CompletableDeferred<TreeCapabilitiesDto>().also { server.capabilitiesGate = it }
            controller.refresh()
            val fresh = TreeCapabilitiesDto("t1", isOwner = true, canEdit = false, canWriteTreeWide = true, canReview = true, proposals = false)
            if (graphFirst) {
                graphGate.completeExceptionally(unavailable)
                capabilitiesGate.complete(fresh)
            } else {
                capabilitiesGate.complete(fresh)
                graphGate.completeExceptionally(unavailable)
            }
            val screen = controller.state.value.treeScreen!!
            assertEquals(false, screen.capabilities.valueOrNull?.canEdit, "graphFirst=$graphFirst")
            assertEquals(server.bundle, screen.graph.valueOrNull, "graphFirst=$graphFirst")
            // The family shown is still the saved copy: the banner stays.
            assertEquals(42_000L, controller.state.value.offlineSince, "graphFirst=$graphFirst")

            // Online again for everything: the banner goes.
            server.graphGate = null
            server.capabilitiesGate = null
            controller.refresh()
            assertNull(controller.state.value.offlineSince, "graphFirst=$graphFirst")
        }
    }

    @Test
    fun theBannerFollowsTheScreenOnShow() = runTest {
        val server = Server()
        val controller = setup().controller(server)
        controller.start()
        controller.navigate(Route.Tree("t1"))
        server.reachable = false
        controller.refresh()
        assertEquals(42_000L, controller.state.value.offlineSince)

        // The tree list (and account) were read again offline too: still the saved copy.
        controller.navigate(Route.Trees)
        assertEquals(42_000L, controller.state.value.offlineSince)
        // Online, "Try again" on the list reads what the list shows: no banner there.
        server.reachable = true
        controller.refresh()
        assertNull(controller.state.value.offlineSince)
        // Back to the tree: opened again, so read online, and no banner.
        controller.navigate(Route.Tree("t1"))
        assertNull(controller.state.value.offlineSince)
        // Offline again, the tree screen's saved copy brings it back; the list's own data
        // (read online) wouldn't.
        server.reachable = false
        controller.refresh()
        assertEquals(42_000L, controller.state.value.offlineSince)
    }

    @Test
    fun profilePhotosAreKeptOfflineAndCitationScansAreNot() = runTest {
        val setup = setup()
        val server = Server()
        val transfer = FakeTransfer().apply { image = byteArrayOf(4, 2) }
        val online = setup.controller(server, transfer = transfer)
        online.start()
        online.loadPhoto("t1", "profile", keepOffline = true)
        online.loadPhoto("t1", "scan", keepOffline = false)
        assertEquals(listOf("https://store.example/profile", "https://store.example/scan"), transfer.downloads)
        // Only the profile photo is on the device.
        assertEquals(listOf("profile"), setup.database.offlineQueries.photosByAge().executeAsList().map { it.media_id })

        // Restarted offline: the profile photo shows, the scan can't be opened.
        server.reachable = false
        val restarted = setup.controller(server, transfer = transfer)
        restarted.start()
        restarted.loadPhoto("t1", "profile", keepOffline = true)
        restarted.loadPhoto("t1", "scan", keepOffline = false)
        val photos = restarted.state.value.photos
        assertContentEquals(byteArrayOf(4, 2), photos[PhotoKey("t1", "profile")]?.valueOrNull)
        assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), photos[PhotoKey("t1", "scan")])
    }

    @Test
    fun citationsShownFromTheSavedCopyKeepTheBannerWhileTheRestIsFresh() = runTest {
        val server = Server()
        val controller = setup().controller(server)
        controller.start()
        controller.navigate(Route.Person(TREE_ID, "p1"))
        val online = controller.state.value.personScreen!!
        assertEquals(true, online.citations.isNotEmpty() && online.citations.values.all { it is Loadable.Ready })
        assertNull(controller.state.value.offlineSince)

        // Only the citations can't be fetched: they come from the saved copy, the rest is fresh.
        server.citationsReachable = false
        controller.refresh()
        val page = controller.state.value.personScreen!!
        assertEquals(true, page.citations.isNotEmpty() && page.citations.values.all { it is Loadable.Ready })
        assertNull((page.person as Loadable.Ready).savedAt)
        assertEquals(42_000L, controller.state.value.offlineSince)

        // Fetched again online: the banner goes.
        server.citationsReachable = true
        controller.refresh()
        assertNull(controller.state.value.offlineSince)
    }
}
