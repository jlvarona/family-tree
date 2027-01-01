package com.moxietech.family_tree.state

import com.moxietech.family_tree.EVERY_PARENT
import com.moxietech.family_tree.everyParent
import com.moxietech.family_tree.childOf
import com.moxietech.family_tree.childWith
import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.FakeBridge
import com.moxietech.family_tree.FakeTransfer
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.ActivityEntryDto
import com.moxietech.family_tree.api.ActivityPageDto
import com.moxietech.family_tree.api.AddUnionChildRequest
import com.moxietech.family_tree.api.ParentRelationDto
import com.moxietech.family_tree.api.ChangeProposalDto
import com.moxietech.family_tree.api.ApproveProposalRequest
import com.moxietech.family_tree.api.ProposalFieldDto
import com.moxietech.family_tree.api.TreeCapabilitiesDto
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import com.moxietech.family_tree.api.CitationDto
import com.moxietech.family_tree.api.SourceDto
import com.moxietech.family_tree.client.apiType
import com.moxietech.family_tree.client.targetId
import com.moxietech.family_tree.domain.CitationTarget
import com.moxietech.family_tree.domain.EventId
import com.moxietech.family_tree.domain.PersonId
import com.moxietech.family_tree.domain.UnionId
import kotlinx.coroutines.CancellationException
import com.moxietech.family_tree.api.CreateMediaUploadRequest
import com.moxietech.family_tree.api.MediaDownloadDto
import com.moxietech.family_tree.api.MediaDto
import com.moxietech.family_tree.api.MediaUploadDto
import com.moxietech.family_tree.api.PresignedUploadDto
import com.moxietech.family_tree.auth.PickedFile
import com.moxietech.family_tree.media.MediaRules
import com.moxietech.family_tree.api.CreatePersonRequest
import com.moxietech.family_tree.api.SavePersonRequest
import com.moxietech.family_tree.api.SavePersonResponse
import com.moxietech.family_tree.api.CreatePersonResponse
import com.moxietech.family_tree.api.CreateUnionRequest
import com.moxietech.family_tree.api.CreateUnionWithChildRequest
import com.moxietech.family_tree.api.UpdateUnionChildRequest
import com.moxietech.family_tree.api.UpdateUnionRequest
import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.api.UnionChildDto
import com.moxietech.family_tree.api.DuplicateCandidateDto
import com.moxietech.family_tree.api.EventDto
import com.moxietech.family_tree.api.MergePeopleRequest
import com.moxietech.family_tree.api.MergePeopleResponse
import com.moxietech.family_tree.api.MemberDto
import com.moxietech.family_tree.api.RedeemInvitationResponse
import com.moxietech.family_tree.navigation.InvitationLink
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.auth.AuthSession
import com.moxietech.family_tree.auth.AuthState
import com.moxietech.family_tree.auth.AccountAction
import com.moxietech.family_tree.auth.AccountActionOutcome
import com.moxietech.family_tree.auth.AccountActionResult
import com.moxietech.family_tree.auth.SignedOutReason
import com.moxietech.family_tree.client.ApiException
import com.moxietech.family_tree.client.WriteResult
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.client.FamilyTreeApi
import com.moxietech.family_tree.domain.ChildRelation
import com.moxietech.family_tree.domain.Sex
import com.moxietech.family_tree.domain.UnionType
import com.moxietech.family_tree.merge.MergeField
import com.moxietech.family_tree.navigation.Route
import com.moxietech.family_tree.navigation.TreeViewKind
import com.moxietech.family_tree.tree.CanvasTarget
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
// Aliased so FakeApi's own graph()/person() members can't capture these calls.
import com.moxietech.family_tree.event as eventOf
import com.moxietech.family_tree.graph as graphOf
import com.moxietech.family_tree.person as personOf
import com.moxietech.family_tree.placeholder
import com.moxietech.family_tree.union as unionOf

class FamilyTreeControllerTest {

    private class FakeSession : AuthSession {
        override val state = MutableStateFlow<AuthState>(AuthState.Starting)
        val signInRoutes = mutableListOf<String>()
        var signedOut = false

        override suspend fun start() = Unit

        override suspend fun signIn(returnRoute: String) {
            signInRoutes += returnRoute
        }

        override val accountAction = MutableStateFlow<AccountActionResult?>(null)
        val passwordRoutes = mutableListOf<String>()
        var passwordStarts = true
        var passwordGate: CompletableDeferred<Unit>? = null

        override fun accountActionShown() {
            accountAction.value = null
        }

        /** FT-161: new access tokens asked for, and whether Keycloak answers. */
        var renewals = 0
        var renews = true

        var onRenew: () -> Unit = {}

        override suspend fun renew(): Boolean = renews.also {
            renewals++
            onRenew()
        }

        fun ended(action: AccountAction, outcome: AccountActionOutcome) {
            accountAction.value = AccountActionResult(action, outcome)
        }

        override suspend fun openAccountAction(action: AccountAction, returnRoute: String, wanted: () -> Boolean): Boolean {
            passwordGate?.await()
            if (passwordStarts && wanted()) passwordRoutes += returnRoute
            return passwordStarts
        }

        /** FT-148: runs as the session leaves for Keycloak's end-session page. */
        var onSignOut: () -> Unit = {}

        override fun signOut() {
            signedOut = true
            onSignOut()
            state.value = AuthState.SignedOut()
        }
    }

    private class FakeApi : FamilyTreeApi {
        var account = AccountDto("owner", "owner@example.com", "Owner", "en", matchesSignIn = true)

        /** FT-141: each date-format change fails with the next queued failure, if any. */
        val dateFormatFailures = ArrayDeque<ApiFailure>()
        var dateFormatGate: CompletableDeferred<Unit>? = null
        var tree = TreeDto(TREE_ID, "Romero", "owner", 0)
        var graph: TreeGraphDto = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad"))

        /** Each graph call takes the next gate, if any, and waits for it. */
        val graphGates = ArrayDeque<CompletableDeferred<Unit>>()

        /** Each graph call fails with the next queued failure, if any. */
        val graphFailures = ArrayDeque<ApiFailure>()
        var ancestorIds = listOf<String>()
        val calls = mutableListOf<String>()

        /** Each addChild fails with the next queued failure, if any. */
        val addChildFailures = ArrayDeque<ApiFailure>()
        var personCreationGate: CompletableDeferred<Unit>? = null
        private var unionCount = 0

        /** When set, `me` waits for it: the account arrives after the rest of the page. */
        var meGate: CompletableDeferred<Unit>? = null
        var meFailure: ApiFailure? = null

        override suspend fun me(): AccountDto {
            calls += "me"
            // The answer is what the server held when the request arrived, as a slow response would carry.
            val stored = account
            val failure = meFailure
            meGate?.await()
            failure?.let { throw ApiException(it) }
            return stored
        }

        override suspend fun updateDateFormat(dateFormat: String): AccountDto {
            calls += "dateFormat:$dateFormat"
            val stored = account
            dateFormatGate?.await()
            dateFormatFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            account = account.copy(dateFormat = dateFormat)
            return stored.copy(dateFormat = dateFormat)
        }

        /** FT-149: each list and capabilities call takes the next gate, if any, then answers with what was stored when it was asked. */
        val treesGates = ArrayDeque<CompletableDeferred<Unit>>()
        val capabilityGates = ArrayDeque<CompletableDeferred<Unit>>()
        var listed = true

        override suspend fun trees(): List<TreeDto> {
            calls += "trees"
            val answer = if (listed) listOf(tree) else emptyList()
            treesGates.removeFirstOrNull()?.await()
            return answer
        }

        override suspend fun createTree(name: String) = tree.also { calls += "createTree:$name" }

        /** FT-149: each tree read fails with the next queued failure, if any. */
        val treeFailures = ArrayDeque<ApiFailure>()
        val treeGates = ArrayDeque<CompletableDeferred<Unit>>()

        override suspend fun tree(treeId: String): TreeDto {
            calls += "tree:$treeId"
            treeGates.removeFirstOrNull()?.await()
            treeFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            // Like the server: any accepted spelling of the ID, answered with the canonical one.
            if (!Route.sameId(treeId, tree.id)) throw ApiException(ApiFailure.NOT_FOUND)
            return tree
        }

        override suspend fun graph(treeId: String): TreeGraphDto {
            calls += "graph:$treeId"
            graphGates.removeFirstOrNull()?.await()
            graphFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            return graph
        }

        /** Replaces the person record returned, e.g. one from another tree. */
        var personOverride: PersonDto? = null
        val personReadGates = mutableMapOf<String, CompletableDeferred<Unit>>()
        var events: List<EventDto> = listOf(birthOf("kid"))

        /** Each events call takes the next gate / failure, if any. */
        val eventGates = ArrayDeque<CompletableDeferred<Unit>>()
        val eventFailures = ArrayDeque<ApiFailure>()
        val eventErrors = ArrayDeque<Throwable>()

        override suspend fun person(treeId: String, personId: String): PersonDto {
            calls += "person:$personId"
            personOverride?.let { return it }
            val person = graph.people.firstOrNull { it.id == personId } ?: throw ApiException(ApiFailure.NOT_FOUND)
            personReadGates.remove(personId)?.await()
            return person
        }

        override suspend fun events(treeId: String, personId: String): List<EventDto> {
            calls += "events:$personId"
            eventGates.removeFirstOrNull()?.await()
            eventFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            eventErrors.removeFirstOrNull()?.let { throw it }
            return events.filter { it.personId == personId }
        }

        override suspend fun ancestors(treeId: String, personId: String) =
            ancestorIds.map { personOf(it) }.also { calls += "ancestors:$personId" }

        override suspend fun descendants(treeId: String, personId: String) =
            emptyList<PersonDto>().also { calls += "descendants:$personId" }

        /** FT-015: the side returned for each anchor; a gate per anchor holds its response. */
        val sideIds = mutableMapOf<String, List<String>>()
        val sideGates = mutableMapOf<String, CompletableDeferred<Unit>>()
        val sideFailures = ArrayDeque<ApiFailure>()

        override suspend fun side(treeId: String, personId: String, depth: Int?, includePartners: Boolean): List<PersonDto> {
            calls += "side:$personId:depth=$depth:partners=$includePartners"
            sideGates[personId]?.await()
            sideFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            return sideIds[personId].orEmpty().map { personOf(it) }
        }

        override suspend fun createPerson(treeId: String, request: CreatePersonRequest): CreatePersonResponse {
            calls += "createPerson:${request.givenNames}"
            createRequests += request
            personCreationGate?.let {
                it.await()
                throw ApiException(ApiFailure.UNAVAILABLE)
            }
            return CreatePersonResponse(personOf("new", request.givenNames), duplicates)
        }

        /** Returned with every created person. */
        var duplicates: List<DuplicateCandidateDto> = emptyList()

        /** FT-132: every person create and save as sent; each save fails with the next queued exception, or is queued. */
        val createRequests = mutableListOf<CreatePersonRequest>()
        val saveRequests = mutableListOf<SavePersonRequest>()
        val saveErrors = ArrayDeque<Throwable>()
        var queueSaves = 0

        override suspend fun savePerson(treeId: String, personId: String, request: SavePersonRequest): SavePersonResponse {
            calls += "savePerson:$personId"
            saveRequests += request
            saveErrors.removeFirstOrNull()?.let { throw it }
            val stored = graph.people.single { it.id == personId }
            if (queueSaves > 0) {
                val proposal = (queued("UPDATE_PERSON") as WriteResult.Queued).proposal
                return SavePersonResponse(stored, List(queueSaves) { proposal.copy(id = "p-$it") })
            }
            val saved = stored.copy(givenNames = request.person.givenNames, fullName = request.person.givenNames, isLiving = request.person.isLiving, version = stored.version + 1)
            graph = graph.copy(people = graph.people.map { if (it.id == personId) saved else it })
            return SavePersonResponse(saved)
        }

        val mergeRequests = mutableListOf<MergePeopleRequest>()

        /** Each merge fails with the next queued failure, if any. */
        val mergeFailures = ArrayDeque<ApiFailure>()
        var mergeGate: CompletableDeferred<Unit>? = null

        /** Applies the merge to the graph as the server would, so a reload shows it. */
        override suspend fun mergePeople(treeId: String, request: MergePeopleRequest): MergePeopleResponse {
            calls += "merge:${request.survivorId}<-${request.retiredId}"
            mergeRequests += request
            mergeGate?.await()
            mergeFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            val survivor = graph.people.single { it.id == request.survivorId }.let { it.copy(version = it.version + 1) }
            graph = graph.copy(
                people = graph.people.filter { it.id != request.retiredId }.map { if (it.id == survivor.id) survivor else it },
                unions = graph.unions.map { union ->
                    union.copy(children = union.children.filter { it.childId != request.retiredId })
                },
            )
            return MergePeopleResponse(survivor, request.retiredId)
        }

        /** Saves the union into the graph, as the server would, so a reload shows it. */
        /** FT-014: when set, the next union or child-link write is queued for review (202) instead. */
        var queueUnion = false
        var queueChild = false

        private fun queued(operation: String) = WriteResult.Queued(
            ChangeProposalDto(
                id = "p-1", treeId = TREE_ID, operation = operation, status = "PENDING", reason = "OUTSIDE_BRANCH",
                proposerAccountId = "me", createdAt = "2026-11-18T00:00:00Z", fields = emptyList(), canWithdraw = true, version = 1,
            ),
        )

        /** Saves the union into the graph, as the server would, so a reload shows it. */
        override suspend fun createUnion(treeId: String, request: CreateUnionRequest): WriteResult<UnionDto> {
            calls += "createUnion:${request.partner1Id}+${request.partner2Id}:${request.type}"
            unionRequests += request
            unionErrors.removeFirstOrNull()?.let { throw it }
            if (queueUnion) return queued("CREATE_UNION")
            val created = unionOf("u-new-${++unionCount}", request.partner1Id, request.partner2Id, type = request.type)
            graph = graph.copy(unions = graph.unions + created)
            return WriteResult.Applied(created)
        }

        /** FT-114: partnership creates and the update routes, as sent; each fails with the next queued exception. */
        val unionRequests = mutableListOf<CreateUnionRequest>()
        val unionErrors = ArrayDeque<ApiException>()
        val updateUnionRequests = mutableListOf<UpdateUnionRequest>()
        val updateChildRequests = mutableListOf<UpdateUnionChildRequest>()
        val updateErrors = ArrayDeque<ApiException>()

        /** When set, a one-step save waits for it (a save still outstanding). */
        var withChildGate: CompletableDeferred<Unit>? = null

        override suspend fun updateUnion(treeId: String, unionId: String, request: UpdateUnionRequest): WriteResult<UnionDto> {
            calls += "updateUnion:$unionId:${request.version}"
            updateUnionRequests += request
            updateErrors.removeFirstOrNull()?.let { throw it }
            return WriteResult.Applied(graph.unions.single { it.id == unionId })
        }

        override suspend fun updateChild(treeId: String, unionId: String, childId: String, request: UpdateUnionChildRequest): WriteResult<UnionDto> {
            calls += "updateChild:$unionId:$childId:${relationText(request.parents)}"
            updateChildRequests += request
            updateErrors.removeFirstOrNull()?.let { throw it }
            return WriteResult.Applied(graph.unions.single { it.id == unionId })
        }

        // --- FT-120 ------------------------------------------------------------------------
        /** Each removal fails with the next queued exception (with its code), if any; [queueRemoval] answers `202`. */
        /** FT-134: any Throwable, so a failure outside the API's contract can be sent too. */
        val removalErrors = ArrayDeque<Throwable>()
        var queueRemoval = false

        /** When set, a removal waits for it before answering (a removal still being sent). */
        var removalGate: CompletableDeferred<Unit>? = null

        /** Removes the union from the graph, as the server would, so a reload shows it. */
        override suspend fun deleteUnion(treeId: String, unionId: String, version: Long): WriteResult<Unit> {
            calls += "deleteUnion:$unionId:v$version"
            removalGate?.await()
            removalErrors.removeFirstOrNull()?.let { throw it }
            if (queueRemoval) return queued("DELETE_UNION")
            graph = graph.copy(unions = graph.unions.filter { it.id != unionId })
            return WriteResult.Applied(Unit)
        }

        /** Removes only the child's link; every person stays. */
        override suspend fun deleteChild(treeId: String, unionId: String, childId: String, version: Long): WriteResult<Unit> {
            calls += "deleteChild:$unionId:$childId:v$version"
            removalGate?.await()
            removalErrors.removeFirstOrNull()?.let { throw it }
            if (queueRemoval) return queued("DELETE_CHILD")
            graph = graph.copy(
                unions = graph.unions.map { u -> if (u.id == unionId) u.copy(children = u.children.filter { it.childId != childId }) else u },
            )
            return WriteResult.Applied(Unit)
        }

        /** FT-113: every child-link and one-step request as sent (request IDs, confirmations). */
        val addChildRequests = mutableListOf<AddUnionChildRequest>()
        val withChildRequests = mutableListOf<CreateUnionWithChildRequest>()

        /** Each addChild / one-step save fails with the next queued exception (with its code), if any. */
        val addChildErrors = ArrayDeque<ApiException>()
        val withChildErrors = ArrayDeque<Throwable>()

        /** FT-122: the one-step save is queued as one proposal. */
        var queueWithChild = false

        override suspend fun createUnionWithChild(treeId: String, request: CreateUnionWithChildRequest): WriteResult<UnionDto> {
            calls += "withChild:${request.partner1Id}+${request.partner2Id}:${request.type}:${request.childId}:${relationText(request.parents)}"
            withChildRequests += request
            withChildGate?.await()
            withChildErrors.removeFirstOrNull()?.let { throw it }
            if (queueWithChild) return queued("CREATE_UNION_WITH_CHILD")
            val created = unionOf("u-new-${++unionCount}", request.partner1Id, request.partner2Id, type = request.type)
                .copy(children = listOf(UnionChildDto(request.childId, request.parents)))
            graph = graph.copy(unions = graph.unions + created)
            return WriteResult.Applied(created)
        }

        override suspend fun addChild(treeId: String, unionId: String, request: AddUnionChildRequest): WriteResult<UnionDto> {
            calls += "addChild:$unionId:${request.childId}:${relationText(request.parents)}"
            addChildRequests += request
            addChildFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            addChildErrors.removeFirstOrNull()?.let { throw it }
            if (queueChild) return queued("ADD_CHILD")
            return WriteResult.Applied(graph.unions.single { it.id == unionId })
        }

        // --- FT-008 -----------------------------------------------------------------------
        private var mediaCount = 0
        val finalizeFailures = ArrayDeque<ApiFailure>()

        /** Each assignment fails with the next queued failure; a CONFLICT also bumps the person's version, as a concurrent edit would. */
        val photoFailures = ArrayDeque<ApiFailure>()
        val downloadFailures = ArrayDeque<ApiFailure>()

        override suspend fun createMediaUpload(treeId: String, request: CreateMediaUploadRequest): MediaUploadDto {
            val id = "m${++mediaCount}"
            calls += "presign:$id:${request.purpose}:${request.contentType}:${request.byteSize}"
            return MediaUploadDto(
                MediaDto(id, treeId, request.purpose, "PENDING", request.contentType, null, null, null, 1),
                PresignedUploadDto("https://store.test/uploads/$id?X-Amz-Signature=x", "PUT", mapOf("content-type" to request.contentType), "2026-11-16T10:10:00Z"),
            )
        }

        override suspend fun finalizeMedia(treeId: String, mediaId: String): MediaDto {
            calls += "finalize:$mediaId"
            finalizeFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            return MediaDto(mediaId, treeId, "PROFILE_PHOTO", "READY", "image/jpeg", 3, 1, 1, 2)
        }

        override suspend fun mediaDownload(treeId: String, mediaId: String): MediaDownloadDto {
            calls += "download:$mediaId"
            downloadFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            return MediaDownloadDto(mediaId, "https://store.test/media/$mediaId?X-Amz-Signature=y", "image/jpeg", "2026-11-16T10:05:00Z")
        }

        override suspend fun setProfilePhoto(treeId: String, personId: String, mediaId: String?, version: Long): PersonDto {
            calls += "photo:$personId:$mediaId:$version"
            val stored = graph.people.single { it.id == personId }
            photoFailures.removeFirstOrNull()?.let { failure ->
                if (failure == ApiFailure.CONFLICT) replacePerson(stored.copy(version = stored.version + 1))
                throw ApiException(failure)
            }
            if (stored.version != version) throw ApiException(ApiFailure.CONFLICT)
            return stored.copy(profileMediaId = mediaId, version = version + 1).also(::replacePerson)
        }

        fun replacePerson(person: PersonDto) {
            graph = graph.copy(people = graph.people.map { if (it.id == person.id) person else it })
        }

        // --- FT-006 follow-up: sources and citations ---------------------------------------
        var sourceList = listOf(SourceDto("s1", TREE_ID, "Birth certificate", "VITAL_RECORD", null, null, null, null, null, 1))
        val sourceFailures = ArrayDeque<ApiFailure>()
        val citationsByTarget = mutableMapOf<CitationTarget, List<CitationDto>>()

        /** Per target: the next call fails with the queued failure, or waits for the gate. */
        val citationFailures = mutableMapOf<CitationTarget, ArrayDeque<ApiFailure>>()
        val citationGates = mutableMapOf<CitationTarget, CompletableDeferred<Unit>>()

        /** When set, every citation call started meanwhile waits for it (a stalled server). */
        var citationStall: CompletableDeferred<Unit>? = null

        /** Citation calls running now, the most at once, and those cancelled while running. */
        var activeCitations = 0
        var maxActiveCitations = 0
        var cancelledCitations = 0

        override suspend fun sources(treeId: String): List<SourceDto> {
            calls += "sources"
            sourceFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            return sourceList
        }

        override suspend fun citations(treeId: String, target: CitationTarget): List<CitationDto> {
            calls += "citations:${target.apiType}:${target.targetId}"
            activeCitations++
            maxActiveCitations = maxOf(maxActiveCitations, activeCitations)
            try {
                citationStall?.await()
                citationGates.remove(target)?.await()
                citationFailures[target]?.removeFirstOrNull()?.let { throw ApiException(it) }
                return citationsByTarget[target].orEmpty()
            } catch (e: CancellationException) {
                cancelledCitations++
                throw e
            } finally {
                activeCitations--
            }
        }

        // --- FT-011 -----------------------------------------------------------------------
        /** Every redemption as (tree, token); [calls] records only the tree. */
        val redemptions = mutableListOf<Pair<String, String>>()
        val redeemFailures = ArrayDeque<ApiFailure>()
        var redeemGate: CompletableDeferred<Unit>? = null

        override suspend fun redeemInvitation(treeId: String, token: String): RedeemInvitationResponse {
            calls += "redeem:$treeId"
            redemptions += treeId to token
            redeemGate?.await()
            redeemFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            return RedeemInvitationResponse(MemberDto(treeId, "owner", "Owner", null, "ACTIVE", 1), emptyList())
        }

        // --- FT-014 -----------------------------------------------------------------------
        /** The capability snapshot; the default is the owner with sharing off. */
        var capabilities = TreeCapabilitiesDto(TREE_ID, isOwner = true, canEdit = true, canWriteTreeWide = true, canReview = false, proposals = false)
        var proposalList = listOf<ChangeProposalDto>()
        val decisionFailures = ArrayDeque<ApiFailure>()

        override suspend fun capabilities(treeId: String): TreeCapabilitiesDto {
            calls += "capabilities:$treeId"
            val answer = capabilities
            capabilityGates.removeFirstOrNull()?.await()
            return answer
        }

        override suspend fun proposals(treeId: String): List<ChangeProposalDto> {
            calls += "proposals:$treeId"
            return proposalList
        }

        private fun decided(id: String, status: String, fields: List<String>? = null): ChangeProposalDto {
            decisionFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            val decided = proposalList.single { it.id == id }.let {
                it.copy(status = status, approvedFields = fields, canReview = false, canWithdraw = false, version = it.version + 1)
            }
            proposalList = proposalList.map { if (it.id == id) decided else it }
            return decided
        }

        override suspend fun approveProposal(treeId: String, proposalId: String, request: ApproveProposalRequest): ChangeProposalDto {
            calls += "approve:$proposalId:v${request.version}:${request.fields}"
            return decided(proposalId, "APPLIED", request.fields ?: listOf("RECORD"))
        }

        override suspend fun rejectProposal(treeId: String, proposalId: String, version: Long): ChangeProposalDto {
            calls += "reject:$proposalId:v$version"
            return decided(proposalId, "REJECTED")
        }

        override suspend fun withdrawProposal(treeId: String, proposalId: String, version: Long): ChangeProposalDto {
            calls += "withdraw:$proposalId:v$version"
            return decided(proposalId, "WITHDRAWN")
        }

        // --- FT-016 -----------------------------------------------------------------------
        /** Activity pages by cursor (null = the first page). */
        var activityPages = mapOf<String?, ActivityPageDto>()
        val revertFailures = ArrayDeque<ApiFailure>()
        var activityGate: CompletableDeferred<Unit>? = null

        /** Gates by cursor (null = the first page), each used once. */
        val activityGates = mutableMapOf<String?, CompletableDeferred<Unit>>()

        override suspend fun activity(treeId: String, before: String?, limit: Int?): ActivityPageDto {
            calls += "activity:$treeId:$before"
            activityGate?.await()
            activityGates.remove(before)?.await()
            return activityPages[before] ?: ActivityPageDto(emptyList())
        }

        override suspend fun revertActivity(treeId: String, entryId: String): ActivityEntryDto {
            calls += "revert:$entryId"
            revertFailures.removeFirstOrNull()?.let { throw ApiException(it) }
            return activityEntry("r-$entryId").copy(revertsEntryId = entryId)
        }
    }

    private val bridge = FakeBridge()
    private val session = FakeSession()
    private val api = FakeApi()
    private val transfer = FakeTransfer()

    private fun TestScope.controller(
        photoCacheBytes: Long = FamilyTreeController.DEFAULT_PHOTO_CACHE_BYTES,
    ): FamilyTreeController =
        FamilyTreeController(session, api, bridge, backgroundScope, transfer, photoCacheBytes).also {
            it.start()
            runCurrent()
        }

    private fun TestScope.signIn(subject: String = "owner") {
        session.state.value = AuthState.SignedIn(subject)
        runCurrent()
    }

    private fun TestScope.openTree(): FamilyTreeController {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID"
        return controller().also { signIn() }
    }

    @Test
    fun signedInReloadOpensTheRouteFromTheUrl() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=ancestors&root=kid"
        api.ancestorIds = listOf("mum", "dad")
        val controller = controller()
        signIn()

        val state = controller.state.value
        assertEquals(Route.Tree(TREE_ID, TreeViewKind.ANCESTORS, "kid"), state.route)
        val screen = state.treeScreen!!
        assertEquals(api.tree, screen.tree.valueOrNull)
        assertEquals(listOf("dad", "kid", "mum"), screen.graph.valueOrNull?.people?.map { it.id })
        assertEquals(setOf("mum", "dad"), screen.branch?.valueOrNull)
        assertTrue("ancestors:kid" in api.calls)
    }

    @Test
    fun expiredSessionDropsEveryPieceOfUserData() = runTest {
        val controller = openTree()
        controller.selectPerson("kid")
        assertIs<Loadable.Ready<*>>(controller.state.value.treeScreen?.graph)

        session.state.value = AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED)
        runCurrent()

        val state = controller.state.value
        assertEquals(AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED), state.auth)
        assertEquals(Loadable.Loading, state.account)
        assertEquals(Loadable.Loading, state.trees)
        assertNull(state.treeScreen)
        assertNull(state.personScreen)
        // The route survives so signing in again returns to the same page.
        controller.signIn()
        runCurrent()
        assertEquals(listOf("/trees/$TREE_ID"), session.signInRoutes)
    }

    @Test
    fun responseArrivingAfterTheSessionEndedIsDiscarded() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.graphGates += gate
        val controller = openTree()
        assertEquals(Loadable.Loading, controller.state.value.treeScreen?.graph)

        session.state.value = AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED)
        runCurrent()
        gate.complete(Unit)
        runCurrent()

        assertNull(controller.state.value.treeScreen)
    }

    @Test
    fun responseForAnEarlierVisitToTheSameTreeIsDiscarded() = runTest {
        val first = CompletableDeferred<Unit>()
        val second = CompletableDeferred<Unit>()
        api.graphGates += first
        api.graphGates += second
        val controller = openTree()

        controller.navigate(Route.Trees)
        controller.navigate(Route.Tree(TREE_ID))
        runCurrent()
        val current = graphOf(listOf("mum", "dad", "kid", "new"))
        api.graph = current
        second.complete(Unit)
        runCurrent()
        api.graph = graphOf(listOf("stale"))
        first.complete(Unit)
        runCurrent()

        assertEquals(listOf("dad", "kid", "mum", "new"), controller.state.value.treeScreen?.graph?.valueOrNull?.people?.map { it.id })
    }

    @Test
    fun anotherAccountSigningInStartsFromEmptyState() = runTest {
        val controller = openTree()
        controller.selectPerson("kid")

        signIn("someone-else")

        val screen = controller.state.value.treeScreen!!
        assertNull(screen.selectedPersonId)
        assertEquals(2, api.calls.count { it == "me" })
    }

    @Test
    fun signOutClearsStateBeforeLeavingForKeycloak() = runTest {
        val controller = openTree()

        controller.signOut()

        assertTrue(session.signedOut)
        assertNull(controller.state.value.treeScreen)
        assertIs<AuthState.SignedOut>(controller.state.value.auth)
    }

    // --- FT-114: the relationship editor ----------------------------------------------------------

    private fun FamilyTreeController.edit(vararg actions: EditorAction) = actions.forEach { action ->
        if (action is EditorAction.SetRelation && action.parent == EVERY_PARENT) {
            val draft = state.value.editor ?: return@forEach
            val graph = (state.value.treeScreen?.graph ?: state.value.personScreen?.graph)?.valueOrNull ?: return@forEach
            RelationshipEditor.check(draft, graph).askedParents.forEach { editRelationship(EditorAction.SetRelation(it, action.relation)) }
        } else {
            editRelationship(action)
        }
    }

    /** Opens *Add child* for mum with kid as the child, an unspecified other parent and [relation]. */
    private fun TestScope.childOfMum(controller: FamilyTreeController, relation: ChildRelation = ChildRelation.BIRTH) {
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.CHILD))
        controller.edit(
            EditorAction.ChoosePerson(PersonSlot.SECOND, "kid"),
            EditorAction.SetOtherParent(OtherParent.Unspecified),
            everyParent(relation),
        )
        runCurrent()
    }

    @Test
    fun theEditorLinksAChildToTheParentsFamilyAndClosesWithSaved() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.CHILD))
        controller.edit(
            EditorAction.ChoosePerson(PersonSlot.SECOND, "kid"),
            EditorAction.SetOtherParent(OtherParent.Person("dad")),
            everyParent(ChildRelation.ADOPTED),
        )
        controller.saveRelationship()
        runCurrent()

        assertTrue("addChild:u1:kid:ADOPTED" in api.calls)
        assertNotNull(api.addChildRequests.single().requestId)
        assertNull(controller.state.value.editor)
        assertEquals(Notice.RelationshipSaved, controller.state.value.treeScreen?.notice)
        assertEquals(2, api.calls.count { it == "graph:$TREE_ID" }, "the tree is reloaded after the save")
    }

    @Test
    fun aNewFamilyAndTheChildAreSavedInOneStepAsUnknown() = runTest {
        val controller = openTree()
        childOfMum(controller)
        controller.saveRelationship()
        runCurrent()

        assertTrue("withChild:mum+null:UNKNOWN:kid:BIRTH" in api.calls)
        assertTrue(api.calls.none { it.startsWith("createUnion") || it.startsWith("addChild") })
        assertNull(controller.state.value.editor)
    }

    @Test
    fun missingChoicesAreMarkedAndNothingIsSent() = runTest {
        val controller = openTree()
        val before = api.calls.size
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.CHILD))
        controller.saveRelationship()
        runCurrent()

        val draft = controller.state.value.editor!!
        assertEquals(EditorError.MISSING, draft.error)
        assertTrue(draft.showMissing)
        assertEquals(before, api.calls.size)
    }

    @Test
    fun aPartnershipQueuedForReviewClosesWithTheQueuedNotice() = runTest {
        api.queueUnion = true
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Connect("kid", "dad"))
        controller.edit(
            EditorAction.ChooseKind(RelationshipKind.PARTNERS),
            EditorAction.SetType(UnionType.PARTNERS),
            EditorAction.SetStartDate("2001"),
            EditorAction.SetEnded(false),
        )
        controller.saveRelationship()
        runCurrent()

        val sent = api.unionRequests.single()
        assertEquals(listOf("kid", "dad", "PARTNERS", "2001"), listOf(sent.partner1Id, sent.partner2Id, sent.type, sent.startDate))
        assertNull(sent.endDate)
        assertNull(sent.endReason)
        assertNull(controller.state.value.editor)
        assertEquals(Notice.RelationshipQueued, controller.state.value.treeScreen?.notice)
    }

    @Test
    fun aRetryAfterALostResponseReusesTheRequestIdAndTheNextSaveGetsANewOne() = runTest {
        api.withChildErrors += ApiException(ApiFailure.UNAVAILABLE)
        val controller = openTree()
        childOfMum(controller)
        controller.saveRelationship()
        runCurrent()
        assertEquals(EditorError.OFFLINE, controller.state.value.editor?.error, "the draft stays, nothing is queued")

        controller.saveRelationship()
        runCurrent()
        val (first, retry) = api.withChildRequests
        assertEquals(first.requestId, retry.requestId)
        assertNull(controller.state.value.editor)

        // The next save is a new one, with a new ID (mum's family now has kid: link kid to dad alone).
        controller.openRelationshipEditor(EditorStart.Shortcut("dad", RelationshipKind.CHILD))
        controller.edit(
            EditorAction.ChoosePerson(PersonSlot.SECOND, "kid"),
            EditorAction.SetOtherParent(OtherParent.Unspecified),
            everyParent(ChildRelation.STEP),
        )
        controller.saveRelationship()
        runCurrent()
        assertEquals(3, api.withChildRequests.size)
        assertNotEquals(first.requestId, api.withChildRequests.last().requestId)
    }

    @Test
    fun aThirdBiologicalParentIsSavedOnlyOnceConfirmedAndAPlainSaveRetriesTheConfirmedOne() = runTest {
        api.withChildErrors += ApiException(ApiFailure.CONFLICT, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS)
        api.withChildErrors += ApiException(ApiFailure.UNAVAILABLE)
        val controller = openTree()
        childOfMum(controller)
        controller.saveRelationship()
        runCurrent()
        assertTrue(controller.state.value.editor!!.serverWarnsBiologicalParents)

        // Save without confirming sends nothing more.
        controller.saveRelationship()
        runCurrent()
        assertEquals(1, api.withChildRequests.size)

        controller.saveRelationship(confirm = true)
        runCurrent()
        assertEquals(EditorError.OFFLINE, controller.state.value.editor?.error)
        // The confirmed save's response was lost: a plain Save resends it, confirmed, with its ID.
        controller.saveRelationship()
        runCurrent()
        val (warned, confirmed, retry) = api.withChildRequests
        assertEquals(false, warned.confirmBiologicalParents)
        assertEquals(true, confirmed.confirmBiologicalParents)
        assertNotEquals(warned.requestId, confirmed.requestId)
        assertEquals(true, retry.confirmBiologicalParents)
        assertEquals(confirmed.requestId, retry.requestId)
        assertNull(controller.state.value.editor)
    }

    @Test
    fun aDraftAndItsConfirmationNeverOutliveTheSession() = runTest {
        api.withChildErrors += ApiException(ApiFailure.CONFLICT, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS)
        api.withChildErrors += ApiException(ApiFailure.UNAVAILABLE)
        val controller = openTree()
        childOfMum(controller)
        controller.saveRelationship()
        runCurrent()
        controller.saveRelationship(confirm = true)
        runCurrent()

        controller.signOut()
        runCurrent()
        assertNull(controller.state.value.editor)
        signIn()
        assertNull(controller.state.value.editor, "nothing is restored into the next session")

        api.withChildErrors += ApiException(ApiFailure.CONFLICT, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS)
        childOfMum(controller)
        controller.saveRelationship()
        runCurrent()
        val fresh = api.withChildRequests.last()
        assertEquals(false, fresh.confirmBiologicalParents)
        assertNotEquals(api.withChildRequests[1].requestId, fresh.requestId)
        assertTrue(controller.state.value.editor!!.serverWarnsBiologicalParents)
    }

    @Test
    fun aSaveStillOutstandingWhenTheTreeIsLeftChangesNothingAfterwards() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.withChildGate = gate
        val controller = openTree()
        childOfMum(controller)
        controller.saveRelationship()
        runCurrent()
        assertTrue(controller.state.value.editor!!.saving)

        controller.navigate(Route.Trees)
        assertNull(controller.state.value.editor, "leaving the tree drops the draft")
        gate.complete(Unit)
        runCurrent()
        assertNull(controller.state.value.editor)
        assertNull(controller.state.value.treeScreen)
    }

    @Test
    fun aNewFamilyWithAChildThatNeedsApprovalIsSubmittedAsOneChange() = runTest {
        api.queueWithChild = true
        val controller = openTree()
        childOfMum(controller, ChildRelation.ADOPTED)
        val before = api.graph
        controller.saveRelationship()
        runCurrent()
        assertNull(controller.state.value.editor, "the editor closes")
        assertEquals(Notice.RelationshipQueued, controller.state.value.treeScreen?.notice, "Submitted for approval")
        assertEquals(1, api.calls.count { it.startsWith("withChild:") }, "one request")
        assertTrue(api.calls.none { it.startsWith("createUnion") || it.startsWith("addChild") }, "never sent in two parts")
        assertEquals(before, api.graph)
        assertNull(controller.state.value.treeScreen?.selectedFamily, "nothing new is drawn or selected")
    }

    @Test
    fun theServersRefusalsAreExplainedAndKeepTheDraft() = runTest {
        api.withChildErrors += ApiException(ApiFailure.INVALID, ApiErrorCodes.RELATIONSHIP_CYCLE)
        api.withChildErrors += ApiException(ApiFailure.CONFLICT, ApiErrorCodes.DUPLICATE_CHILD_LINK)
        api.withChildErrors += ApiException(ApiFailure.CONFLICT, ApiErrorCodes.REQUEST_ALREADY_APPLIED)
        val controller = openTree()
        childOfMum(controller, ChildRelation.ADOPTED)
        listOf(EditorError.CYCLE, EditorError.DUPLICATE_LINK, EditorError.CHANGED).forEach { expected ->
            controller.saveRelationship()
            runCurrent()
            assertEquals(expected, controller.state.value.editor?.error)
        }
        assertTrue(api.calls.none { it.startsWith("createUnion") || it.startsWith("addChild") }, "nothing is queued in two parts")
    }

    @Test
    fun backUnwindsNestedViewsThenAsksBeforeDiscardingAChangedDraft() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        assertTrue(controller.closeTopPane())
        assertNull(controller.state.value.editor, "an unchanged editor just closes")

        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED), EditorAction.OpenSearch(PersonSlot.SECOND), EditorAction.SetQuery("ki"))
        assertTrue(controller.closeTopPane())
        assertEquals(EditorView.Form, controller.state.value.editor?.view, "search returns to the draft")
        assertEquals(UnionType.MARRIED, controller.state.value.editor?.partnership?.type)

        assertTrue(controller.closeTopPane())
        assertEquals(EditorView.ConfirmDiscard, controller.state.value.editor?.view)
        assertTrue(controller.closeTopPane())
        assertEquals(EditorView.Form, controller.state.value.editor?.view, "Back keeps editing")
        controller.cancelRelationshipEditor()
        controller.discardRelationshipDraft()
        assertNull(controller.state.value.editor)
        assertTrue(api.calls.none { it.startsWith("createUnion") }, "nothing is saved on Back or discard")
    }

    @Test
    fun pickingOnTheTreeFillsTheChoiceInsteadOfSelecting() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.CHILD))
        controller.edit(EditorAction.OpenPickOnTree(PersonSlot.SECOND))
        controller.selectPerson("mum")
        assertEquals(EditorError.PICKED_SAME_PERSON, controller.state.value.editor?.error, "the starting person can't be chosen")
        assertIs<EditorView.PickOnTree>(controller.state.value.editor?.view)

        controller.selectPerson("kid")
        val draft = controller.state.value.editor!!
        assertEquals("kid", draft.second)
        assertEquals(EditorView.Form, draft.view)
        assertNull(controller.state.value.treeScreen?.selectedPersonId)
    }

    @Test
    fun noOtherPaneOpensBehindADraftSoBackUnwindsWhatIsShown() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid", "other"), unionOf("u1", "mum", "dad"))
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.CHILD))
        controller.edit(everyParent(ChildRelation.BIRTH), EditorAction.OpenPickOnTree(PersonSlot.SECOND))

        // PR #41 review: Merge, the proposals and the activity can't open while picking on the tree.
        controller.startMerge("kid", "other")
        controller.openProposals()
        controller.openActivity()
        val screen = controller.state.value.treeScreen!!
        assertNull(screen.merge)
        assertNull(screen.proposals)
        assertNull(screen.activity)

        // Back unwinds the editor that is shown: picking, then the discard question (a changed draft).
        assertTrue(controller.closeTopPane())
        assertEquals(EditorView.Form, controller.state.value.editor?.view)
        assertTrue(controller.closeTopPane())
        assertEquals(EditorView.ConfirmDiscard, controller.state.value.editor?.view)
        controller.discardRelationshipDraft()

        // And the other way round: an open merge keeps the editor from opening behind it.
        controller.startMerge("kid", "other")
        runCurrent()
        assertNotNull(controller.state.value.treeScreen!!.merge)
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.CHILD))
        assertNull(controller.state.value.editor)
    }

    // --- FT-132: life dates and Edit person -------------------------------------------------

    @Test
    fun aNewPersonsLifeDatesAreSentWithARequestIdReusedOnlyForTheSameRetry() = runTest {
        val controller = openTree()
        val input = PersonInput("Rosa", "", "", Sex.FEMALE, isLiving = true, birthDate = DateFieldValue.written("1890"), deathDate = DateFieldValue.written("1960"))
        controller.createPerson(input.copy(birthDate = DateFieldValue.written("nope"))) {}
        assertEquals(FormError.DATE_INVALID, controller.state.value.form.error)
        assertTrue(api.createRequests.isEmpty())

        api.personCreationGate = CompletableDeferred<Unit>().also { it.complete(Unit) }
        controller.createPerson(input) {}
        runCurrent()
        val first = api.createRequests.single()
        assertEquals("1890", first.birthDate)
        // Living: the death date typed earlier is not sent.
        assertNull(first.deathDate)
        api.personCreationGate = null
        controller.createPerson(input) {}
        runCurrent()
        assertEquals(first.requestId, api.createRequests[1].requestId)
        controller.createPerson(input.copy(givenNames = "Ana")) {}
        runCurrent()
        assertNotEquals(first.requestId, api.createRequests[2].requestId)
    }

    private fun TestScope.openEditPerson(): FamilyTreeController {
        val controller = openTree()
        controller.navigate(Route.Person(TREE_ID, "kid"))
        runCurrent()
        controller.openPersonEditor()
        assertNotNull(controller.state.value.personEditor)
        return controller
    }

    @Test
    fun editPersonSavesTheRecordedBirthAsOneUnitAndRefreshesThePage() = runTest {
        val controller = openEditPerson()
        assertEquals("1990", controller.state.value.personEditor!!.birth.date.iso)
        controller.editPerson { it.copy(fields = it.fields.copy(givenNames = "Kiddo"), birth = it.birth.copy(date = DateFieldValue.written("1991"))) }
        controller.savePersonEditor()
        runCurrent()
        val request = api.saveRequests.single()
        assertEquals("Kiddo", request.person.givenNames)
        assertEquals("e-kid", request.birth?.eventId)
        assertEquals("1991", request.birth?.date)
        assertNotNull(request.requestId)
        assertNull(controller.state.value.personEditor)
        val page = controller.state.value.personScreen!!
        assertEquals(Notice.PersonSaved, page.notice)
        assertEquals("Kiddo", page.person.valueOrNull?.givenNames)
        assertTrue(api.calls.count { it == "events:kid" } >= 2)
    }

    @Test
    fun aQueuedSaveSaysSoAndChangesNothingOnThePage() = runTest {
        val controller = openEditPerson()
        api.queueSaves = 2
        controller.editPerson { it.copy(fields = it.fields.copy(givenNames = "Kiddo"), birth = it.birth.copy(date = DateFieldValue.written("1991"))) }
        controller.savePersonEditor()
        runCurrent()
        val page = controller.state.value.personScreen!!
        assertEquals(Notice.PersonQueued(2), page.notice)
        assertEquals("kid", page.person.valueOrNull?.givenNames)
    }

    @Test
    fun aFailedSaveKeepsWhatWasTypedAndARetryReusesTheRequestId() = runTest {
        val controller = openEditPerson()
        api.saveErrors += ApiException(ApiFailure.UNAVAILABLE)
        controller.editPerson { it.copy(fields = it.fields.copy(givenNames = "Kiddo")) }
        controller.savePersonEditor()
        runCurrent()
        val editor = controller.state.value.personEditor!!
        assertEquals(PersonEditError.OFFLINE, editor.error)
        assertEquals("Kiddo", editor.fields.givenNames)
        controller.savePersonEditor()
        runCurrent()
        assertEquals(api.saveRequests[0].requestId, api.saveRequests[1].requestId)
        assertNull(controller.state.value.personEditor)
    }

    @Test
    fun aConflictLoadsTheLatestKeepingWhatWasTyped() = runTest {
        val controller = openEditPerson()
        api.saveErrors += ApiException(ApiFailure.CONFLICT)
        controller.editPerson { it.copy(fields = it.fields.copy(givenNames = "Kiddo")) }
        controller.savePersonEditor()
        runCurrent()
        assertEquals(PersonEditError.CHANGED, controller.state.value.personEditor?.error)
        api.graph = api.graph.copy(people = api.graph.people.map { if (it.id == "kid") it.copy(version = 9) else it })
        controller.reloadPersonEditor()
        runCurrent()
        val editor = controller.state.value.personEditor!!
        assertNull(editor.error)
        assertEquals("Kiddo", editor.fields.givenNames)
        assertEquals(9, editor.original.version)
        api.saveErrors += ApiException(ApiFailure.CONFLICT, ApiErrorCodes.LIFE_DATES_OUT_OF_ORDER)
        controller.savePersonEditor()
        runCurrent()
        assertEquals(PersonEditError.OUT_OF_ORDER, controller.state.value.personEditor?.error)
    }

    @Test
    fun backAsksBeforeDiscardingAndLeavingThePageDropsTheForm() = runTest {
        val controller = openEditPerson()
        // Unchanged: Back closes it at once.
        assertTrue(controller.closeTopPane())
        assertNull(controller.state.value.personEditor)

        controller.openPersonEditor()
        controller.editPerson { it.copy(fields = it.fields.copy(bio = "Notes")) }
        assertTrue(controller.closeTopPane())
        assertTrue(controller.state.value.personEditor!!.confirmDiscard)
        controller.discardPersonEditor()
        assertNull(controller.state.value.personEditor)
        assertTrue(api.saveRequests.isEmpty())

        controller.openPersonEditor()
        controller.navigate(Route.Tree(TREE_ID))
        runCurrent()
        assertNull(controller.state.value.personEditor)
    }

    @Test
    fun cardDatesStartShownAndTheChoiceIsRememberedOnThisBrowser() = runTest {
        val controller = openTree()
        assertTrue(controller.state.value.showCardDates)
        val calls = api.calls.size

        controller.setCardDates(false)
        assertFalse(controller.state.value.showCardDates)
        assertEquals(FamilyTreeController.CARD_DATES_OFF, bridge.storage[FamilyTreeController.CARD_DATES_KEY])
        // Presentation only: nothing is requested or sent, and the tree screen stays as it was.
        runCurrent()
        assertEquals(calls, api.calls.size)
        assertIs<Loadable.Ready<*>>(controller.state.value.treeScreen?.graph)

        // Kept through signing out, and read again by the next start on this browser.
        controller.signOut()
        assertFalse(controller.state.value.showCardDates)
        assertFalse(FamilyTreeController(session, api, bridge, backgroundScope).state.value.showCardDates)

        controller.setCardDates(true)
        assertEquals(FamilyTreeController.CARD_DATES_ON, bridge.storage[FamilyTreeController.CARD_DATES_KEY])
    }

    @Test
    fun theMiniMapStartsShownAndTheChoiceIsRememberedOnThisBrowser() = runTest {
        val controller = openTree()
        assertTrue(controller.state.value.showMiniMap)
        controller.setMiniMap(false)
        assertEquals(FamilyTreeController.MINI_MAP_OFF, bridge.storage[FamilyTreeController.MINI_MAP_KEY])

        // Kept through signing out, apart from *Show dates*, and read again by the next start.
        controller.signOut()
        assertFalse(controller.state.value.showMiniMap)
        val next = FamilyTreeController(session, api, bridge, backgroundScope)
        assertFalse(next.state.value.showMiniMap)
        assertTrue(next.state.value.showCardDates)
        next.setMiniMap(true)
        assertEquals(FamilyTreeController.MINI_MAP_ON, bridge.storage[FamilyTreeController.MINI_MAP_KEY])
    }

    @Test
    fun leavingTheTreeWhilePickingReturnsTheDraftToItsFormAndSaveWorks() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.CHILD))
        controller.edit(EditorAction.ChoosePerson(PersonSlot.SECOND, "kid"), EditorAction.OpenPickOnTree(PersonSlot.OTHER_PARENT))

        // Changing the view stays on the tree: still picking.
        controller.showView(TreeViewKind.DESCENDANTS)
        runCurrent()
        assertIs<EditorView.PickOnTree>(controller.state.value.editor?.view)

        // PR #41 review: a person page of the same tree ends picking but keeps the draft.
        controller.navigate(Route.Person(TREE_ID, "mum"))
        runCurrent()
        val draft = controller.state.value.editor!!
        assertEquals(EditorView.Form, draft.view)
        assertEquals("kid", draft.second)

        controller.edit(EditorAction.SetOtherParent(OtherParent.Unspecified), everyParent(ChildRelation.ADOPTED))
        controller.saveRelationship()
        runCurrent()
        assertTrue("withChild:mum+null:UNKNOWN:kid:ADOPTED" in api.calls)
        assertNull(controller.state.value.editor)
        assertEquals(Notice.RelationshipSaved, controller.state.value.personScreen?.notice)
    }

    @Test
    fun aPersonCreatedInTheEditorFillsTheChoiceAndStaysIfTheRelationshipIsCancelled() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.OpenNewPerson(PersonSlot.SECOND))
        controller.createPersonInEditor()
        assertEquals(EditorError.NAME_REQUIRED, controller.state.value.editor?.error)

        controller.edit(EditorAction.SetNewPerson(NewPersonFields(givenNames = "Pedro")))
        controller.createPersonInEditor()
        runCurrent()
        val draft = controller.state.value.editor!!
        assertEquals("new", draft.second)
        assertEquals(listOf("new"), draft.createdPeople)
        assertEquals(EditorView.Form, draft.view)
        assertTrue("createPerson:Pedro" in api.calls)

        controller.cancelRelationshipEditor()
        controller.discardRelationshipDraft()
        assertTrue(api.calls.none { it.startsWith("delete") }, "cancelling never deletes the person")
    }

    @Test
    fun anOfflinePersonCreationKeepsWhatWasTyped() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.personCreationGate = gate
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.OpenNewPerson(PersonSlot.SECOND), EditorAction.SetNewPerson(NewPersonFields(givenNames = "Pedro")))
        controller.createPersonInEditor()
        runCurrent()
        gate.complete(Unit)
        runCurrent()

        val draft = controller.state.value.editor!!
        assertEquals(EditorError.OFFLINE, draft.error)
        assertEquals("Pedro", (draft.view as EditorView.NewPerson).fields.givenNames)
        assertNull(draft.second)
    }

    @Test
    fun aConflictKeepsTheChoicesAndReviewEditsTheLatestVersion() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad").copy(version = 3))
        api.updateErrors += ApiException(ApiFailure.CONFLICT)
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.EditPartnership("u1"))
        controller.edit(EditorAction.SetType(UnionType.PARTNERS), EditorAction.SetEnded(false))
        controller.saveRelationship()
        runCurrent()
        assertEquals(EditorError.CHANGED, controller.state.value.editor?.error)

        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad").copy(version = 4))
        controller.reloadForReview()
        runCurrent()
        val draft = controller.state.value.editor!!
        assertEquals(UnionType.PARTNERS, draft.partnership.type, "the choices are kept")
        controller.saveRelationship()
        runCurrent()
        assertEquals(listOf(3L, 4L), api.updateUnionRequests.map { it.version })
        assertNull(controller.state.value.editor)
    }

    @Test
    fun theEditorOpensOnAPersonPageWithoutPickOnTreeAndReloadsTheFamily() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID/people/mum"
        val controller = controller()
        signIn()
        assertTrue(controller.canEditRelationships())
        childOfMum(controller)
        controller.edit(EditorAction.OpenPickOnTree(PersonSlot.OTHER_PARENT))
        assertEquals(EditorView.Form, controller.state.value.editor?.view, "no tree to pick on here")
        val graphReads = api.calls.count { it == "graph:$TREE_ID" }

        controller.saveRelationship()
        runCurrent()
        assertNull(controller.state.value.editor)
        assertEquals(Notice.RelationshipSaved, controller.state.value.personScreen?.notice)
        assertEquals(graphReads + 1, api.calls.count { it == "graph:$TREE_ID" })
    }

    // --- FT-115: drops, family selection and the saved family ---------------------------------------

    @Test
    fun aDropOnAPersonOpensConnectToWithBothPeople() = runTest {
        val controller = openTree()
        controller.drop("kid", CanvasTarget.Person("kid"))
        assertNull(controller.state.value.editor, "a drop on the person it started from does nothing")

        controller.drop("kid", CanvasTarget.Person("dad"))
        val draft = controller.state.value.editor!!
        assertEquals(listOf("kid", "dad"), listOf(draft.first, draft.second))
        assertTrue(draft.askDirection, "the direction is still asked (§3.1)")
    }

    @Test
    fun aDropOnACouplesDotAddsTheDroppedPersonToThatFamilyAndSelectsItOnceSaved() = runTest {
        val controller = openTree()
        controller.drop("kid", CanvasTarget.Family("u1"))
        val draft = controller.state.value.editor!!
        assertEquals("u1", draft.startFamily)
        assertEquals("kid", draft.second)
        assertEquals(OtherParent.Person("dad"), draft.otherParent)

        controller.edit(everyParent(ChildRelation.BIRTH))
        controller.saveRelationship()
        runCurrent()
        assertTrue("addChild:u1:kid:BIRTH" in api.calls)
        assertEquals(CanvasTarget.Family("u1"), controller.state.value.treeScreen?.selectedFamily, "the saved family is selected")
    }

    @Test
    fun aQueuedRelationshipIsNeitherDrawnNorSelected() = runTest {
        api.queueUnion = true
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Connect("kid", "dad"))
        controller.edit(
            EditorAction.ChooseKind(RelationshipKind.PARTNERS),
            EditorAction.SetType(UnionType.PARTNERS),
            EditorAction.SetEnded(false),
        )
        controller.saveRelationship()
        runCurrent()
        assertEquals(Notice.RelationshipQueued, controller.state.value.treeScreen?.notice)
        assertNull(controller.state.value.treeScreen?.selectedFamily)
        assertTrue(api.graph.unions.none { it.id.startsWith("u-new") }, "nothing was added to the tree")
    }

    @Test
    fun aDropOnEmptyCanvasOffersANewPersonAndCancellingSaysThePersonStays() = runTest {
        val controller = openTree()
        controller.drop("mum", null)
        assertEquals("mum", controller.state.value.treeScreen?.dropMenu)
        assertTrue(controller.closeTopPane(), "Back closes the menu first (§6)")
        assertNull(controller.state.value.treeScreen?.dropMenu)
        assertNull(controller.state.value.editor)

        controller.drop("mum", null)
        controller.chooseNewPersonAs(RelationshipKind.PARTNERS)
        val opened = controller.state.value.editor!!
        assertEquals(EditorView.NewPerson(PersonSlot.SECOND), opened.view)
        assertNull(controller.state.value.treeScreen?.dropMenu)

        controller.edit(EditorAction.SetNewPerson(NewPersonFields(givenNames = "Pedro")))
        controller.createPersonInEditor()
        runCurrent()
        val filled = controller.state.value.editor!!
        assertEquals(listOf("mum", "new"), listOf(filled.first, filled.second), "the editor now has both people")
        assertEquals(listOf("new"), filled.createdPeople)

        controller.cancelRelationshipEditor()
        assertEquals(EditorView.ConfirmDiscard, controller.state.value.editor?.view, "the discard question names the saved person")
    }

    @Test
    fun aFamilyIsOnlyHighlightedAndBackDeselectsItBeforeThePerson() = runTest {
        val controller = openTree()
        controller.selectPerson("kid")
        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.selectFamily(CanvasTarget.Family("gone"))
        val screen = controller.state.value.treeScreen!!
        assertEquals(CanvasTarget.Family("u1"), screen.selectedFamily)
        assertEquals("kid", screen.selectedPersonId, "the person and their panel stay")
        assertNull(controller.state.value.editor)

        assertTrue(controller.closeTopPane())
        assertNull(controller.state.value.treeScreen?.selectedFamily)
        assertEquals("kid", controller.state.value.treeScreen?.selectedPersonId)

        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.selectPerson("dad")
        assertNull(controller.state.value.treeScreen?.selectedFamily, "choosing a person replaces the family")
    }

    @Test
    fun aFamilyPickedOnTheTreeFillsTheOtherParentAndTheFamily() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad"), unionOf("u2", "dad", null))
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.CHILD))
        controller.edit(EditorAction.ChoosePerson(PersonSlot.SECOND, "kid"), EditorAction.OpenPickOnTree(PersonSlot.OTHER_PARENT))

        controller.selectFamily(CanvasTarget.Family("u2"))
        assertEquals(EditorError.PICKED_WRONG_FAMILY, controller.state.value.editor?.error, "dad's own family isn't mum's")

        controller.selectFamily(CanvasTarget.Family("u1"))
        val draft = controller.state.value.editor!!
        assertEquals(EditorView.Form, draft.view)
        assertEquals(OtherParent.Person("dad"), draft.otherParent)
        assertEquals("u1", draft.familyId)
        assertNull(controller.state.value.treeScreen?.selectedFamily, "picking doesn't change the selection")

        controller.edit(EditorAction.OpenPickOnTree(PersonSlot.SECOND))
        controller.selectFamily(CanvasTarget.ChildLink("u1", "kid"))
        assertEquals(EditorError.PICKED_NOT_A_PERSON, controller.state.value.editor?.error)
    }

    // --- FT-120: family details and removing relationships ---------------------------

    private fun FamilyTreeController.removal(): RemovalState? = state.value.removal

    private fun FamilyTreeController.graphNow(): TreeGraphDto = state.value.treeScreen!!.graph.valueOrNull!!

    @Test
    fun selectingAChildLineOpensItsFamilyDetailsWithThatChildMarked() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid", "sib"), unionOf("u1", "mum", "dad", "kid", "sib"))
        val controller = openTree()
        controller.selectFamily(CanvasTarget.ChildLink("u1", "kid"))
        val target = controller.state.value.treeScreen!!.selectedFamily!!
        val details = FamilyDetails.of(controller.graphNow(), target)!!
        assertEquals(listOf("mum", "dad"), details.partners)
        assertEquals(listOf("kid" to true, "sib" to false), details.children.map { it.childId to it.marked })

        // The list equivalent opens the same details without a line.
        controller.closeFamilyDetails()
        controller.openFamilyDetails(CanvasTarget.Family("u1"))
        assertEquals(CanvasTarget.Family("u1"), controller.state.value.treeScreen?.selectedFamily)
    }

    @Test
    fun removingAChildFromAFamilyKeepsEveryPersonAndTheFamilyDetails() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openTree()
        controller.selectFamily(CanvasTarget.ChildLink("u1", "kid"))
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        assertEquals(RemovalTarget.Child("u1", "kid"), controller.removal()?.target)
        assertTrue(api.calls.none { it.startsWith("deleteChild") }, "nothing is sent before the confirmation")

        controller.confirmRemoval()
        runCurrent()
        assertTrue("deleteChild:u1:kid:v1" in api.calls)
        assertNull(controller.removal())
        val screen = controller.state.value.treeScreen!!
        assertEquals(Notice.RelationshipRemoved, screen.notice)
        assertEquals(CanvasTarget.Family("u1"), screen.selectedFamily, "the family's details stay open")
        assertEquals(listOf("dad", "kid", "mum"), controller.graphNow().people.map { it.id }, "no person is deleted")
        assertTrue(controller.graphNow().unions.single().children.isEmpty())
    }

    @Test
    fun removingAPartnershipWithChildrenIsRefusedBeforeSendingAndNamesThem() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openTree()
        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.askRemoval(RemovalTarget.Family("u1"))
        val removal = controller.removal()!!
        assertEquals(RemovalError.HAS_CHILDREN, removal.error)
        assertEquals(listOf("kid"), removal.blockers)
        assertFalse(removal.canConfirm)

        controller.confirmRemoval()
        runCurrent()
        assertTrue(api.calls.none { it.startsWith("deleteUnion") }, "nothing cascades or is sent")
        assertEquals(1, controller.graphNow().unions.size)
    }

    @Test
    fun removingAChildlessPartnershipClosesItsDetails() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"), unionOf("u2", "dad", "kid").copy(version = 3))
        val controller = openTree()
        controller.selectFamily(CanvasTarget.Family("u2"))
        controller.askRemoval(RemovalTarget.Family("u2"))
        controller.confirmRemoval()
        runCurrent()
        assertTrue("deleteUnion:u2:v3" in api.calls, "sent at the version read")
        assertNull(controller.state.value.treeScreen?.selectedFamily)
        assertEquals(listOf("u1"), controller.graphNow().unions.map { it.id })
        assertEquals(3, controller.graphNow().people.size)
    }

    @Test
    fun aQueuedRemovalChangesNothingOnTheTree() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        api.queueRemoval = true
        val controller = openTree()
        controller.selectFamily(CanvasTarget.ChildLink("u1", "kid"))
        val graphCalls = api.calls.count { it.startsWith("graph:") }
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        controller.confirmRemoval()
        runCurrent()
        val screen = controller.state.value.treeScreen!!
        assertEquals(Notice.RemovalQueued, screen.notice)
        assertEquals(CanvasTarget.ChildLink("u1", "kid"), screen.selectedFamily)
        assertEquals(graphCalls, api.calls.count { it.startsWith("graph:") }, "nothing to redraw")
        assertEquals(listOf("kid"), controller.graphNow().unions.single().children.map { it.childId })
    }

    @Test
    fun offlineKeepsTheConfirmationAndRemoveTriesAgain() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        api.removalErrors += ApiException(ApiFailure.UNAVAILABLE)
        val controller = openTree()
        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        controller.confirmRemoval()
        runCurrent()
        val kept = controller.removal()!!
        assertEquals(RemovalError.OFFLINE, kept.error)
        assertTrue(kept.canConfirm)
        assertEquals(1, controller.graphNow().unions.single().children.size, "nothing changed")

        controller.confirmRemoval()
        runCurrent()
        assertNull(controller.removal())
        assertEquals(2, api.calls.count { it.startsWith("deleteChild") })
    }

    @Test
    fun aReferencedFamilyIsExplainedAndAStaleOneReloadsTheTree() = runTest {
        api.graph = graphOf(listOf("mum", "dad"), unionOf("u1", "mum", "dad"))
        api.removalErrors += ApiException(ApiFailure.CONFLICT, ApiErrorCodes.RECORD_REFERENCED)
        api.removalErrors += ApiException(ApiFailure.CONFLICT)
        val controller = openTree()
        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.askRemoval(RemovalTarget.Family("u1"))
        controller.confirmRemoval()
        runCurrent()
        assertEquals(RemovalError.REFERENCED, controller.removal()?.error)
        assertFalse(controller.removal()!!.canConfirm)

        controller.cancelRemoval()
        controller.askRemoval(RemovalTarget.Family("u1"))
        val graphCalls = api.calls.count { it.startsWith("graph:") }
        controller.confirmRemoval()
        runCurrent()
        assertEquals(RemovalError.CHANGED, controller.removal()?.error)
        assertTrue(api.calls.count { it.startsWith("graph:") } > graphCalls, "the latest version is read")
        assertEquals(CanvasTarget.Family("u1"), controller.state.value.treeScreen?.selectedFamily, "the family is kept")
    }

    @Test
    fun backClosesTheConfirmationThenTheFamilyDetailsThenThePerson() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openTree()
        controller.selectPerson("kid")
        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))

        assertTrue(controller.closeTopPane())
        assertNull(controller.removal())
        assertEquals(CanvasTarget.Family("u1"), controller.state.value.treeScreen?.selectedFamily)
        assertTrue(controller.closeTopPane())
        assertNull(controller.state.value.treeScreen?.selectedFamily)
        assertEquals("kid", controller.state.value.treeScreen?.selectedPersonId)
        assertTrue(controller.closeTopPane())
        assertFalse(controller.closeTopPane())
        assertTrue(api.calls.none { it.startsWith("delete") }, "Back never removes anything")
    }

    @Test
    fun viewersGetNoRemovalAndLosingEditAccessClosesAnOpenConfirmation() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openTree()
        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        assertNotNull(controller.removal())

        api.capabilities = api.capabilities.copy(isOwner = false, canEdit = false, canWriteTreeWide = false)
        api.tree = api.tree.copy(ownerAccountId = "someone-else")
        controller.refresh()
        runCurrent()
        assertNull(controller.removal(), "the confirmation closes; nothing is sent")
        assertEquals(CanvasTarget.Family("u1"), controller.state.value.treeScreen?.selectedFamily, "the details stay, read-only")
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        assertNull(controller.removal())
        assertTrue(api.calls.none { it.startsWith("delete") })
    }

    @Test
    fun editingFromTheDetailsOpensTheSharedEditorAndClosesAConfirmation() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openTree()
        controller.selectFamily(CanvasTarget.ChildLink("u1", "kid"))
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        controller.openRelationshipEditor(EditorStart.EditChildLink("u1", "kid"))
        assertNull(controller.removal())
        assertEquals(EditTarget.ChildLink("u1", "kid", 1), controller.state.value.editor?.editing)

        controller.edit(everyParent(ChildRelation.ADOPTED))
        controller.saveRelationship()
        runCurrent()
        assertTrue("updateChild:u1:kid:ADOPTED" in api.calls)
        assertEquals(CanvasTarget.ChildLink("u1", "kid"), controller.state.value.treeScreen?.selectedFamily, "the child's line stays selected")
    }

    @Test
    fun viewRelationshipLeavesTheDraftForTheExistingFamily() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.ChoosePerson(PersonSlot.SECOND, "dad"))
        val check = RelationshipEditor.check(controller.state.value.editor!!, controller.graphNow())
        assertEquals(listOf("u1"), check.existingPartnerships.map { it.id })

        controller.viewExistingRelationship("u1")
        assertNull(controller.state.value.editor)
        assertEquals(CanvasTarget.Family("u1"), controller.state.value.treeScreen?.selectedFamily)
        assertTrue(api.calls.none { it.startsWith("createUnion") }, "nothing was saved")
    }

    @Test
    fun familyDetailsOnAPersonPageRemoveAChildAndUnwindWithBack() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openPersonPage("kid")
        controller.openFamilyDetails(CanvasTarget.ChildLink("u1", "kid"))
        assertEquals(CanvasTarget.ChildLink("u1", "kid"), controller.state.value.personScreen?.selectedFamily)

        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        controller.confirmRemoval()
        runCurrent()
        val page = controller.state.value.personScreen!!
        assertEquals(Notice.RelationshipRemoved, page.notice)
        assertEquals(CanvasTarget.Family("u1"), page.selectedFamily)

        controller.askRemoval(RemovalTarget.Family("u1"))
        assertTrue(controller.closeTopPane(), "Back closes the confirmation")
        assertTrue(controller.closeTopPane(), "then the details")
        assertNull(controller.state.value.personScreen?.selectedFamily)
        assertFalse(controller.closeTopPane())
    }

    @Test
    fun leavingTheScreenDropsAConfirmation() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openTree()
        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        controller.navigate(Route.Person(TREE_ID, "kid"))
        runCurrent()
        assertNull(controller.removal())
    }

    // --- FT-014: capability snapshot and the proposal panel --------------------------

    private fun proposal(
        id: String,
        operation: String = "UPDATE_PERSON",
        fields: List<String> = listOf("GIVEN_NAMES", "BIO"),
        canReview: Boolean = true,
        canWithdraw: Boolean = false,
        version: Long = 1,
    ) = ChangeProposalDto(
        id = id, treeId = TREE_ID, operation = operation, targetId = "kid", status = "PENDING", reason = "OUTSIDE_BRANCH",
        proposerAccountId = "someone", createdAt = "2026-11-22T00:00:00Z",
        fields = fields.map { ProposalFieldDto(it, JsonObject(mapOf("x" to JsonPrimitive("y")))) },
        canReview = canReview, canWithdraw = canWithdraw, version = version,
    )

    private fun reviewer() = TreeCapabilitiesDto(TREE_ID, isOwner = false, canEdit = true, canWriteTreeWide = false, canReview = true, proposals = true)

    @Test
    fun theCapabilitySnapshotLoadsWithTheTreeAndGatesThePanel() = runTest {
        api.tree = api.tree.copy(ownerAccountId = "someone-else")
        api.capabilities = TreeCapabilitiesDto(TREE_ID, isOwner = false, canEdit = true, canWriteTreeWide = false, canReview = false, proposals = true)
        val controller = openTree()
        val screen = controller.state.value.treeScreen!!
        assertEquals(api.capabilities, screen.capabilities.valueOrNull)
        // A contributor gets the graph controls from the server's snapshot, not from ownership.
        val viewer = Viewer(screen.tree.valueOrNull!!, api.account)
        assertFalse(viewer.canWrite, "merges and photos stay the owner's")
        assertTrue(FamilyTreeController.canEditGraph(screen, viewer))
        assertTrue(FamilyTreeController.canUseProposals(screen))

        // With sharing off (or a viewer), there is no panel and no request.
        api.capabilities = api.capabilities.copy(proposals = false)
        val other = openTree()
        other.openProposals()
        runCurrent()
        assertNull(other.state.value.treeScreen?.proposals)
        assertTrue(api.calls.none { it.startsWith("proposals:") })
    }

    @Test
    fun aFailedSnapshotLeavesOnlyTheOwnersControls() = runTest {
        api.tree = api.tree.copy(ownerAccountId = "someone-else")
        val failing = object : FamilyTreeApi by api {
            override suspend fun capabilities(treeId: String): TreeCapabilitiesDto = throw ApiException(ApiFailure.UNAVAILABLE)
        }
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID"
        val controller = FamilyTreeController(session, failing, bridge, backgroundScope, transfer, FamilyTreeController.DEFAULT_PHOTO_CACHE_BYTES)
            .also { it.start(); runCurrent() }
        signIn()
        val screen = controller.state.value.treeScreen!!
        val viewer = Viewer(screen.tree.valueOrNull!!, api.account)
        assertFalse(FamilyTreeController.canEditGraph(screen, viewer))
        assertFalse(FamilyTreeController.canUseProposals(screen))
    }

    @Test
    fun aReviewerApprovesOnlyTheSelectedFieldsAtTheVersionShown() = runTest {
        api.capabilities = reviewer()
        api.proposalList = listOf(proposal("p1", version = 3))
        val controller = openTree()
        controller.openProposals()
        runCurrent()
        val panel = controller.state.value.treeScreen!!.proposals!!
        assertEquals(setOf("GIVEN_NAMES", "BIO"), panel.selected["p1"], "every field starts selected")

        controller.toggleProposalField("p1", "BIO")
        controller.approveProposal("p1")
        runCurrent()

        assertTrue("approve:p1:v3:[GIVEN_NAMES]" in api.calls)
        val after = controller.state.value.treeScreen!!.proposals!!
        assertEquals(ProposalOutcome.APPLIED, after.outcome)
        assertEquals("APPLIED", after.list.valueOrNull!!.single().status)
        assertEquals(2, api.calls.count { it == "graph:$TREE_ID" }, "the tree reloads after an approval")
    }

    @Test
    fun noSelectedFieldIsALocalErrorAndSendsNothing() = runTest {
        api.capabilities = reviewer()
        api.proposalList = listOf(proposal("p1", fields = listOf("GIVEN_NAMES")))
        val controller = openTree()
        controller.openProposals()
        runCurrent()
        controller.toggleProposalField("p1", "GIVEN_NAMES")
        controller.approveProposal("p1")
        runCurrent()
        assertEquals(ProposalError.NO_FIELDS, controller.state.value.treeScreen!!.proposals!!.error)
        assertTrue(api.calls.none { it.startsWith("approve:") })
    }

    @Test
    fun aConflictShowsTheChangedMessageAndReloadsTheListAndTree() = runTest {
        api.capabilities = reviewer()
        api.proposalList = listOf(proposal("p1", operation = "ADD_CHILD", fields = listOf("RECORD")))
        val controller = openTree()
        controller.openProposals()
        runCurrent()
        api.decisionFailures += ApiFailure.CONFLICT

        controller.approveProposal("p1")
        runCurrent()

        assertTrue("approve:p1:v1:null" in api.calls, "a whole-record proposal is approved without a field list")
        val panel = controller.state.value.treeScreen!!.proposals!!
        assertEquals(ProposalError.CHANGED, panel.error)
        assertNull(panel.busyId)
        assertEquals(2, api.calls.count { it == "proposals:$TREE_ID" }, "the list is read again")
        assertEquals(2, api.calls.count { it == "graph:$TREE_ID" }, "and the tree")
        assertEquals("PENDING", panel.list.valueOrNull!!.single().status)
    }

    @Test
    fun actionsFollowTheServersFlags() = runTest {
        api.capabilities = reviewer().copy(canReview = false, canEdit = false)
        api.proposalList = listOf(proposal("mine", canReview = false, canWithdraw = true), proposal("theirs", canReview = false))
        val controller = openTree()
        controller.openProposals()
        runCurrent()

        controller.approveProposal("theirs")
        controller.rejectProposal("mine")
        runCurrent()
        assertTrue(api.calls.none { it.startsWith("approve:") || it.startsWith("reject:") }, "no review without canReview")

        controller.withdrawProposal("mine")
        runCurrent()
        assertTrue("withdraw:mine:v1" in api.calls)
        assertEquals(ProposalOutcome.WITHDRAWN, controller.state.value.treeScreen!!.proposals!!.outcome)
        controller.withdrawProposal("theirs")
        runCurrent()
        assertTrue(api.calls.none { it == "withdraw:theirs:v1" })

        controller.closeProposals()
        assertNull(controller.state.value.treeScreen!!.proposals)
    }

    @Test
    fun failedReloadReplacesTheShownGraphWithTheFailure() = runTest {
        val controller = openTree()
        assertIs<Loadable.Ready<*>>(controller.state.value.treeScreen?.graph)
        api.graphFailures += ApiFailure.FORBIDDEN

        controller.createPerson(PersonInput("Elena", "", "", Sex.FEMALE, true)) {}
        runCurrent()

        assertEquals(Loadable.Failed(ApiFailure.FORBIDDEN), controller.state.value.treeScreen?.graph)

        controller.retry()
        runCurrent()
        assertIs<Loadable.Ready<*>>(controller.state.value.treeScreen?.graph)
    }

    @Test
    fun anUnnamedPersonIsCaughtBeforeAnyRequest() = runTest {
        val controller = openTree()
        val before = api.calls.size

        controller.createPerson(PersonInput("  ", "", "", Sex.UNKNOWN, true)) {}
        assertEquals(FormError.NAME_REQUIRED, controller.state.value.form.error)
        runCurrent()

        assertEquals(before, api.calls.size)
    }

    @Test
    fun latePersonWriteFailureDoesNotSetAnErrorOnTheTreeListForm() = runTest {
        val controller = openTree()
        val gate = CompletableDeferred<Unit>()
        api.personCreationGate = gate
        controller.createPerson(PersonInput("Elena", "Romero", "", Sex.FEMALE, true)) {}
        runCurrent()

        controller.navigate(Route.Trees)
        gate.complete(Unit)
        runCurrent()

        assertEquals(Route.Trees, controller.state.value.route)
        assertEquals(FormState(), controller.state.value.form)
    }

    @Test
    fun createdPersonIsSelectedAndTheTreeReloaded() = runTest {
        val controller = openTree()
        api.graph = graphOf(listOf("mum", "dad", "kid", "new"), unionOf("u1", "mum", "dad"))

        controller.createPerson(PersonInput(" Ana ", " Romero ", "", Sex.FEMALE, true)) {}
        runCurrent()

        assertTrue("createPerson:Ana" in api.calls)
        val screen = controller.state.value.treeScreen!!
        assertEquals("new", screen.selectedPersonId)
        assertTrue(screen.graph.valueOrNull!!.people.any { it.id == "new" })
    }

    @Test
    fun personPageReloadThenBackOpensTheTreeCentredOnThePerson() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID/people/kid"
        val controller = controller()
        signIn()

        val page = controller.state.value.personScreen!!
        assertEquals("kid", page.person.valueOrNull?.id)
        assertEquals(api.tree, page.tree.valueOrNull)

        controller.backToTree()
        runCurrent()
        assertEquals(Route.Tree(TREE_ID, TreeViewKind.FULL, "kid"), controller.state.value.route)
        assertEquals("/trees/$TREE_ID?root=kid", bridge.url.substringAfter('#'))
        val screen = controller.state.value.treeScreen!!
        assertEquals("kid", screen.selectedPersonId)
        assertIs<Loadable.Ready<*>>(screen.graph)
    }

    @Test
    fun unknownPersonOrTreeShowsNotFound() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID/people/nobody"
        val controller = controller()
        signIn()
        assertEquals(Loadable.Failed(ApiFailure.NOT_FOUND), controller.state.value.personScreen?.person)

        bridge.changeHash("/trees/other")
        runCurrent()
        assertEquals(Loadable.Failed(ApiFailure.NOT_FOUND), controller.state.value.treeScreen?.tree)
    }

    // --- FT-162: the family calendar -----------------------------------------------------

    private fun FamilyTreeController.under() = state.value.treeScreen!!.let { listOf(it.view, it.rootPersonId, it.selectedPersonId, it.move) }

    @Test
    fun theCalendarReturnsToTheViewAsItWasLeftAlsoAfterAPersonPage() = runTest {
        api.ancestorIds = listOf("mum", "dad")
        bridge.withHistory = true
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=ancestors&root=kid"
        val controller = controller()
        signIn()
        controller.selectPerson("mum")
        // On its way to the root when the calendar opens: it stays where it is.
        assertNotNull(controller.state.value.treeScreen?.move)
        val calls = api.calls.size

        controller.openCalendar()
        runCurrent()
        val left = listOf(TreeViewKind.ANCESTORS, "kid", "mum", null)
        assertEquals(CalendarState(CalendarMode.MONTH, day = null), controller.state.value.treeScreen?.calendar)
        assertEquals("/trees/$TREE_ID?view=ancestors&root=kid&calendar=1", bridge.url.substringAfter('#'))
        assertEquals(left, controller.under())
        assertEquals(calls, api.calls.size, "the calendar asks for nothing")
        // The selection under it isn't something Back closes.
        assertFalse(controller.hasOpenLayer())
        assertFalse(controller.closeTopPane())

        controller.showCalendar(CalendarMode.WEEK)
        controller.selectCalendarDay(12)
        controller.navigate(Route.Person(TREE_ID, "dad"))
        runCurrent()
        controller.backToTree()
        runCurrent()
        assertEquals(CalendarState(CalendarMode.WEEK, 12), controller.state.value.treeScreen?.calendar)
        assertEquals(left, controller.under())

        controller.showView(TreeViewKind.ANCESTORS)
        runCurrent()
        assertNull(controller.state.value.treeScreen?.calendar)
        assertEquals(left, controller.under())
        assertEquals(Route.Tree(TREE_ID, TreeViewKind.ANCESTORS, "kid"), controller.state.value.route)
        assertTrue(controller.hasOpenLayer())
        assertEquals(1, api.calls.count { it == "ancestors:kid" })
    }

    @Test
    fun theWholeTreeComesBackWithoutARootOrASelectionItDidNotHave() = runTest {
        val controller = openTree()
        controller.openCalendar()
        controller.showView(TreeViewKind.FULL)
        assertEquals(listOf<Any?>(TreeViewKind.FULL, null, null, null), controller.under())
        // Someone selected doesn't become the root on the way back.
        controller.selectPerson("mum")
        controller.openCalendar()
        controller.showView(TreeViewKind.FULL)
        assertEquals(listOf<Any?>(TreeViewKind.FULL, null, "mum", null), controller.under())
    }

    @Test
    fun theBrowsersBackLeavesTheCalendarAndKeepsTheSelection() = runTest {
        bridge.withHistory = true
        val controller = openTree()
        controller.selectPerson("mum")
        runCurrent()
        controller.openCalendar()
        runCurrent()
        bridge.back()
        runCurrent()
        assertNull(controller.state.value.treeScreen?.calendar)
        assertEquals("mum", controller.state.value.treeScreen?.selectedPersonId)
        bridge.forward()
        runCurrent()
        assertEquals(CalendarState(), controller.state.value.treeScreen?.calendar)
        assertEquals("mum", controller.state.value.treeScreen?.selectedPersonId)
    }

    @Test
    fun choosingTodaySelectsItAndMonthAndWeekKeepTheDay() = runTest {
        val controller = openTree()
        controller.openCalendar()
        controller.selectCalendarDay(12)
        controller.showCalendar(CalendarMode.WEEK)
        assertEquals(CalendarState(CalendarMode.WEEK, 12), controller.state.value.treeScreen?.calendar)
        controller.showCalendar(CalendarMode.TODAY)
        assertEquals(CalendarState(CalendarMode.TODAY, null), controller.state.value.treeScreen?.calendar)
        controller.showCalendar(CalendarMode.MONTH)
        assertEquals(CalendarState(CalendarMode.MONTH, null), controller.state.value.treeScreen?.calendar)
    }

    @Test
    fun anotherTreeOrAccountStartsWithoutTheCalendar() = runTest {
        val controller = openTree()
        controller.openCalendar()
        controller.selectCalendarDay(12)
        controller.navigate(Route.Tree("other"))
        runCurrent()
        assertNull(controller.state.value.treeScreen?.calendar)
        controller.navigate(Route.Tree(TREE_ID, calendar = true))
        runCurrent()
        assertEquals(CalendarState(), controller.state.value.treeScreen?.calendar)
        controller.selectCalendarDay(12)
        signIn("someone-else")
        assertNull(controller.state.value.treeScreen?.calendar?.day)
    }

    @Test
    fun aPersonFromTheCalendarWhoCannotBeLoadedLeadsBackToItAndShowInTreeLeavesIt() = runTest {
        val controller = openTree()
        controller.openCalendar()
        controller.navigate(Route.Person(TREE_ID, "nobody"))
        runCurrent()
        assertIs<Loadable.Failed>(controller.state.value.personScreen?.person)
        controller.leavePersonPage()
        assertEquals(Route.Tree(TREE_ID, calendar = true), controller.state.value.route)

        controller.navigate(Route.Person(TREE_ID, "mum"))
        runCurrent()
        controller.showInTree()
        assertNull(controller.state.value.treeScreen?.calendar)
        assertEquals("mum", controller.state.value.treeScreen?.move?.personId)
    }

    @Test
    fun theCalendarWaitsForAnOpenDraft() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.CHILD))
        assertNotNull(controller.state.value.editor)
        controller.openCalendar()
        assertNull(controller.state.value.treeScreen?.calendar)
        assertNotNull(controller.state.value.editor)
    }

    @Test
    fun backButtonChangesTheView() = runTest {
        val controller = openTree()
        controller.centerOn("kid")
        controller.showView(TreeViewKind.DESCENDANTS)
        runCurrent()
        assertTrue("descendants:kid" in api.calls)
        assertEquals("/trees/$TREE_ID?view=descendants&root=kid", bridge.url.substringAfter('#'))

        bridge.changeHash("/trees/$TREE_ID?root=kid")
        runCurrent()

        assertEquals(TreeViewKind.FULL, controller.state.value.treeScreen?.view)
        assertNull(controller.state.value.treeScreen?.branch)
    }

    // --- FT-020 the Android Back button ------------------------------------------------

    @Test
    fun backClosesTheOpenPaneThenDeselectsThenLeavesItToTheHistory() = runTest {
        val controller = openTree()
        controller.selectPerson("kid")
        controller.openActivity()
        runCurrent()

        assertTrue(controller.closeTopPane())
        assertNull(controller.state.value.treeScreen!!.activity)
        assertEquals("kid", controller.state.value.treeScreen!!.selectedPersonId)
        assertTrue(controller.closeTopPane())
        assertNull(controller.state.value.treeScreen!!.selectedPersonId)
        // Nothing open: the app goes back a route instead.
        assertFalse(controller.closeTopPane())

        controller.navigate(Route.Trees)
        runCurrent()
        assertFalse(controller.closeTopPane(), "panes belong to the tree screen")
    }

    // --- FT-016 activity feed and revert ------------------------------------------------

    @Test
    fun theOwnerOpensTheActivityAndLoadsOlderPages() = runTest {
        api.activityPages = mapOf(
            null to ActivityPageDto(listOf(activityEntry("e3"), activityEntry("e2", "SUPERSEDED")), nextBefore = "e2"),
            "e2" to ActivityPageDto(listOf(activityEntry("e2"), activityEntry("e1", "UNSUPPORTED"))),
        )
        val controller = openTree()
        controller.openActivity()
        runCurrent()

        assertTrue("activity:$TREE_ID:null" in api.calls, api.calls.toString())
        var panel = controller.state.value.treeScreen!!.activity!!
        assertEquals(listOf("e3", "e2"), panel.entries.valueOrNull?.map { it.id })
        assertEquals("e2", panel.nextBefore)

        controller.loadMoreActivity()
        runCurrent()
        panel = controller.state.value.treeScreen!!.activity!!
        // An entry already shown isn't repeated; the end of the feed has no cursor.
        assertEquals(listOf("e3", "e2", "e1"), panel.entries.valueOrNull?.map { it.id })
        assertNull(panel.nextBefore)
        controller.loadMoreActivity()
        runCurrent()
        assertEquals(1, api.calls.count { it == "activity:$TREE_ID:e2" })

        controller.closeActivity()
        assertNull(controller.state.value.treeScreen!!.activity)
    }

    @Test
    fun aRevertReloadsTheActivityAndTheTree() = runTest {
        api.activityPages = mapOf(null to ActivityPageDto(listOf(activityEntry("e2"), activityEntry("e1", "SUPERSEDED"))))
        val controller = openTree()
        controller.openActivity()
        runCurrent()
        val graphCalls = api.calls.count { it.startsWith("graph:") }

        // Only entries the server marked revertible are sent.
        controller.revertActivity("e1")
        runCurrent()
        assertTrue(api.calls.none { it == "revert:e1" })

        controller.revertActivity("e2")
        runCurrent()
        assertTrue("revert:e2" in api.calls)
        val panel = controller.state.value.treeScreen!!.activity!!
        assertTrue(panel.reverted)
        assertNull(panel.busyId)
        assertEquals(2, api.calls.count { it == "activity:$TREE_ID:null" })
        assertEquals(graphCalls + 1, api.calls.count { it.startsWith("graph:") })
    }

    @Test
    fun aRefusedRevertReportsItAndReloadsOnlyTheList() = runTest {
        api.activityPages = mapOf(null to ActivityPageDto(listOf(activityEntry("e2"))))
        api.revertFailures += ApiFailure.CONFLICT
        val controller = openTree()
        controller.openActivity()
        runCurrent()
        val graphCalls = api.calls.count { it.startsWith("graph:") }

        controller.revertActivity("e2")
        runCurrent()
        val panel = controller.state.value.treeScreen!!.activity!!
        assertEquals(ActivityError.CHANGED, panel.error)
        assertFalse(panel.reverted)
        assertEquals(2, api.calls.count { it == "activity:$TREE_ID:null" })
        assertEquals(graphCalls, api.calls.count { it.startsWith("graph:") })
    }

    @Test
    fun onlyTheOwnerAndWholeTreeAdminsGetTheActivity() = runTest {
        api.capabilities = TreeCapabilitiesDto(TREE_ID, isOwner = false, canEdit = true, canWriteTreeWide = false, canReview = true, proposals = true)
        val controller = openTree()
        controller.openActivity()
        runCurrent()
        assertNull(controller.state.value.treeScreen!!.activity)
        assertTrue(api.calls.none { it.startsWith("activity:") })
    }

    @Test
    fun aWholeTreeAdminOpensTheActivityInPlaceOfTheProposals() = runTest {
        api.capabilities = TreeCapabilitiesDto(TREE_ID, isOwner = false, canEdit = true, canWriteTreeWide = true, canReview = false, proposals = true)
        val controller = openTree()
        controller.openProposals()
        runCurrent()
        assertTrue(controller.state.value.treeScreen!!.proposals != null)
        controller.openActivity()
        runCurrent()
        val screen = controller.state.value.treeScreen!!
        assertNull(screen.proposals)
        assertTrue(screen.activity != null)
    }

    @Test
    fun anActivityResponseForAnEarlierOpeningIsDropped() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.activityGate = gate
        api.activityPages = mapOf(null to ActivityPageDto(listOf(activityEntry("old"))))
        val controller = openTree()
        controller.openActivity()
        runCurrent()
        controller.closeActivity()
        api.activityGate = null
        api.activityPages = mapOf(null to ActivityPageDto(listOf(activityEntry("new"))))
        controller.openActivity()
        runCurrent()
        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf("new"), controller.state.value.treeScreen!!.activity!!.entries.valueOrNull?.map { it.id })
    }

    @Test
    fun olderEntriesWaitForARefreshAndAppendToTheRefreshedList() = runTest {
        api.activityPages = mapOf(null to ActivityPageDto(listOf(activityEntry("e2")), nextBefore = "e2"))
        val controller = openTree()
        controller.openActivity()
        runCurrent()

        val refresh = CompletableDeferred<Unit>()
        api.activityGates[null] = refresh
        controller.refreshActivity()
        runCurrent()
        assertTrue(controller.state.value.treeScreen!!.activity!!.refreshing)
        // While the first page is being read again, older entries aren't requested.
        controller.loadMoreActivity()
        runCurrent()
        assertTrue(api.calls.none { it == "activity:$TREE_ID:e2" }, api.calls.toString())

        api.activityPages = mapOf(
            null to ActivityPageDto(listOf(activityEntry("new"), activityEntry("e2")), nextBefore = "e2"),
            "e2" to ActivityPageDto(listOf(activityEntry("e1"))),
        )
        refresh.complete(Unit)
        runCurrent()
        assertEquals(listOf("new", "e2"), controller.state.value.treeScreen!!.activity!!.entries.valueOrNull?.map { it.id })

        controller.loadMoreActivity()
        runCurrent()
        val panel = controller.state.value.treeScreen!!.activity!!
        assertEquals(listOf("new", "e2", "e1"), panel.entries.valueOrNull?.map { it.id })
        assertFalse(panel.refreshing)
        assertNull(panel.nextBefore)
    }

    @Test
    fun anOlderPageInFlightWhenARefreshStartsIsDropped() = runTest {
        api.activityPages = mapOf(
            null to ActivityPageDto(listOf(activityEntry("e2")), nextBefore = "e2"),
            "e2" to ActivityPageDto(listOf(activityEntry("e1"))),
        )
        val controller = openTree()
        controller.openActivity()
        runCurrent()

        val older = CompletableDeferred<Unit>()
        api.activityGates["e2"] = older
        controller.loadMoreActivity()
        runCurrent()
        api.activityPages = api.activityPages + (null to ActivityPageDto(listOf(activityEntry("new"), activityEntry("e2")), nextBefore = "e2"))
        controller.refreshActivity()
        runCurrent()
        older.complete(Unit)
        runCurrent()

        val panel = controller.state.value.treeScreen!!.activity!!
        assertEquals(listOf("new", "e2"), panel.entries.valueOrNull?.map { it.id })
        assertEquals("e2", panel.nextBefore)
        assertFalse(panel.loadingMore)
        // The refreshed list pages on normally.
        controller.loadMoreActivity()
        runCurrent()
        assertEquals(listOf("new", "e2", "e1"), controller.state.value.treeScreen!!.activity!!.entries.valueOrNull?.map { it.id })
    }

    // --- FT-015 side views --------------------------------------------------------------

    @Test
    fun sideViewLoadsTheChosenAnchorsSideWithPartnersAndKeepsItInTheUrl() = runTest {
        api.sideIds["mum"] = listOf("mum", "kid", "dad")
        val controller = openTree()
        controller.centerOn("mum")
        controller.showView(TreeViewKind.SIDE)
        runCurrent()

        // The anchor is exactly the person chosen; the client asks for partners and no depth cap.
        assertTrue("side:mum:depth=null:partners=true" in api.calls, api.calls.toString())
        assertEquals("/trees/$TREE_ID?view=side&root=mum", bridge.url.substringAfter('#'))
        val screen = controller.state.value.treeScreen!!
        assertEquals(TreeViewKind.SIDE, screen.view)
        assertEquals(setOf("mum", "kid", "dad"), screen.branch?.valueOrNull)
        assertEquals(1, api.calls.count { it.startsWith("side:") })
    }

    @Test
    fun sideOfAParentOpensThatParentsSideAndKeepsTheSelection() = runTest {
        api.sideIds["dad"] = listOf("dad", "kid", "mum")
        val controller = openTree()
        controller.selectPerson("kid")

        controller.showSideOf("dad")
        runCurrent()

        // The anchor is the parent the user picked, never one the client inferred.
        assertTrue("side:dad:depth=null:partners=true" in api.calls, api.calls.toString())
        assertEquals("/trees/$TREE_ID?view=side&root=dad", bridge.url.substringAfter('#'))
        val screen = controller.state.value.treeScreen!!
        assertEquals("kid", screen.selectedPersonId)
        assertEquals(setOf("dad", "kid", "mum"), screen.branch?.valueOrNull)
    }

    @Test
    fun sideViewReloadsFromABookmarkedUrl() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=side&root=dad"
        api.sideIds["dad"] = listOf("dad", "kid", "mum")
        val controller = controller()
        signIn()

        assertEquals(Route.Tree(TREE_ID, TreeViewKind.SIDE, "dad"), controller.state.value.route)
        assertEquals(setOf("dad", "kid", "mum"), controller.state.value.treeScreen?.branch?.valueOrNull)
        assertTrue("side:dad:depth=null:partners=true" in api.calls)
    }

    @Test
    fun sideViewRecentresOnAnotherAnchorAndBackReturnsToThePreviousOne() = runTest {
        api.sideIds["mum"] = listOf("mum", "kid")
        api.sideIds["dad"] = listOf("dad", "kid")
        val controller = openTree()
        controller.centerOn("mum")
        controller.showView(TreeViewKind.SIDE)
        runCurrent()

        controller.centerOn("dad")
        runCurrent()
        assertEquals("/trees/$TREE_ID?view=side&root=dad", bridge.url.substringAfter('#'))
        assertEquals(setOf("dad", "kid"), controller.state.value.treeScreen?.branch?.valueOrNull)

        bridge.changeHash("/trees/$TREE_ID?view=side&root=mum")
        runCurrent()
        assertEquals(Route.Tree(TREE_ID, TreeViewKind.SIDE, "mum"), controller.state.value.route)
        assertEquals(setOf("mum", "kid"), controller.state.value.treeScreen?.branch?.valueOrNull)

        bridge.changeHash("/trees/$TREE_ID?root=mum")
        runCurrent()
        assertNull(controller.state.value.treeScreen?.branch)
    }

    @Test
    fun aSideResponseForAnEarlierAnchorIsDiscarded() = runTest {
        val slowMum = CompletableDeferred<Unit>()
        api.sideGates["mum"] = slowMum
        api.sideIds["mum"] = listOf("mum", "kid")
        api.sideIds["dad"] = listOf("dad", "kid")
        val controller = openTree()
        controller.centerOn("mum")
        controller.showView(TreeViewKind.SIDE)
        runCurrent()
        assertEquals(Loadable.Loading, controller.state.value.treeScreen?.branch)

        controller.centerOn("dad")
        runCurrent()
        slowMum.complete(Unit)
        runCurrent()

        val screen = controller.state.value.treeScreen!!
        assertEquals(BranchKey(TreeViewKind.SIDE, "dad"), screen.branchKey)
        assertEquals(setOf("dad", "kid"), screen.branch?.valueOrNull)
    }

    @Test
    fun aSideResponseArrivingAfterTheSessionEndedIsDiscarded() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.sideGates["mum"] = gate
        api.sideIds["mum"] = listOf("mum", "kid")
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=side&root=mum"
        val controller = controller()
        signIn()
        assertEquals(Loadable.Loading, controller.state.value.treeScreen?.branch)

        session.state.value = AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED)
        runCurrent()
        gate.complete(Unit)
        runCurrent()

        assertNull(controller.state.value.treeScreen)
    }

    @Test
    fun aFailedSideRetriesOnlyTheSide() = runTest {
        api.sideFailures += ApiFailure.UNAVAILABLE
        api.sideIds["mum"] = listOf("mum", "kid")
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=side&root=mum"
        val controller = controller()
        signIn()
        assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), controller.state.value.treeScreen?.branch)
        val graphCalls = api.calls.count { it.startsWith("graph:") }

        controller.retry()
        runCurrent()

        assertEquals(setOf("mum", "kid"), controller.state.value.treeScreen?.branch?.valueOrNull)
        assertEquals(graphCalls, api.calls.count { it.startsWith("graph:") })
    }

    // --- FT-157 bloodline ---------------------------------------------------------------

    @Test
    fun bloodlineKeepsItsPersonInTheUrlAndAsksTheServerForNothingMore() = runTest {
        val controller = openTree()
        controller.selectPerson("kid")
        controller.showBloodlineOf("dad")
        runCurrent()

        assertEquals("/trees/$TREE_ID?view=bloodline&root=dad", bridge.url.substringAfter('#'))
        val screen = controller.state.value.treeScreen!!
        assertEquals("kid", screen.selectedPersonId)
        assertEquals("dad" to CanvasMove.Kind.CENTER, screen.move?.let { it.personId to it.kind })
        val calls = api.calls.toList()

        controller.centerOn("mum")
        runCurrent()
        assertEquals("/trees/$TREE_ID?view=bloodline&root=mum", bridge.url.substringAfter('#'))
        // Back: the earlier person, centered again.
        bridge.changeHash("/trees/$TREE_ID?view=bloodline&root=dad")
        runCurrent()
        assertEquals(Route.Tree(TREE_ID, TreeViewKind.BLOODLINE, "dad"), controller.state.value.route)
        assertEquals("dad", controller.state.value.treeScreen?.move?.personId)
        assertEquals(calls, api.calls.toList(), "worked out from the loaded tree")
    }

    @Test
    fun aBranchAnswerArrivingInBloodlineIsDiscarded() = runTest {
        val slow = CompletableDeferred<Unit>()
        api.sideGates["mum"] = slow
        api.sideIds["mum"] = listOf("mum", "kid")
        val controller = openTree()
        controller.centerOn("mum")
        controller.showView(TreeViewKind.SIDE)
        runCurrent()
        controller.showView(TreeViewKind.BLOODLINE)
        runCurrent()
        slow.complete(Unit)
        runCurrent()

        assertNull(controller.state.value.treeScreen?.branch)
        assertNull(controller.state.value.treeScreen?.branchKey)
    }

    @Test
    fun aBookmarkedBloodlineThatCouldNotLoadIsRetried() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=bloodline&root=mum"
        api.graphFailures += ApiFailure.UNAVAILABLE
        val controller = controller()
        signIn()
        assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), controller.state.value.treeScreen?.graph)

        controller.retry()
        runCurrent()

        val screen = controller.state.value.treeScreen!!
        assertEquals(TreeViewKind.BLOODLINE to "mum", screen.view to screen.rootPersonId)
        assertIs<Loadable.Ready<*>>(screen.graph)
        assertEquals("mum", screen.move?.personId, "still centered once it loads")
    }

    private fun TestScope.openPersonPage(personId: String = "kid"): FamilyTreeController {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID/people/$personId"
        return controller().also { signIn() }
    }

    @Test
    fun personPageReloadLoadsTheProfileFamilyAndTimelineFromTheUrl() = runTest {
        val controller = openPersonPage()

        val page = controller.state.value.personScreen!!
        assertEquals(Route.Person(TREE_ID, "kid"), controller.state.value.route)
        assertEquals("kid", page.person.valueOrNull?.id)
        assertEquals(TREE_ID, page.graph.valueOrNull?.treeId)
        assertEquals(listOf("e-kid"), page.events.valueOrNull?.map { it.id })
        assertTrue("events:kid" in api.calls)
    }

    @Test
    fun failedTimelineKeepsTheRestAndRetryReloadsOnlyIt() = runTest {
        api.eventFailures += ApiFailure.UNAVAILABLE
        val controller = openPersonPage()

        val failed = controller.state.value.personScreen!!
        assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), failed.events)
        assertIs<Loadable.Ready<*>>(failed.person)
        assertIs<Loadable.Ready<*>>(failed.graph)

        controller.retry()
        runCurrent()

        assertEquals(listOf("e-kid"), controller.state.value.personScreen!!.events.valueOrNull?.map { it.id })
        assertEquals(1, api.calls.count { it == "person:kid" }, "the person isn't fetched again")
        assertEquals(1, api.calls.count { it == "graph:$TREE_ID" }, "the family isn't fetched again")
        assertEquals(2, api.calls.count { it == "events:kid" })
    }

    @Test
    fun failedFamilyIsLocalAndRetryReloadsOnlyIt() = runTest {
        api.graphFailures += ApiFailure.SERVER
        val controller = openPersonPage()
        assertEquals(Loadable.Failed(ApiFailure.SERVER), controller.state.value.personScreen?.graph)
        assertIs<Loadable.Ready<*>>(controller.state.value.personScreen?.events)

        controller.retry()
        runCurrent()

        assertIs<Loadable.Ready<*>>(controller.state.value.personScreen?.graph)
        assertEquals(1, api.calls.count { it == "events:kid" })
    }

    @Test
    fun wrongTreeRouteIsNotFoundAndRequestsNothingElse() = runTest {
        bridge.url = "http://localhost:3000/#/trees/other-tree/people/kid"
        val controller = controller()
        signIn()

        val page = controller.state.value.personScreen!!
        assertEquals(Loadable.Failed(ApiFailure.NOT_FOUND), page.tree)
        assertEquals(Loadable.Failed(ApiFailure.NOT_FOUND), page.person)
        assertEquals(Loadable.Failed(ApiFailure.NOT_FOUND), page.graph)
        assertEquals(Loadable.Failed(ApiFailure.NOT_FOUND), page.events)
        assertTrue(api.calls.none { it.startsWith("person:") || it.startsWith("events:") || it.startsWith("graph:") })
    }

    @Test
    fun personRecordFromAnotherTreeOrIdIsNeverShown() = runTest {
        api.personOverride = personOf("kid").copy(treeId = "tree-2")
        val controller = openPersonPage()
        assertEquals(Loadable.Failed(ApiFailure.NOT_FOUND), controller.state.value.personScreen?.person)
        assertTrue(api.calls.none { it.startsWith("events:") })

        api.personOverride = personOf("someone-else")
        controller.retry()
        runCurrent()
        assertEquals(Loadable.Failed(ApiFailure.NOT_FOUND), controller.state.value.personScreen?.person)
    }

    @Test
    fun compactUuidLinkOpensTheProfileAndCentresOnTheCanonicalId() = runTest {
        val treeUuid = "0f8fad5b-d9cb-469f-a165-70867728950e"
        val personUuid = "7c9e6679-7425-40de-944b-e07fc1f90ae7"
        api.tree = TreeDto(treeUuid, "Romero", "owner", 0)
        api.personOverride = personOf(personUuid).copy(treeId = treeUuid)
        api.graph = api.graph.copy(treeId = treeUuid)
        // Hex-only and upper case: a spelling the API accepts.
        bridge.url = "http://localhost:3000/#/trees/${treeUuid.replace("-", "")}/people/${personUuid.replace("-", "").uppercase()}"
        val controller = controller()
        signIn()

        val page = controller.state.value.personScreen!!
        assertEquals(Route.Person(treeUuid, personUuid), controller.state.value.route)
        assertEquals(personUuid, page.person.valueOrNull?.id)
        assertIs<Loadable.Ready<*>>(page.graph)

        controller.showInTree()
        runCurrent()
        assertEquals(Route.Tree(treeUuid, TreeViewKind.FULL, personUuid), controller.state.value.route)
        assertEquals(personUuid, controller.state.value.treeScreen?.selectedPersonId)
    }

    @Test
    fun opaqueIdsMustMatchExactly() = runTest {
        api.personOverride = personOf("KID")
        val controller = openPersonPage("kid")

        assertEquals(Loadable.Failed(ApiFailure.NOT_FOUND), controller.state.value.personScreen?.person)
    }

    @Test
    fun retryAfterLeavingAProfileDoesNotReloadOrUpdateIt() = runTest {
        api.eventFailures += ApiFailure.UNAVAILABLE
        val controller = openPersonPage()
        assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), controller.state.value.personScreen?.events)

        controller.backToTree()
        runCurrent()
        controller.retry()
        runCurrent()

        assertEquals(1, api.calls.count { it == "events:kid" }, "the left profile isn't retried")
        assertIs<Route.Tree>(controller.state.value.route)
    }

    @Test
    fun profileResponseArrivingAfterLeavingIsDiscarded() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.eventGates += gate
        val controller = openPersonPage()

        controller.backToTree()
        runCurrent()
        gate.complete(Unit)
        runCurrent()

        assertEquals(Loadable.Loading, controller.state.value.personScreen?.events)
        assertIs<Route.Tree>(controller.state.value.route)
    }

    @Test
    fun openingARelativeChangesTheUrlAndTheBackButtonReturns() = runTest {
        val controller = openPersonPage()

        controller.openPerson("mum")
        runCurrent()
        assertEquals("/trees/$TREE_ID/people/mum", bridge.url.substringAfter('#'))
        assertEquals("mum", controller.state.value.personScreen?.person?.valueOrNull?.id)

        bridge.changeHash("/trees/$TREE_ID/people/kid")
        runCurrent()
        assertEquals(Route.Person(TREE_ID, "kid"), controller.state.value.route)
        assertEquals("kid", controller.state.value.personScreen?.person?.valueOrNull?.id)
    }

    @Test
    fun showInTreeKeepsTheViewCentresOnThePersonAndSelectsThem() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=ancestors&root=kid"
        api.ancestorIds = listOf("mum", "dad")
        val controller = controller()
        signIn()

        controller.navigate(Route.Person(TREE_ID, "mum"))
        runCurrent()
        controller.showInTree()
        runCurrent()

        assertEquals(Route.Tree(TREE_ID, TreeViewKind.ANCESTORS, "mum"), controller.state.value.route)
        assertEquals("/trees/$TREE_ID?view=ancestors&root=mum", bridge.url.substringAfter('#'))
        assertEquals("mum", controller.state.value.treeScreen?.selectedPersonId)
        assertTrue("ancestors:mum" in api.calls)
    }

    @Test
    fun backToTreeKeepsTheEarlierViewAndRootAndSelectsThePerson() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=ancestors&root=kid"
        api.ancestorIds = listOf("mum", "dad")
        val controller = controller()
        signIn()

        controller.navigate(Route.Person(TREE_ID, "mum"))
        runCurrent()
        controller.backToTree()
        runCurrent()

        assertEquals(Route.Tree(TREE_ID, TreeViewKind.ANCESTORS, "kid"), controller.state.value.route)
        assertEquals("mum", controller.state.value.treeScreen?.selectedPersonId)
    }

    @Test
    fun lateTimelineForAnEarlierPersonPageIsDiscarded() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.eventGates += gate
        api.events = listOf(birthOf("kid"), birthOf("mum"))
        val controller = openPersonPage()
        assertEquals(Loadable.Loading, controller.state.value.personScreen?.events)

        controller.openPerson("mum")
        runCurrent()
        gate.complete(Unit)
        runCurrent()

        val page = controller.state.value.personScreen!!
        assertEquals("mum", page.personId)
        assertEquals(listOf("e-mum"), page.events.valueOrNull?.map { it.id })
    }

    @Test
    fun expiredSessionDropsThePersonPage() = runTest {
        val controller = openPersonPage()
        assertIs<Loadable.Ready<*>>(controller.state.value.personScreen?.events)

        session.state.value = AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED)
        runCurrent()

        assertNull(controller.state.value.personScreen)
        assertEquals(Route.Person(TREE_ID, "kid"), controller.state.value.route)
    }

    // --- FT-007 merge ---------------------------------------------------------------------

    /** "ana" and "ana2" are the same child of mum and dad, entered twice with different details. */
    private fun duplicatesGraph(vararg extra: UnionDto) = TreeGraphDto(
        TREE_ID,
        listOf(
            personOf("mum"),
            personOf("dad"),
            personOf("ana", "Ana", living = false, paternal = "Romero"),
            // No paternal surname: blank against a value still needs a choice.
            personOf("ana2", "Ana María", living = true),
        ),
        listOf(unionOf("u1", "mum", "dad", "ana", "ana2")) + extra,
    )

    private fun TestScope.openMerge(route: String = "/trees/$TREE_ID", vararg extra: UnionDto): FamilyTreeController {
        api.graph = duplicatesGraph(*extra)
        bridge.url = "http://localhost:3000/#$route"
        val controller = controller().also { signIn() }
        controller.startMerge("ana", "ana2")
        runCurrent()
        return controller
    }

    private val FamilyTreeController.merge get() = state.value.treeScreen?.merge

    /** Keep "ana"; her surname, the duplicate's given names and living status. */
    private fun FamilyTreeController.decide() {
        chooseSurvivor("ana")
        chooseMergeValue(MergeField.GIVEN_NAMES, "ana2")
        chooseMergeValue(MergeField.SURNAME_PATERNAL, "ana")
        chooseMergeValue(MergeField.IS_LIVING, "ana2")
        confirmRetired(true)
    }

    @Test
    fun duplicateNoticeNamesEachMatchAndOpensAMergeWithTheNewPerson() = runTest {
        val controller = openTree()
        api.graph = graphOf(listOf("mum", "dad", "kid", "new"), unionOf("u1", "mum", "dad"))
        api.duplicates = listOf(DuplicateCandidateDto(personOf("kid", "Kid", paternal = "Romero"), 80))

        controller.createPerson(PersonInput("Kid", "Romero", "", Sex.UNKNOWN, true)) {}
        runCurrent()

        val notice = assertIs<Notice.PossibleDuplicates>(controller.state.value.treeScreen?.notice)
        assertEquals("new", notice.createdPersonId)
        assertEquals(listOf(DuplicateMatch("kid", "Kid Romero")), notice.candidates)

        controller.startMerge(notice.createdPersonId, notice.candidates.single().personId)
        runCurrent()

        val merge = controller.merge!!
        assertEquals("new" to "kid", merge.firstId to merge.secondId)
        val records = merge.records?.valueOrNull!!
        assertEquals(listOf("new", "kid"), listOf(records.first.id, records.second.id))
        assertTrue("person:new" in api.calls && "person:kid" in api.calls, "both records are read fresh")
    }

    @Test
    fun mergeRequiresASurvivorEveryDifferenceAndAConfirmationBeforeAnyRequest() = runTest {
        val controller = openMerge()
        assertEquals(
            setOf(MergeField.GIVEN_NAMES, MergeField.SURNAME_PATERNAL, MergeField.IS_LIVING),
            FamilyTreeController.differingFields(controller.merge!!.records!!.valueOrNull!!.first, controller.merge!!.records!!.valueOrNull!!.second),
        )

        controller.submitMerge()
        assertEquals(MergeError.SURVIVOR_REQUIRED, controller.merge?.error)
        controller.chooseSurvivor("ana")
        controller.chooseMergeValue(MergeField.GIVEN_NAMES, "ana2")
        controller.chooseMergeValue(MergeField.IS_LIVING, "ana2")
        controller.submitMerge()
        assertEquals(MergeError.CHOICES_REQUIRED, controller.merge?.error, "the blank surname still needs a choice")
        controller.chooseMergeValue(MergeField.SURNAME_PATERNAL, "ana")
        controller.submitMerge()
        assertEquals(MergeError.CONFIRMATION_REQUIRED, controller.merge?.error)

        controller.confirmRetired(true)
        controller.chooseSurvivor("ana2")
        assertEquals(false, controller.merge?.retiredConfirmed, "changing the survivor asks again which record is removed")
        controller.chooseMergeValue(MergeField.SEX, "nobody")
        assertNull(controller.merge?.choices?.get(MergeField.SEX), "only the two records' values can be chosen")
        runCurrent()

        assertTrue(api.calls.none { it.startsWith("merge:") })
    }

    @Test
    fun successfulMergeSendsOneDecisionReloadsAndOpensTheSurvivor() = runTest {
        val controller = openMerge(route = "/trees/$TREE_ID?root=ana2")
        controller.selectPerson("ana2")
        controller.decide()

        controller.submitMerge()
        runCurrent()

        assertEquals(
            listOf(
                MergePeopleRequest(
                    survivorId = "ana",
                    survivorVersion = 0,
                    retiredId = "ana2",
                    retiredVersion = 0,
                    choices = mapOf("GIVEN_NAMES" to "RETIRED", "SURNAME_PATERNAL" to "SURVIVOR", "IS_LIVING" to "RETIRED"),
                ),
            ),
            api.mergeRequests,
        )
        val screen = controller.state.value.treeScreen!!
        assertNull(screen.merge, "transient merge state is cleaned up")
        assertNull(screen.notice)
        assertEquals("ana", screen.selectedPersonId)
        assertEquals("ana", screen.rootPersonId, "a root that no longer exists is replaced by the survivor")
        assertTrue(screen.graph.valueOrNull!!.people.none { it.id == "ana2" }, "the tree is reloaded")
        assertEquals(Route.Person(TREE_ID, "ana"), controller.state.value.route)
        assertEquals("/trees/$TREE_ID/people/ana", bridge.url.substringAfter('#'))
        assertEquals(1L, controller.state.value.personScreen?.person?.valueOrNull?.version)

        // Back from the survivor's page returns to a tree view that still exists.
        controller.backToTree()
        runCurrent()
        assertEquals(Route.Tree(TREE_ID, TreeViewKind.FULL, "ana"), controller.state.value.route)
    }

    @Test
    fun conflictReloadsBothRecordsAndTheTreeAndAsksForTheChoicesAgain() = runTest {
        api.mergeFailures += ApiFailure.CONFLICT
        val controller = openMerge()
        controller.decide()

        controller.submitMerge()
        runCurrent()

        val merge = controller.merge!!
        assertEquals(MergeError.CHANGED, merge.error)
        assertEquals(false, merge.submitting)
        assertEquals("ana", merge.survivorId)
        assertEquals(emptyMap(), merge.choices)
        assertEquals(false, merge.retiredConfirmed)
        assertIs<Loadable.Ready<*>>(merge.records)
        assertEquals(2, api.calls.count { it == "person:ana2" }, "both records are read again")
        assertEquals(2, api.calls.count { it == "graph:$TREE_ID" })
        assertIs<Route.Tree>(controller.state.value.route)

        controller.decide()
        controller.submitMerge()
        runCurrent()
        assertNull(controller.state.value.treeScreen?.merge)
        assertEquals(2, api.mergeRequests.size)
    }

    @Test
    fun otherFailuresKeepTheReviewAndShowALocalizedError() = runTest {
        api.mergeFailures += ApiFailure.UNAVAILABLE
        val controller = openMerge()
        controller.decide()

        controller.submitMerge()
        runCurrent()

        val merge = controller.merge!!
        assertEquals(MergeError.UNAVAILABLE, merge.error)
        assertEquals(false, merge.submitting)
        assertEquals(3, merge.choices.size)
        assertTrue(merge.retiredConfirmed)
    }

    @Test
    fun relationshipsThatCantBeMergedAreCaughtBeforeTheRequest() = runTest {
        // ana is also recorded as ana2's parent.
        val controller = openMerge("/trees/$TREE_ID", unionOf("u2", "ana", null, "ana2"))
        controller.decide()

        controller.submitMerge()
        runCurrent()

        assertEquals(MergeError.RELATIONSHIPS, controller.merge?.error)
        assertTrue(api.calls.none { it.startsWith("merge:") })
    }

    @Test
    fun choosingAnotherRecordDropsEverythingDecidedAboutTheOldPair() = runTest {
        val controller = openMerge()
        controller.decide()

        controller.chooseSecondForMerge("mum")
        runCurrent()

        val merge = controller.merge!!
        assertEquals("ana" to "mum", merge.firstId to merge.secondId)
        assertNull(merge.survivorId)
        assertEquals(emptyMap(), merge.choices)
        assertEquals(false, merge.retiredConfirmed)
        assertEquals("mum", merge.records?.valueOrNull?.second?.id)

        controller.cancelMerge()
        assertNull(controller.merge)
    }

    @Test
    fun delayedReadFromTheSamePairCannotOverwriteANewerComparison() = runTest {
        val oldRead = CompletableDeferred<Unit>()
        api.personReadGates["ana2"] = oldRead
        val controller = openMerge()
        val latestVersion = api.graph.people.first { it.id == "ana2" }.version + 1
        api.graph = api.graph.copy(people = api.graph.people.map {
            if (it.id == "ana2") it.copy(givenNames = "Ana Lucía", version = latestVersion) else it
        })

        controller.chooseSecondForMerge("mum")
        runCurrent()
        controller.chooseSecondForMerge("ana2")
        runCurrent()
        assertEquals(latestVersion, controller.merge?.records?.valueOrNull?.second?.version)

        oldRead.complete(Unit)
        runCurrent()
        assertEquals(latestVersion, controller.merge?.records?.valueOrNull?.second?.version)
    }

    @Test
    fun onlyTheOwnerCanOpenAMerge() = runTest {
        api.tree = TreeDto(TREE_ID, "Romero", "someone-else", 0)
        val controller = openTree()
        val before = api.calls.size

        controller.startMerge("mum", "dad")
        runCurrent()

        assertNull(controller.merge)
        assertEquals(before, api.calls.size)
    }

    @Test
    fun aMergeAnsweredAfterTheSessionEndedChangesNothing() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.mergeGate = gate
        val controller = openMerge()
        controller.decide()
        controller.submitMerge()
        runCurrent()
        assertEquals(true, controller.merge?.submitting)

        session.state.value = AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED)
        runCurrent()
        gate.complete(Unit)
        runCurrent()

        assertNull(controller.state.value.treeScreen)
        assertEquals(Route.Tree(TREE_ID), controller.state.value.route, "no navigation to the survivor after the session ended")
    }

    @Test
    fun leavingTheTreeDropsTheMerge() = runTest {
        val controller = openMerge()
        controller.decide()

        controller.navigate(Route.Trees)
        controller.navigate(Route.Tree(TREE_ID))
        runCurrent()

        assertNull(controller.merge)
    }

    // --- FT-008 profile photos ----------------------------------------------------------

    private val FamilyTreeController.page get() = state.value.personScreen!!

    private fun jpegFile(size: Int = 100) = PickedFile("image/jpeg", size.toLong(), ByteArray(size) { it.toByte() })

    @Test
    fun ownerUploadsStraightToStorageThenFinalizesAttachesAndShowsThePhoto() = runTest {
        val controller = openPersonPage()
        bridge.pickedFile = jpegFile()

        controller.choosePhoto()
        runCurrent()

        assertEquals(listOf(MediaRules.SUPPORTED_CONTENT_TYPES to MediaRules.MAX_UPLOAD_BYTES), bridge.pickRequests)
        assertTrue("presign:m1:PROFILE_PHOTO:image/jpeg:100" in api.calls)
        assertEquals(listOf("https://store.test/uploads/m1?X-Amz-Signature=x" to 100), transfer.uploads, "bytes go to the presigned URL")
        assertEquals(
            listOf("finalize:m1", "photo:kid:m1:0", "download:m1"),
            api.calls.filter { it.startsWith("finalize") || it.startsWith("photo:") || it.startsWith("download") },
        )
        assertEquals("m1", controller.page.person.valueOrNull?.profileMediaId)
        assertNull(controller.page.photo, "nothing pending")
        val photo = controller.state.value.photos[PhotoKey(TREE_ID, "m1")]
        assertTrue(photo is Loadable.Ready && photo.value.contentEquals(transfer.image))
    }

    @Test
    fun unsupportedOrOversizedFilesAreRefusedBeforeAnyRequest() = runTest {
        val controller = openPersonPage()
        bridge.pickedFile = PickedFile("image/gif", 10, ByteArray(10))
        controller.choosePhoto()
        assertEquals(PhotoError.UNSUPPORTED_TYPE, controller.page.photo?.error)

        // Over the cap by its reported size: the bridge hands it over unread (no bytes).
        bridge.pickedFile = PickedFile("image/png", MediaRules.MAX_UPLOAD_BYTES + 1, ByteArray(1))
        controller.choosePhoto()
        assertEquals(PhotoError.TOO_LARGE, controller.page.photo?.error)
        assertEquals(MediaRules.MAX_UPLOAD_BYTES, bridge.pickRequests.last().second, "the cap is passed to the browser")

        bridge.pickedFile = PickedFile("image/png", 0, ByteArray(0))
        controller.choosePhoto()
        assertEquals(PhotoError.INVALID_IMAGE, controller.page.photo?.error, "an empty file")
        runCurrent()
        assertTrue(api.calls.none { it.startsWith("presign") })
        assertTrue(transfer.uploads.isEmpty())
    }

    @Test
    fun aFileThePlatformCouldNotReadIsReportedAndNothingIsSent() = runTest {
        val controller = openPersonPage()
        bridge.pickedFile = PickedFile(contentType = "", size = -1, bytes = null, readFailed = true)
        controller.choosePhoto()
        runCurrent()

        // FT-020: not reported as unsupported or too large.
        assertEquals(PhotoError.UNREADABLE, controller.page.photo?.error)
        assertTrue(api.calls.none { it.startsWith("presign") })
        assertTrue(transfer.uploads.isEmpty())
    }

    @Test
    fun aFailedFinalizeIsRetriedWithoutUploadingAgain() = runTest {
        val controller = openPersonPage()
        api.finalizeFailures += ApiFailure.UNAVAILABLE
        bridge.pickedFile = jpegFile()
        controller.choosePhoto()
        runCurrent()

        assertEquals(PhotoError.UNAVAILABLE, controller.page.photo?.error)
        assertEquals("m1", controller.page.photo?.pending?.mediaId)
        assertNull(controller.page.person.valueOrNull?.profileMediaId)

        controller.retryPhoto()
        runCurrent()

        assertEquals(1, api.calls.count { it.startsWith("presign") }, "no second upload")
        assertEquals(1, transfer.uploads.size)
        assertEquals(2, api.calls.count { it == "finalize:m1" }, "finalize is safe to repeat")
        assertEquals("m1", controller.page.person.valueOrNull?.profileMediaId)
    }

    @Test
    fun aPersonChangedMeanwhileReloadsAndTheRetryAttachesAtTheNewVersion() = runTest {
        val controller = openPersonPage()
        api.photoFailures += ApiFailure.CONFLICT
        bridge.pickedFile = jpegFile()
        controller.choosePhoto()
        runCurrent()

        assertEquals(PhotoError.CHANGED, controller.page.photo?.error)
        assertEquals(1L, controller.page.person.valueOrNull?.version, "the person was reloaded")

        controller.retryPhoto()
        runCurrent()

        assertTrue("photo:kid:m1:1" in api.calls)
        assertEquals(1, api.calls.count { it.startsWith("presign") })
        assertEquals("m1", controller.page.person.valueOrNull?.profileMediaId)
    }

    @Test
    fun aRejectedImageAsksForAnotherFileAndAFailedTransferStartsOver() = runTest {
        val controller = openPersonPage()
        api.finalizeFailures += ApiFailure.INVALID
        bridge.pickedFile = jpegFile()
        controller.choosePhoto()
        runCurrent()
        assertEquals(PhotoError.INVALID_IMAGE, controller.page.photo?.error)
        assertNull(controller.page.photo?.pending, "nothing to retry: choose another file")

        transfer.uploadFailures += ApiFailure.UNAVAILABLE
        controller.choosePhoto()
        runCurrent()
        assertEquals(PhotoError.UPLOAD_FAILED, controller.page.photo?.error)
        assertNull(controller.page.photo?.pending?.mediaId)

        controller.retryPhoto()
        runCurrent()
        assertTrue("presign:m3:PROFILE_PHOTO:image/jpeg:100" in api.calls, "a fresh upload after a failed transfer")
        assertEquals("m3", controller.page.person.valueOrNull?.profileMediaId)
    }

    @Test
    fun removingThePhotoClearsItAtTheCurrentVersion() = runTest {
        api.replacePerson(personOf("kid").copy(profileMediaId = "m0"))
        val controller = openPersonPage()
        controller.removePhoto()
        runCurrent()

        assertTrue("photo:kid:null:0" in api.calls)
        assertNull(controller.page.person.valueOrNull?.profileMediaId)
    }

    @Test
    fun onlyTheOwnerCanChangeAPhoto() = runTest {
        api.tree = api.tree.copy(ownerAccountId = "someone-else")
        val controller = openPersonPage()
        bridge.pickedFile = jpegFile()
        controller.choosePhoto()
        controller.removePhoto()
        runCurrent()
        assertTrue(bridge.pickRequests.isEmpty(), "no file chooser for a non-owner")
        assertTrue(api.calls.none { it.startsWith("presign") || it.startsWith("photo:") })
    }

    // --- FT-023 camera upload ------------------------------------------------------------

    @Test
    fun aPhotoFromTheCameraGoesThroughTheSameUpload() = runTest {
        val controller = openPersonPage()
        bridge.cameraAvailable = true
        bridge.takenPhoto = jpegFile()
        assertTrue(controller.canTakePhoto)

        controller.takePhoto()
        runCurrent()

        assertEquals(listOf(MediaRules.MAX_UPLOAD_BYTES), bridge.photoRequests, "the cap is passed to the camera")
        assertTrue(bridge.pickRequests.isEmpty(), "the file chooser isn't opened")
        assertTrue("presign:m1:PROFILE_PHOTO:image/jpeg:100" in api.calls)
        assertEquals(listOf("https://store.test/uploads/m1?X-Amz-Signature=x" to 100), transfer.uploads)
        assertEquals("m1", controller.page.person.valueOrNull?.profileMediaId)
        assertNull(controller.page.photo, "nothing pending")
    }

    @Test
    fun withoutACameraTakePhotoDoesNothing() = runTest {
        val controller = openPersonPage()
        bridge.takenPhoto = jpegFile()

        assertFalse(controller.canTakePhoto)
        controller.takePhoto()
        runCurrent()

        assertTrue(bridge.photoRequests.isEmpty())
        assertTrue(api.calls.none { it.startsWith("presign") })
    }

    @Test
    fun aCancelledCameraChangesNothing() = runTest {
        val controller = openPersonPage()
        bridge.cameraAvailable = true

        controller.takePhoto()
        runCurrent()

        assertEquals(1, bridge.photoRequests.size)
        assertNull(controller.page.photo)
        assertTrue(api.calls.none { it.startsWith("presign") })
    }

    @Test
    fun aCameraPhotoThatCantBeReadOrIsTooLargeIsReportedAndNothingIsSent() = runTest {
        val controller = openPersonPage()
        bridge.cameraAvailable = true

        bridge.takenPhoto = PickedFile(contentType = "", size = -1, bytes = null, readFailed = true)
        controller.takePhoto()
        assertEquals(PhotoError.UNREADABLE, controller.page.photo?.error)

        bridge.takenPhoto = PickedFile("image/jpeg", MediaRules.MAX_UPLOAD_BYTES + 1, ByteArray(1))
        controller.takePhoto()
        assertEquals(PhotoError.TOO_LARGE, controller.page.photo?.error)

        runCurrent()
        assertTrue(api.calls.none { it.startsWith("presign") })
        assertTrue(transfer.uploads.isEmpty())
    }

    @Test
    fun onlyTheOwnerCanTakeAPhoto() = runTest {
        api.tree = api.tree.copy(ownerAccountId = "someone-else")
        val controller = openPersonPage()
        bridge.cameraAvailable = true
        bridge.takenPhoto = jpegFile()

        controller.takePhoto()
        runCurrent()

        assertTrue(bridge.photoRequests.isEmpty(), "no camera for a non-owner")
        assertTrue(api.calls.none { it.startsWith("presign") })
    }

    @Test
    fun aPersonPagePhotoLoadsThroughAShortLivedLinkAndRetriesAfterAFailure() = runTest {
        api.replacePerson(personOf("kid").copy(profileMediaId = "m9"))
        api.downloadFailures += ApiFailure.UNAVAILABLE
        val controller = openPersonPage()
        assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), controller.state.value.photos[PhotoKey(TREE_ID, "m9")])

        controller.retry()
        runCurrent()

        assertIs<Loadable.Ready<*>>(controller.state.value.photos[PhotoKey(TREE_ID, "m9")])
        assertEquals(listOf("https://store.test/media/m9?X-Amz-Signature=y"), transfer.downloads)
    }

    @Test
    fun thePhotoCacheKeepsAByteBudgetAndNeverDropsThePreviewOnScreen() = runTest {
        // 4-byte images in a 10-byte cache: at most two fit.
        transfer.image = byteArrayOf(1, 2, 3, 4)
        api.replacePerson(personOf("kid").copy(profileMediaId = "m0"))
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID/people/kid"
        val controller = controller(photoCacheBytes = 10).also { signIn() }
        fun cached() = controller.state.value.photos.keys.map { it.mediaId }

        assertEquals(listOf("m0"), cached())
        controller.loadPhoto(TREE_ID, "m1", keepOffline = true)
        runCurrent()
        controller.loadPhoto(TREE_ID, "m2", keepOffline = true)
        runCurrent()
        assertEquals(listOf("m0", "m2"), cached(), "the oldest unused image went; the page's photo stayed")

        controller.loadPhoto(TREE_ID, "m3", keepOffline = true)
        controller.loadPhoto(TREE_ID, "m0", keepOffline = true) // used again before m3 arrives
        runCurrent()
        assertEquals(listOf("m0", "m3"), cached(), "m2 was the least recently used")
        val total = controller.state.value.photos.values.sumOf { (it as? Loadable.Ready)?.value?.size ?: 0 }
        assertTrue(total <= 10)
        assertEquals(1, transfer.downloads.count { it.contains("/m0?") }, "the preview on screen was never fetched again")
    }

    @Test
    fun differentPhotosNeedAnExplicitMergeChoiceAndBothAreShown() = runTest {
        api.graph = duplicatesGraph()
        api.replacePerson(api.graph.people.single { it.id == "ana" }.copy(profileMediaId = "p1"))
        api.replacePerson(api.graph.people.single { it.id == "ana2" }.copy(profileMediaId = "p2"))
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID"
        val controller = controller().also { signIn() }
        controller.startMerge("ana", "ana2")
        runCurrent()

        val records = controller.merge!!.records!!.valueOrNull!!
        assertTrue(MergeField.PROFILE_PHOTO in FamilyTreeController.differingFields(records.first, records.second))
        assertIs<Loadable.Ready<*>>(controller.state.value.photos[PhotoKey(TREE_ID, "p1")])
        assertIs<Loadable.Ready<*>>(controller.state.value.photos[PhotoKey(TREE_ID, "p2")])

        controller.decide()
        controller.submitMerge()
        assertEquals(MergeError.CHOICES_REQUIRED, controller.merge?.error, "the photo isn't kept or dropped silently")

        controller.chooseMergeValue(MergeField.PROFILE_PHOTO, "ana2")
        controller.submitMerge()
        runCurrent()
        assertEquals("RETIRED", api.mergeRequests.single().choices["PROFILE_PHOTO"])
    }

    // --- FT-006 follow-up: citations on the person page -----------------------------------

    private val kidTarget: CitationTarget = CitationTarget.OnPerson(PersonId("kid"))
    private val kidBirth: CitationTarget = CitationTarget.OnEvent(EventId("e-kid"))

    private fun citation(id: String, target: CitationTarget, mediaId: String? = null) =
        CitationDto(id, "s1", target.apiType, target.targetId, null, 2, null, mediaId)

    /** Eighteen events on kid's timeline, as in the reviewed browser run. */
    private fun eighteenEvents() = (1..18).map { eventOf("e$it", "kid", "RESIDENCE", "${1910 + it}", "${1910 + it}-01-01") }

    /** The page's viewer, as the page builds it. */
    private fun FamilyTreeController.viewer(): Viewer =
        Viewer(state.value.personScreen!!.tree.valueOrNull!!, state.value.account.valueOrNull!!)

    /** The Sources section as the page renders it. */
    private fun FamilyTreeController.sources(): SourcesView {
        val page = state.value.personScreen!!
        return PersonSources.view(page.person.valueOrNull!!, viewer(), page.events, page.graph, page.sources, page.citations)
    }

    @Test
    fun personPageListsPersonEventAndUnionCitationsWithoutFetchingScans() = runTest {
        api.citationsByTarget[kidTarget] = listOf(citation("c-person", kidTarget, mediaId = "scan-1"))
        api.citationsByTarget[kidBirth] = listOf(citation("c-birth", kidBirth))
        val controller = openPersonPage()

        assertEquals(Loadable.Ready(api.sourceList), controller.page.sources)
        assertEquals(setOf(kidTarget, kidBirth), controller.page.citations.keys)
        val view = assertIs<SourcesView.Listed>(controller.sources())
        assertEquals(listOf("c-person", "c-birth"), view.entries.map { it.citationId })
        assertEquals("Birth certificate", view.entries.first().sourceTitle)
        assertEquals(listOf("c-birth"), view.forEvent("e-kid").map { it.citationId }, "the timeline event links to its citation")
        assertTrue(transfer.downloads.isEmpty() && api.calls.none { it.startsWith("download:") }, "no scan is fetched until opened")

        // A partner's page also lists the union's citations, once the family has loaded.
        val union = CitationTarget.OnUnion(UnionId("u1"))
        api.citationsByTarget[union] = listOf(citation("c-union", union))
        controller.openPerson("mum")
        runCurrent()
        assertEquals(listOf("c-union"), (controller.sources() as SourcesView.Listed).entries.map { it.citationId })
        assertEquals(2, api.calls.count { it == "sources" }, "once per page opening")
    }

    @Test
    fun aVisiblePersonWithNoCitationsShowsAnEmptySection() = runTest {
        val controller = openPersonPage()

        val view = assertIs<SourcesView.Listed>(controller.sources())
        assertTrue(view.isEmpty)
        assertEquals(setOf("e-kid"), view.loadedEvents)
    }

    @Test
    fun scansAreFetchedOnlyWhenOpenedAndAtMostTwoStayOpen() = runTest {
        api.citationsByTarget[kidTarget] = listOf("a", "b", "c").map { citation("c-$it", kidTarget, mediaId = "scan-$it") }
        val controller = openPersonPage()

        controller.showScan("not-on-this-page")
        runCurrent()
        assertTrue(api.calls.none { it.startsWith("download:") }, "only a scan the page lists can be opened")

        controller.showScan("scan-a")
        controller.showScan("scan-b")
        runCurrent()
        assertEquals(listOf("download:scan-a", "download:scan-b"), api.calls.filter { it.startsWith("download:") })
        assertIs<Loadable.Ready<*>>(controller.state.value.photos[PhotoKey(TREE_ID, "scan-a")])

        controller.showScan("scan-c")
        runCurrent()
        assertEquals(listOf("scan-b", "scan-c"), controller.page.openScans, "the oldest scan closed")

        controller.hideScan("scan-b")
        controller.showScan("scan-a")
        runCurrent()
        assertEquals(listOf("scan-c", "scan-a"), controller.page.openScans)
        assertEquals(1, api.calls.count { it == "download:scan-a" }, "reopened from the cache")
    }

    @Test
    fun aClosedScanThatFailedIsNotRetried() = runTest {
        api.citationsByTarget[kidTarget] = listOf(citation("c1", kidTarget, mediaId = "scan-1"))
        api.downloadFailures += ApiFailure.UNAVAILABLE
        val controller = openPersonPage()
        controller.showScan("scan-1")
        runCurrent()
        assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), controller.state.value.photos[PhotoKey(TREE_ID, "scan-1")])

        controller.hideScan("scan-1")
        controller.retry()
        runCurrent()

        assertEquals(1, api.calls.count { it == "download:scan-1" })
    }

    @Test
    fun failedCitationsStayInTheSourcesSectionAndRetryFetchesOnlyThem() = runTest {
        api.sourceFailures += ApiFailure.SERVER
        api.citationFailures[kidBirth] = ArrayDeque(listOf(ApiFailure.UNAVAILABLE))
        api.citationsByTarget[kidBirth] = listOf(citation("c-birth", kidBirth))
        val controller = openPersonPage()

        val failed = controller.page
        assertEquals(Loadable.Failed(ApiFailure.SERVER), failed.sources)
        assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), failed.citations[kidBirth])
        assertIs<Loadable.Ready<*>>(failed.events)
        assertIs<Loadable.Ready<*>>(failed.graph)
        assertEquals(ApiFailure.SERVER, (controller.sources() as SourcesView.Listed).failure)

        controller.retry()
        runCurrent()

        assertEquals(listOf("c-birth"), (controller.sources() as SourcesView.Listed).entries.map { it.citationId })
        assertEquals(2, api.calls.count { it == "sources" })
        assertEquals(2, api.calls.count { it == "citations:EVENT:e-kid" })
        assertEquals(1, api.calls.count { it == "citations:PERSON:kid" }, "loaded parts aren't fetched again")
        assertEquals(1, api.calls.count { it == "events:kid" })
        assertEquals(1, api.calls.count { it == "graph:$TREE_ID" })
    }

    @Test
    fun anEventTheServerNowHidesHasNoCitations() = runTest {
        api.citationFailures[kidBirth] = ArrayDeque(listOf(ApiFailure.NOT_FOUND))
        val controller = openPersonPage()

        assertEquals(Loadable.Ready(emptyList()), controller.page.citations[kidBirth])
        assertTrue((controller.sources() as SourcesView.Listed).isEmpty)
    }

    @Test
    fun aMemberRequestsNoCitationsForAHiddenPersonOrAUnionWithAHiddenPartner() = runTest {
        api.tree = api.tree.copy(ownerAccountId = "someone-else")
        api.replacePerson(placeholder("kid"))
        api.replacePerson(placeholder("dad"))
        val controller = openPersonPage()

        assertEquals(SourcesView.Private, controller.sources())
        assertTrue(api.calls.none { it.startsWith("citations:") || it == "sources" })

        controller.openPerson("mum")
        runCurrent()
        assertTrue("citations:PERSON:mum" in api.calls)
        assertTrue("citations:UNION:u1" !in api.calls, "mum's union with a hidden partner isn't requested")
    }

    @Test
    fun aMembersGrantRevealedLivingRelativeIsShownAndCitedLikeAnyoneVisible() = runTest {
        // FT-013: the server sends a living person in full to a member whose grant covers
        // them; the page renders that projection, whoever owns the tree.
        api.tree = api.tree.copy(ownerAccountId = "someone-else")
        api.replacePerson(personOf("kid", "Javier", living = true))
        api.replacePerson(personOf("dad", "Luis", living = true))
        api.citationsByTarget[kidTarget] = listOf(citation("c-kid", kidTarget))
        val controller = openPersonPage()

        assertEquals("Javier", controller.page.person.valueOrNull?.let(PersonProfile::displayName))
        assertEquals(PersonStatus.LIVING, PersonProfile.header(controller.page.person.valueOrNull!!, controller.viewer()).status)
        assertTrue("citations:PERSON:kid" in api.calls)
        assertEquals(listOf("c-kid"), (controller.sources() as SourcesView.Listed).entries.map { it.citationId })

        controller.openPerson("mum")
        runCurrent()
        assertTrue("citations:UNION:u1" in api.calls, "both partners are visible, so the union's citations are requested")
    }

    @Test
    fun aRelativeRevealedByANewGrantRendersAndIsCitedOnTheNextVisit() = runTest {
        // Before the grant: the server's placeholder, nothing requested about him.
        api.tree = api.tree.copy(ownerAccountId = "someone-else")
        api.replacePerson(placeholder("kid"))
        api.citationsByTarget[kidTarget] = listOf(citation("c-kid", kidTarget))
        val controller = openPersonPage()
        assertEquals(PersonStatus.PRIVATE, PersonProfile.header(controller.page.person.valueOrNull!!, controller.viewer()).status)
        assertTrue("citations:PERSON:kid" !in api.calls)

        // The owner grants access; the server now sends him in full.
        api.replacePerson(personOf("kid", "Javier", living = true))
        controller.openPerson("mum")
        runCurrent()
        controller.openPerson("kid")
        runCurrent()

        val header = PersonProfile.header(controller.page.person.valueOrNull!!, controller.viewer())
        assertEquals(PersonStatus.LIVING, header.status)
        assertEquals("Javier", header.name)
        assertEquals(listOf("c-kid"), (controller.sources() as SourcesView.Listed).entries.map { it.citationId })

        // Revoked again: back to the placeholder, and his citations aren't requested or shown.
        api.replacePerson(placeholder("kid"))
        controller.openPerson("mum")
        runCurrent()
        val requestedBefore = api.calls.count { it == "citations:PERSON:kid" }
        controller.openPerson("kid")
        runCurrent()
        assertEquals(SourcesView.Private, controller.sources())
        assertEquals(requestedBefore, api.calls.count { it == "citations:PERSON:kid" })
    }

    @Test
    fun theOwnerStillSeesAPlaceholderTheServerSent() = runTest {
        // Ownership never overrides the server's projection on the client.
        api.replacePerson(placeholder("kid"))
        val controller = openPersonPage()

        assertEquals(PersonStatus.PRIVATE, PersonProfile.header(controller.page.person.valueOrNull!!, controller.viewer()).status)
        assertEquals(SourcesView.Private, controller.sources())
        assertTrue(api.calls.none { it.startsWith("citations:") })
    }

    @Test
    fun citationsArrivingAfterLeavingThePageAreDropped() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.citationGates[kidTarget] = gate
        api.citationsByTarget[kidTarget] = listOf(citation("c-kid", kidTarget))
        val controller = openPersonPage()
        assertEquals(Loadable.Loading, controller.page.citations[kidTarget])

        controller.openPerson("mum")
        runCurrent()
        gate.complete(Unit)
        runCurrent()

        assertEquals("mum", controller.page.personId)
        assertNull(controller.page.citations[kidTarget])
        assertTrue((controller.sources() as SourcesView.Listed).entries.none { it.citationId == "c-kid" })
    }

    @Test
    fun citationsArrivingAfterTheSessionEndedAreDropped() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.citationGates[kidTarget] = gate
        api.citationsByTarget[kidTarget] = listOf(citation("old", kidTarget))
        val controller = openPersonPage()

        session.state.value = AuthState.SignedOut(SignedOutReason.SESSION_EXPIRED)
        runCurrent()
        assertEquals(1, api.cancelledCitations, "the running request was cancelled with the session")
        gate.complete(Unit)
        runCurrent()
        assertNull(controller.state.value.personScreen)

        api.citationsByTarget[kidTarget] = listOf(citation("new", kidTarget))
        signIn("someone-new")
        assertEquals(Loadable.Ready(listOf(citation("new", kidTarget))), controller.page.citations[kidTarget])
    }

    @Test
    fun aStalledTimelineRunsOnlyAFewCitationRequestsAtOnce() = runTest {
        val stall = CompletableDeferred<Unit>()
        api.citationStall = stall
        api.events = eighteenEvents()
        val controller = openPersonPage()

        val max = FamilyTreeController.MAX_ACTIVE_CITATION_REQUESTS
        assertEquals(max, api.calls.count { it.startsWith("citations:") }, "the rest wait their turn")
        assertEquals(max, api.activeCitations)
        val queued = controller.page.citations.values.count { it == Loadable.Loading }
        assertEquals(19, queued, "the person and 18 events show as loading meanwhile")

        api.citationStall = null
        stall.complete(Unit)
        runCurrent()

        assertEquals(19, api.calls.count { it.startsWith("citations:") }, "each target once")
        assertEquals(max, api.maxActiveCitations)
        assertTrue(controller.page.citations.values.all { it is Loadable.Ready })
        assertEquals(18, (controller.sources() as SourcesView.Listed).loadedEvents.size)
    }

    @Test
    fun leavingTheProfileCancelsRunningAndQueuedCitationRequests() = runTest {
        val stall = CompletableDeferred<Unit>()
        api.citationStall = stall
        api.events = eighteenEvents()
        val controller = openPersonPage()
        val started = api.calls.count { it.startsWith("citations:") }

        // Navigation within the same tree: back to the canvas.
        controller.backToTree()
        runCurrent()

        assertEquals(FamilyTreeController.MAX_ACTIVE_CITATION_REQUESTS, api.cancelledCitations)
        assertEquals(0, api.activeCitations)
        stall.complete(Unit)
        runCurrent()
        assertEquals(started, api.calls.count { it.startsWith("citations:") }, "queued requests never start")
    }

    @Test
    fun openingARelativeStopsTheEarlierProfilesCitationsAndLoadsTheNewOnes() = runTest {
        val stall = CompletableDeferred<Unit>()
        api.citationStall = stall
        api.events = eighteenEvents()
        val union = CitationTarget.OnUnion(UnionId("u1"))
        api.citationsByTarget[union] = listOf(citation("c-union", union))
        val controller = openPersonPage()

        api.citationStall = null
        controller.openPerson("mum")
        runCurrent()
        stall.complete(Unit)
        runCurrent()

        assertEquals(FamilyTreeController.MAX_ACTIVE_CITATION_REQUESTS, api.cancelledCitations)
        assertTrue(api.calls.none { it == "citations:EVENT:e18" }, "kid's queued events were never requested")
        assertEquals(listOf("c-union"), (controller.sources() as SourcesView.Listed).entries.map { it.citationId })
        assertTrue(controller.page.citations.values.all { it is Loadable.Ready })
    }

    @Test
    fun citationsWaitForTheAccountAndThenLoadIfTheProfileIsStillOpen() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.meGate = gate
        api.citationsByTarget[kidTarget] = listOf(citation("c-person", kidTarget))
        val controller = openPersonPage()

        assertIs<Loadable.Ready<*>>(controller.page.person)
        assertIs<Loadable.Ready<*>>(controller.page.events)
        assertTrue(api.calls.none { it.startsWith("citations:") || it == "sources" }, "nothing before the viewer is known")
        assertNull(controller.page.sources)

        gate.complete(Unit)
        runCurrent()

        assertEquals(listOf("c-person"), (controller.sources() as SourcesView.Listed).entries.map { it.citationId })
        assertEquals(1, api.calls.count { it == "citations:EVENT:e-kid" })
    }

    @Test
    fun aHiddenProfileLoadedBeforeTheAccountNeverRequestsCitations() = runTest {
        api.tree = api.tree.copy(ownerAccountId = "someone-else")
        api.replacePerson(placeholder("kid"))
        val gate = CompletableDeferred<Unit>()
        api.meGate = gate
        val controller = openPersonPage()

        gate.complete(Unit)
        runCurrent()

        assertEquals(SourcesView.Private, controller.sources())
        assertTrue(api.calls.none { it.startsWith("citations:") || it == "sources" })
    }

    @Test
    fun anAccountArrivingAfterLeavingTheProfileRequestsNothing() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.meGate = gate
        val controller = openPersonPage()

        controller.backToTree()
        runCurrent()
        gate.complete(Unit)
        runCurrent()

        assertTrue(api.calls.none { it.startsWith("citations:") || it == "sources" })
    }

    // --- FT-011: invitation links -------------------------------------------------------

    private val invitationToken = "A".repeat(42) + "b"
    private val joinLink = "http://localhost:3000/#/trees/$TREE_ID/join?token=$invitationToken"

    @Test
    fun anInvitationLinkLeavesTheAddressBarBeforeTheSessionStartsAndSurvivesSignIn() = runTest {
        bridge.url = joinLink
        val controller = controller()

        // Replaced at once: the token is in no URL, route or sign-in return route.
        assertEquals("http://localhost:3000/#/trees/$TREE_ID/join", bridge.url)
        assertTrue(bridge.replacedUrls.none { invitationToken in it })
        assertEquals(Route.JoinTree(TREE_ID), controller.state.value.route)
        controller.signIn()
        runCurrent()
        assertEquals(listOf("/trees/$TREE_ID/join"), session.signInRoutes)
        assertTrue(bridge.storage.getValue(FamilyTreeController.INVITATION_KEY).contains(invitationToken), "kept for this tab across the redirect")

        // Back from sign-in (a fresh page): the page offers to accept; nothing is sent until asked.
        val returned = FamilyTreeController(session, api, bridge, backgroundScope, transfer)
        returned.start()
        runCurrent()
        signIn()
        assertEquals(JoinScreen(TREE_ID, returned.state.value.joinScreen!!.instance, hasInvitation = true), returned.state.value.joinScreen)
        assertTrue(api.redemptions.isEmpty())

        returned.acceptInvitation()
        runCurrent()
        assertEquals(listOf(TREE_ID to invitationToken), api.redemptions)
        assertEquals(Route.Tree(TREE_ID), returned.state.value.route)
        assertTrue(FamilyTreeController.INVITATION_KEY !in bridge.storage, "dropped once accepted")
        assertTrue("trees" in api.calls)
        assertTrue(api.calls.none { invitationToken in it })
        assertTrue(invitationToken !in returned.state.value.toString())
    }

    // --- FT-149: the tree after accepting, whatever was read of it before ----------------

    /** The tree opened before joining: refused, as the server does for someone who isn't a member. */
    private fun TestScope.openRefusedTree(): FamilyTreeController {
        api.treeFailures += ApiFailure.FORBIDDEN
        api.graphFailures += ApiFailure.FORBIDDEN
        return openTree().also { assertEquals(Loadable.Failed(ApiFailure.FORBIDDEN), it.state.value.treeScreen?.tree) }
    }

    private fun TestScope.openJoinLink() {
        bridge.changeHash("/trees/$TREE_ID/join?token=$invitationToken")
        runCurrent()
    }

    private val treeReads = listOf("tree:$TREE_ID", "graph:$TREE_ID", "capabilities:$TREE_ID")

    private fun FamilyTreeController.assertTreeShown() {
        val screen = state.value.treeScreen!!
        assertEquals(api.tree, screen.tree.valueOrNull)
        assertEquals(api.graph.people.size, screen.graph.valueOrNull?.people?.size)
        assertEquals(api.capabilities, screen.capabilities.valueOrNull)
    }

    @Test
    fun acceptingAfterARefusalLoadsTheTreeOnceAndNoOther() = runTest {
        val controller = openRefusedTree()
        openJoinLink()
        api.calls.clear()
        controller.acceptInvitation()
        runCurrent()

        assertEquals(Route.Tree(TREE_ID), controller.state.value.route)
        controller.assertTreeShown()
        assertEquals((treeReads + "redeem:$TREE_ID" + "trees").sorted(), api.calls.sorted())
        assertTrue(invitationToken !in controller.state.value.toString())
    }

    @Test
    fun anAnswerFromBeforeJoiningNeverReplacesTheTree() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.graphGates += gate
        val controller = openTree()
        openJoinLink()
        controller.acceptInvitation()
        runCurrent()
        controller.assertTreeShown()

        api.graphFailures += ApiFailure.FORBIDDEN
        gate.complete(Unit)
        runCurrent()
        assertTrue(api.graphFailures.isEmpty(), "the refusal arrived")
        controller.assertTreeShown()
    }

    /** PR #98 review: the tree is refused while its other reads are still on their way; [again] then loads it. */
    private fun TestScope.lateAnswersAfter(again: (FamilyTreeController) -> Unit) {
        val graphGate = CompletableDeferred<Unit>().also { api.graphGates += it }
        val capabilityGate = CompletableDeferred<Unit>().also { api.capabilityGates += it }
        val allowed = api.capabilities
        api.capabilities = allowed.copy(canEdit = false)
        api.treeFailures += ApiFailure.FORBIDDEN
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID"
        val controller = controller()
        signIn()
        assertEquals(Loadable.Failed(ApiFailure.FORBIDDEN), controller.state.value.treeScreen?.tree)

        api.capabilities = allowed
        again(controller)
        runCurrent()
        controller.assertTreeShown()
        controller.openRelationshipEditor(EditorStart.Connect("kid"))
        assertNotNull(controller.state.value.editor)

        api.graphFailures += ApiFailure.FORBIDDEN
        graphGate.complete(Unit)
        capabilityGate.complete(Unit)
        runCurrent()
        assertTrue(api.graphFailures.isEmpty(), "the late refusal arrived")
        controller.assertTreeShown()
        assertNotNull(controller.state.value.editor, "late capabilities close nothing")
    }

    @Test
    fun aLateRefusalNeverReplacesATreeTriedAgain() = runTest { lateAnswersAfter { it.retry() } }

    @Test
    fun aLateRefusalNeverReplacesATreeOpenedAgain() = runTest {
        lateAnswersAfter {
            it.navigate(Route.Person(TREE_ID, "kid"))
            runCurrent()
            it.navigate(Route.Tree(TREE_ID))
        }
    }

    @Test
    fun aLateRefusalOfTheTreeItselfNeverReplacesItOnceTriedAgain() = runTest {
        val gate = CompletableDeferred<Unit>().also { api.treeGates += it }
        api.graphFailures += ApiFailure.FORBIDDEN
        val controller = openTree()
        assertEquals(Loadable.Failed(ApiFailure.FORBIDDEN), controller.state.value.treeScreen?.graph)
        controller.retry()
        runCurrent()
        controller.assertTreeShown()

        api.treeFailures += ApiFailure.FORBIDDEN
        gate.complete(Unit)
        runCurrent()
        assertTrue(api.treeFailures.isEmpty(), "the late refusal arrived")
        controller.assertTreeShown()
    }

    @Test
    fun aLateBranchRefusalNeverReplacesTheBranchTriedAgain() = runTest {
        val gate = CompletableDeferred<Unit>().also { api.sideGates["kid"] = it }
        api.sideIds["kid"] = listOf("kid", "mum")
        api.treeFailures += ApiFailure.FORBIDDEN
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=side&root=kid"
        val controller = controller()
        signIn()
        api.sideGates.clear()
        controller.retry()
        runCurrent()
        val branch = Loadable.Ready(setOf("kid", "mum"))
        assertEquals(branch, controller.state.value.treeScreen?.branch)

        api.sideFailures += ApiFailure.FORBIDDEN
        gate.complete(Unit)
        runCurrent()
        assertTrue(api.sideFailures.isEmpty(), "the late refusal arrived")
        assertEquals(branch, controller.state.value.treeScreen?.branch)
    }

    @Test
    fun aTreeListFromBeforeJoiningNeverReplacesTheNewOne() = runTest {
        val gate = CompletableDeferred<Unit>().also { api.treesGates += it }
        api.listed = false
        val controller = controller()
        signIn()
        assertEquals(Loadable.Loading, controller.state.value.trees)
        openJoinLink()
        api.listed = true
        controller.acceptInvitation()
        runCurrent()
        assertEquals(listOf(api.tree), controller.state.value.trees.valueOrNull)
        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf(api.tree), controller.state.value.trees.valueOrNull)
    }

    @Test
    fun tryAgainOnAnotherTreesPersonReadsNothingOfTheTreeLeftBehind() = runTest {
        val other = "00000000-0000-4000-8000-0000000000bb"
        val controller = openRefusedTree()
        api.downloadFailures += ApiFailure.UNAVAILABLE
        controller.loadPhoto(TREE_ID, "m-1", keepOffline = true)
        runCurrent()
        bridge.changeHash("/trees/$other/people/kid")
        runCurrent()
        assertIs<Loadable.Failed>(controller.state.value.personScreen?.tree)
        api.calls.clear()
        controller.retry()
        runCurrent()
        assertEquals(listOf("tree:$other"), api.calls)

        // The tree left behind still loads when it is opened again.
        controller.navigate(Route.Tree(TREE_ID))
        runCurrent()
        controller.assertTreeShown()
    }

    @Test
    fun aTreeThatFailsAfterAcceptingIsTriedAgainWithoutAcceptingAgain() = runTest {
        val controller = openRefusedTree()
        openJoinLink()
        api.graphFailures += ApiFailure.UNAVAILABLE
        controller.acceptInvitation()
        runCurrent()
        assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), controller.state.value.treeScreen?.graph)

        controller.retry()
        runCurrent()
        controller.assertTreeShown()
        assertEquals(1, api.redemptions.size)
    }

    /** The user accepts, then goes to [address], still refused, before the answer comes. */
    private fun TestScope.acceptThenGoTo(address: String): FamilyTreeController {
        val controller = openRefusedTree()
        openJoinLink()
        val gate = CompletableDeferred<Unit>().also { api.redeemGate = it }
        controller.acceptInvitation()
        runCurrent()
        api.treeFailures += ApiFailure.FORBIDDEN
        bridge.changeHash(address)
        runCurrent()
        assertTrue(api.treeFailures.isEmpty(), "refused again")
        val route = controller.state.value.route
        gate.complete(Unit)
        runCurrent()
        assertEquals(route, controller.state.value.route, "it stays where the user went")
        return controller
    }

    @Test
    fun aTreeReturnedToBeforeTheAnswerLoadsAgainOnceAccepted() = runTest {
        acceptThenGoTo("/trees/$TREE_ID").assertTreeShown()
    }

    @Test
    fun aPersonPageReturnedToBeforeTheAnswerLoadsAgainOnceAccepted() = runTest {
        val controller = acceptThenGoTo("/trees/$TREE_ID/people/kid")
        assertEquals("kid", controller.state.value.personScreen?.person?.valueOrNull?.id)
    }

    @Test
    fun anotherPageOpenedBeforeTheAnswerStaysAndLoadsNothingOfTheTree() = runTest {
        val controller = openRefusedTree()
        openJoinLink()
        val gate = CompletableDeferred<Unit>().also { api.redeemGate = it }
        controller.acceptInvitation()
        controller.navigate(Route.Trees)
        runCurrent()
        api.calls.clear()
        gate.complete(Unit)
        runCurrent()
        assertEquals(Route.Trees, controller.state.value.route)
        assertEquals(listOf("trees"), api.calls)
    }

    @Test
    fun aRefusedTreeOpenedAgainLoadsAgainButALoadedOneDoesNot() = runTest {
        val controller = openRefusedTree()
        bridge.changeHash("/trees/$TREE_ID/people/kid")
        runCurrent()
        api.calls.clear()
        bridge.changeHash("/trees/$TREE_ID")
        runCurrent()
        assertEquals(treeReads.sorted(), api.calls.sorted())
        controller.assertTreeShown()

        bridge.changeHash("/trees/$TREE_ID/people/kid")
        runCurrent()
        api.calls.clear()
        bridge.changeHash("/trees/$TREE_ID")
        runCurrent()
        assertEquals(emptyList(), api.calls)
    }

    @Test
    fun aRefusedInvitationIsDroppedAndAnUnreachableServerKeepsItForARetry() = runTest {
        bridge.url = joinLink
        val controller = controller().also { signIn() }

        api.redeemFailures += ApiFailure.UNAVAILABLE
        controller.acceptInvitation()
        runCurrent()
        assertEquals(JoinError.UNAVAILABLE, controller.state.value.joinScreen?.error)
        assertEquals(true, controller.state.value.joinScreen?.hasInvitation)
        assertTrue(FamilyTreeController.INVITATION_KEY in bridge.storage)

        api.redeemFailures += ApiFailure.NOT_FOUND
        controller.acceptInvitation()
        runCurrent()
        val screen = controller.state.value.joinScreen!!
        assertEquals(JoinError.NOT_VALID to false, screen.error to screen.hasInvitation)
        assertTrue(FamilyTreeController.INVITATION_KEY !in bridge.storage)
        assertEquals(Route.JoinTree(TREE_ID), controller.state.value.route)

        // Nothing left to send.
        controller.acceptInvitation()
        runCurrent()
        assertEquals(2, api.redemptions.size)
    }

    @Test
    fun aConflictSaysThisAccountCantAcceptIt() = runTest {
        bridge.url = joinLink
        val controller = controller().also { signIn() }
        api.redeemFailures += ApiFailure.CONFLICT
        controller.acceptInvitation()
        runCurrent()
        assertEquals(JoinError.CANNOT_ACCEPT, controller.state.value.joinScreen?.error)
        assertTrue(FamilyTreeController.INVITATION_KEY !in bridge.storage)
    }

    @Test
    fun leavingTheJoinPageOrSigningOutDropsTheInvitation() = runTest {
        bridge.url = joinLink
        val controller = controller().also { signIn() }
        controller.navigate(Route.Trees)
        runCurrent()
        assertTrue(FamilyTreeController.INVITATION_KEY !in bridge.storage)
        bridge.changeHash("/trees/$TREE_ID/join")
        runCurrent()
        assertEquals(false, controller.state.value.joinScreen?.hasInvitation)

        // A link pasted into the running tab is taken the same way, then sign-out drops it.
        bridge.changeHash("/trees/$TREE_ID/join?token=$invitationToken")
        runCurrent()
        assertEquals("http://localhost:3000/#/trees/$TREE_ID/join", bridge.url)
        assertEquals(true, controller.state.value.joinScreen?.hasInvitation)
        controller.signOut()
        assertTrue(FamilyTreeController.INVITATION_KEY !in bridge.storage)
    }

    @Test
    fun malformedOrOtherTreeLinksAreClearedAndNeverSent() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID/join?token=short"
        val controller = controller().also { signIn() }
        assertEquals("http://localhost:3000/#/trees/$TREE_ID/join", bridge.url)
        assertEquals(false, controller.state.value.joinScreen?.hasInvitation)

        // A held invitation for one tree is not offered on another tree's join page.
        bridge.storage[FamilyTreeController.INVITATION_KEY] = InvitationLink("other-tree", invitationToken).encode()
        controller.navigate(Route.JoinTree(TREE_ID))
        runCurrent()
        assertEquals(false, controller.state.value.joinScreen?.hasInvitation)
        assertTrue(FamilyTreeController.INVITATION_KEY !in bridge.storage)
        controller.acceptInvitation()
        runCurrent()
        assertTrue(api.redemptions.isEmpty())
    }

    @Test
    fun aReplacementLinkOnTheSameJoinPageDiscardsThePreviousToken() = runTest {
        bridge.url = joinLink
        val controller = controller().also { signIn() }
        bridge.changeHash("/trees/$TREE_ID/join?token=invalid")
        runCurrent()
        assertEquals(false, controller.state.value.joinScreen?.hasInvitation)
        assertTrue(FamilyTreeController.INVITATION_KEY !in bridge.storage)
        controller.acceptInvitation()
        runCurrent()
        assertTrue(api.redemptions.isEmpty())

        val replacement = "C".repeat(43)
        bridge.changeHash("/trees/$TREE_ID/join?token=$replacement")
        runCurrent()
        assertEquals(true, controller.state.value.joinScreen?.hasInvitation)
        controller.acceptInvitation()
        runCurrent()
        assertEquals(listOf(TREE_ID to replacement), api.redemptions)
    }

    // FT-116: browser Back and Forward on the web (§6).

    /** The tree list, then the tree, in a browser history. */
    private fun TestScope.openTreeInBrowser(): FamilyTreeController {
        bridge.withHistory = true
        bridge.url = "http://localhost:3000/#/"
        val controller = controller().also { signIn() }
        controller.navigate(Route.Tree(TREE_ID))
        runCurrent()
        return controller
    }

    private val treeFragment = "/trees/$TREE_ID"
    private val openTreeFragment = "/trees/$TREE_ID?open=1"

    @Test
    fun browserBackDeselectsBeforeLeavingTheTree() = runTest {
        val controller = openTreeInBrowser()
        controller.selectPerson("kid")
        runCurrent()
        assertEquals(listOf("/", treeFragment, openTreeFragment), bridge.history, "a selection keeps one entry of its own")
        controller.selectFamily(CanvasTarget.Family("u1"))
        runCurrent()
        assertEquals(3, bridge.history.size, "still one entry, whatever else opens")

        bridge.back()
        runCurrent()
        assertNull(controller.state.value.treeScreen?.selectedFamily, "Back closes the family first")
        assertEquals("kid", controller.state.value.treeScreen?.selectedPersonId)
        assertEquals(openTreeFragment, bridge.history[bridge.historyPosition], "the person is still selected, so the entry is back")

        bridge.back()
        runCurrent()
        assertNull(controller.state.value.treeScreen?.selectedPersonId)
        assertEquals(Route.Tree(TREE_ID), controller.state.value.route, "deselecting stays on the tree")
        assertEquals(treeFragment, bridge.history[bridge.historyPosition])

        bridge.back()
        runCurrent()
        assertEquals(Route.Trees, controller.state.value.route, "with nothing open, Back leaves the tree")
    }

    @Test
    fun browserBackAsksBeforeDiscardingAChangedDraftAndNeverSaves() = runTest {
        val controller = openTreeInBrowser()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        runCurrent()
        assertTrue(bridge.warnsOnLeave, "a changed draft asks before the tab reloads or closes")

        bridge.back()
        runCurrent()
        assertEquals(EditorView.ConfirmDiscard, controller.state.value.editor?.view)
        assertEquals(openTreeFragment, bridge.history[bridge.historyPosition], "the question keeps an entry for the next Back")
        bridge.back()
        runCurrent()
        assertEquals(EditorView.Form, controller.state.value.editor?.view, "Back keeps editing")
        assertEquals(UnionType.MARRIED, controller.state.value.editor?.partnership?.type)

        bridge.forward()
        runCurrent()
        assertEquals(EditorView.Form, controller.state.value.editor?.view, "Forward replays nothing")

        controller.cancelRelationshipEditor()
        controller.discardRelationshipDraft()
        runCurrent()
        assertNull(controller.state.value.editor)
        assertFalse(bridge.warnsOnLeave)
        assertEquals(treeFragment, bridge.history[bridge.historyPosition], "the draft's entry is removed when it closes")
        assertEquals(Route.Tree(TREE_ID), controller.state.value.route)
        assertTrue(api.calls.none { it.startsWith("createUnion") }, "nothing is saved on Back or Forward")
    }

    @Test
    fun closingOnScreenRemovesTheEntrySoBackLeavesAtOnce() = runTest {
        val controller = openTreeInBrowser()
        controller.selectPerson("kid")
        runCurrent()
        controller.selectPerson(null)
        runCurrent()
        assertEquals(1, bridge.historyBacks)
        assertEquals(treeFragment, bridge.history[bridge.historyPosition])
        assertEquals(Route.Tree(TREE_ID), controller.state.value.route, "removing the entry doesn't leave the tree")

        bridge.back()
        runCurrent()
        assertEquals(Route.Trees, controller.state.value.route)
    }

    @Test
    fun forwardToALeftEntryReopensNothing() = runTest {
        val controller = openTreeInBrowser()
        controller.selectPerson("kid")
        runCurrent()
        bridge.back()
        runCurrent()
        assertNull(controller.state.value.treeScreen?.selectedPersonId)

        bridge.forward()
        runCurrent()
        assertNull(controller.state.value.treeScreen?.selectedPersonId, "the selection isn't restored")
        assertEquals(treeFragment, bridge.history[bridge.historyPosition], "the entry is only unmarked")
        assertEquals(Route.Tree(TREE_ID), controller.state.value.route)
    }

    // FT-148: sign-out from a layer with a history entry must not go Back, which would cancel
    // the end-session navigation the session starts and leave the Keycloak session signed in.

    @Test
    fun signingOutFromTheAccountMenuUnmarksTheEntryAndNeverGoesBack() = runTest {
        val controller = openTreeInBrowser()
        controller.toggleAccountMenu()
        runCurrent()
        assertEquals(openTreeFragment, bridge.history[bridge.historyPosition])
        var urlWhenLeaving: String? = null
        session.onSignOut = { urlWhenLeaving = bridge.url }

        controller.signOut()
        runCurrent()

        assertTrue(session.signedOut)
        assertEquals("http://localhost:3000/#$treeFragment", urlWhenLeaving, "unmarked before the session leaves")
        assertEquals(0, bridge.historyBacks, "no Back can cancel the end-session navigation")
        assertEquals("http://localhost:3000/#$treeFragment", bridge.url)
        assertIs<AuthState.SignedOut>(controller.state.value.auth)
        assertFalse(controller.state.value.accountMenuOpen)
    }

    @Test
    fun signingOutWithAChangedDraftOpenNeverGoesBackOrAsksBeforeLeaving() = runTest {
        val controller = openTreeInBrowser()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        runCurrent()
        assertTrue(bridge.warnsOnLeave)
        assertEquals(openTreeFragment, bridge.history[bridge.historyPosition])
        var warnedWhenLeaving: Boolean? = null
        session.onSignOut = { warnedWhenLeaving = bridge.warnsOnLeave }

        controller.signOut()
        runCurrent()

        assertEquals(false, warnedWhenLeaving, "the leave prompt is off before the session leaves")
        assertEquals(0, bridge.historyBacks)
        assertEquals("http://localhost:3000/#$treeFragment", bridge.url)
        assertNull(controller.state.value.editor)
        assertTrue(api.calls.none { it.startsWith("createUnion") }, "signing out saves nothing")
    }

    @Test
    fun aReloadedMarkedAddressOpensNothingAndIsUnmarked() = runTest {
        bridge.withHistory = true
        bridge.url = "http://localhost:3000/#$openTreeFragment"
        val controller = controller().also { signIn() }
        runCurrent()
        assertEquals(Route.Tree(TREE_ID), controller.state.value.route)
        assertNull(controller.state.value.editor)
        assertEquals("http://localhost:3000/#$treeFragment", bridge.url)
        assertEquals(0, bridge.historyBacks)
    }

    @Test
    fun leavingForAPersonPageAndBackKeepsTheSelectionsEntry() = runTest {
        val controller = openTreeInBrowser()
        controller.selectPerson("kid")
        runCurrent()
        controller.navigate(Route.Person(TREE_ID, "kid"))
        runCurrent()
        bridge.back()
        runCurrent()
        assertEquals(Route.Tree(TREE_ID), controller.state.value.route)
        assertEquals("kid", controller.state.value.treeScreen?.selectedPersonId)
        bridge.back()
        runCurrent()
        assertNull(controller.state.value.treeScreen?.selectedPersonId, "then Back deselects")
        assertEquals(Route.Tree(TREE_ID), controller.state.value.route)
    }

    @Test
    fun signingOutDropsTheLeaveWarning() = runTest {
        val controller = openTreeInBrowser()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        runCurrent()
        assertTrue(bridge.warnsOnLeave)
        controller.signOut()
        assertFalse(bridge.warnsOnLeave, "before the sign-out leaves the page")
    }

    // --- FT-129: hiding and resuming the side panel ---------------------------------------

    @Test
    fun hidingThePanelKeepsTheSelectionAndAChangedDraftExactlyAsItWas() = runTest {
        val controller = openTree()
        controller.selectPerson("kid")
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        controller.saveRelationship()
        controller.edit(EditorAction.OpenSearch(PersonSlot.SECOND), EditorAction.SetQuery("ki"))
        val before = controller.state.value.editor!!
        assertTrue(before.showMissing, "a refused Save left its errors")
        assertIs<EditorView.Search>(before.view)

        controller.hideSidebar()
        val hidden = controller.state.value
        assertTrue(hidden.treeScreen!!.sidebarCollapsed)
        assertEquals(before, hidden.editor, "hiding never saves, discards or changes the draft")
        assertEquals("kid", hidden.treeScreen!!.selectedPersonId)

        controller.showSidebar()
        assertFalse(controller.state.value.treeScreen!!.sidebarCollapsed)
        assertEquals(before, controller.state.value.editor, "the values, errors and step come back as they were")
        assertTrue(api.calls.none { it.startsWith("createUnion") })
    }

    @Test
    fun anotherFlowNeverReplacesAHiddenDraftItShowsItAgain() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        val draft = controller.state.value.editor!!
        controller.hideSidebar()

        controller.openRelationshipEditor(EditorStart.Connect("kid"))
        assertEquals(draft, controller.state.value.editor, "the hidden draft stays")
        assertFalse(controller.state.value.treeScreen!!.sidebarCollapsed, "and is shown again (Resume editing)")
        controller.drop("kid", CanvasTarget.Person("dad"))
        assertEquals(draft, controller.state.value.editor)
    }

    @Test
    fun aFlowStartedWhileThePanelIsHiddenShowsIt() = runTest {
        val controller = openTree()
        controller.hideSidebar()
        controller.drop("kid", CanvasTarget.Person("mum"))
        assertNotNull(controller.state.value.editor)
        assertFalse(controller.state.value.treeScreen!!.sidebarCollapsed, "the editor lives in the panel")
    }

    @Test
    fun backWithAHiddenChangedDraftShowsTheDiscardQuestion() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        controller.hideSidebar()

        assertTrue(controller.closeTopPane())
        assertEquals(EditorView.ConfirmDiscard, controller.state.value.editor?.view)
        assertFalse(controller.state.value.treeScreen!!.sidebarCollapsed, "the question is shown, not answered unseen")
        assertTrue(api.calls.none { it.startsWith("createUnion") })
    }

    @Test
    fun backWithAHiddenUnchangedDraftClosesItAndThePanelStaysHidden() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.hideSidebar()
        assertTrue(controller.closeTopPane())
        assertNull(controller.state.value.editor)
        assertTrue(controller.state.value.treeScreen!!.sidebarCollapsed)
    }

    @Test
    fun aPickOnTheTreeReturnsToAVisibleForm() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.CHILD))
        controller.edit(EditorAction.OpenPickOnTree(PersonSlot.SECOND))
        controller.hideSidebar()
        controller.selectPerson("kid")
        assertEquals(EditorView.Form, controller.state.value.editor?.view)
        assertFalse(controller.state.value.treeScreen!!.sidebarCollapsed)
    }

    @Test
    fun aHiddenChangedDraftStillAsksBeforeTheTabCloses() = runTest {
        val controller = openTreeInBrowser()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        controller.hideSidebar()
        runCurrent()
        assertTrue(bridge.warnsOnLeave)

        // Browser Back still unwinds it: the discard question, shown in the panel again.
        bridge.back()
        runCurrent()
        assertEquals(EditorView.ConfirmDiscard, controller.state.value.editor?.view)
        assertFalse(controller.state.value.treeScreen!!.sidebarCollapsed)
    }

    @Test
    fun leavingTheTreeOrSigningOutStillDropsAHiddenDraft() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        controller.hideSidebar()
        controller.navigate(Route.Trees)
        assertNull(controller.state.value.editor, "leaving the tree drops the draft, hidden or not")

        controller.navigate(Route.Tree(TREE_ID))
        runCurrent()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.hideSidebar()
        controller.signOut()
        assertNull(controller.state.value.editor)
        assertNull(controller.state.value.treeScreen)
    }

    @Test
    fun theHiddenPanelSurvivesAViewChangeButNotAnotherTree() = runTest {
        val controller = openTree()
        controller.hideSidebar()
        controller.showView(TreeViewKind.ANCESTORS)
        runCurrent()
        assertTrue(controller.state.value.treeScreen!!.sidebarCollapsed, "same tree screen, same layout")
        assertFalse(controller.hasOpenLayer(), "a hidden panel is not something Back closes")
    }

    // --- FT-143: selecting a target shows the hidden side panel ----------------------------

    @Test
    fun selectingAPersonFamilyOrChildLineShowsTheHiddenPanel() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openTree()
        fun collapsed() = controller.state.value.treeScreen!!.sidebarCollapsed

        controller.hideSidebar()
        controller.selectPerson("kid")
        assertFalse(collapsed(), "a person")
        assertEquals("kid", controller.state.value.treeScreen!!.selectedPersonId)

        controller.hideSidebar()
        controller.selectFamily(CanvasTarget.Family("u1"))
        assertFalse(collapsed(), "a family junction")
        assertEquals(CanvasTarget.Family("u1"), controller.state.value.treeScreen!!.selectedFamily)

        controller.hideSidebar()
        controller.selectFamily(CanvasTarget.ChildLink("u1", "kid"))
        assertFalse(collapsed(), "a child's line")

        // The non-canvas entry point: a family chosen from the selected person's Families list.
        controller.hideSidebar()
        controller.openFamilyDetails(CanvasTarget.Family("u1"))
        assertFalse(collapsed(), "a family from a list")
        assertEquals(CanvasTarget.Family("u1"), controller.state.value.treeScreen!!.selectedFamily)
    }

    @Test
    fun selectingTheSameTargetAgainShowsTheHiddenPanel() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openTree()
        controller.selectPerson("kid")
        controller.hideSidebar()
        controller.selectPerson("kid")
        assertFalse(controller.state.value.treeScreen!!.sidebarCollapsed, "the same person again")

        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.hideSidebar()
        controller.selectFamily(CanvasTarget.Family("u1"))
        assertFalse(controller.state.value.treeScreen!!.sidebarCollapsed, "the same family again")
    }

    @Test
    fun deselectingBackOrAnUnknownFamilyLeaveThePanelHidden() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openTree()
        controller.selectPerson("kid")
        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.hideSidebar()

        controller.selectFamily(CanvasTarget.Family("gone"))
        assertTrue(controller.state.value.treeScreen!!.sidebarCollapsed, "an unknown family selects nothing")
        assertTrue(controller.closeTopPane(), "Back clears the family")
        assertTrue(controller.state.value.treeScreen!!.sidebarCollapsed)
        assertTrue(controller.closeTopPane(), "then the person")
        assertNull(controller.state.value.treeScreen!!.selectedPersonId)
        assertTrue(controller.state.value.treeScreen!!.sidebarCollapsed)

        controller.selectPerson("kid")
        controller.hideSidebar()
        controller.selectPerson(null) // empty canvas
        controller.selectFamily(null)
        assertTrue(controller.state.value.treeScreen!!.sidebarCollapsed)
    }

    @Test
    fun aRemovalBeingSentKeepsTheSelectionAndThePanelAsTheyAre() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val gate = CompletableDeferred<Unit>()
        api.removalGate = gate
        val controller = openTree()
        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        controller.confirmRemoval()
        runCurrent()
        assertTrue(controller.removal()!!.sending)
        controller.hideSidebar()

        controller.selectPerson("mum")
        controller.selectFamily(CanvasTarget.ChildLink("u1", "kid"))
        val screen = controller.state.value.treeScreen!!
        assertTrue(screen.sidebarCollapsed, "a selection refused while sending opens nothing")
        assertNull(screen.selectedPersonId)
        assertEquals(CanvasTarget.Family("u1"), screen.selectedFamily)
        gate.complete(Unit)
        runCurrent()
    }

    @Test
    fun anAskedRemovalIsDroppedForAnotherTargetWhichShowsThePanel() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openTree()
        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        controller.hideSidebar()
        controller.selectPerson("dad")
        assertNull(controller.removal(), "nothing is removed; the question belonged to the family")
        assertFalse(controller.state.value.treeScreen!!.sidebarCollapsed)
        assertTrue(api.calls.none { it.startsWith("deleteChild") })
    }

    @Test
    fun selectingWithAHiddenDraftShowsTheSameDraftAndSavesNothing() = runTest {
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        val draft = controller.state.value.editor!!
        controller.hideSidebar()

        controller.selectPerson("kid")
        assertFalse(controller.state.value.treeScreen!!.sidebarCollapsed, "the panel comes back, with the draft in it")
        assertEquals(draft, controller.state.value.editor, "never replaced or changed")

        controller.hideSidebar()
        controller.selectFamily(CanvasTarget.ChildLink("u1", "kid"))
        assertFalse(controller.state.value.treeScreen!!.sidebarCollapsed)
        assertEquals(draft, controller.state.value.editor)
        assertTrue(api.calls.none { it.startsWith("createUnion") || it.startsWith("addChild") })
    }

    // --- FT-141: the account's date format ------------------------------------------------

    @Test
    fun aDateFormatAppliesAtOnceAndTheServersAnswerConfirmsIt() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.dateFormatGate = gate
        val controller = openTree()
        controller.setDateFormat(DateFormat.MONTH_NAME)
        assertEquals("MONTH_NAME", controller.state.value.account.valueOrNull?.dateFormat, "shown before the answer")
        assertTrue(controller.state.value.dateFormatSaving)
        controller.setDateFormat(DateFormat.YEAR_MONTH_DAY)
        runCurrent()
        assertEquals(listOf("dateFormat:MONTH_NAME"), api.calls.filter { it.startsWith("dateFormat") }, "one change at a time")
        gate.complete(Unit)
        runCurrent()
        assertFalse(controller.state.value.dateFormatSaving)
        assertEquals("MONTH_NAME", controller.state.value.account.valueOrNull?.dateFormat)
        controller.setDateFormat(DateFormat.MONTH_NAME)
        runCurrent()
        assertEquals(1, api.calls.count { it.startsWith("dateFormat") }, "the format it already has sends nothing")
    }

    @Test
    fun aDateFormatThatCantBeSavedIsUndoneAndSaysSo() = runTest {
        api.dateFormatFailures += ApiFailure.UNAVAILABLE
        val controller = openTree()
        controller.setDateFormat(DateFormat.DAY_MONTH_YEAR)
        runCurrent()
        assertEquals("AUTO", controller.state.value.account.valueOrNull?.dateFormat, "the previous format is back")
        assertEquals(ApiFailure.UNAVAILABLE, controller.state.value.dateFormatError)
        assertFalse(controller.state.value.dateFormatSaving)
        controller.setDateFormat(DateFormat.DAY_MONTH_YEAR)
        runCurrent()
        assertEquals("DAY_MONTH_YEAR", controller.state.value.account.valueOrNull?.dateFormat, "trying again works")
        assertNull(controller.state.value.dateFormatError)
    }

    @Test
    fun anAccountReadBegunBeforeAChangeDoesntUndoIt() = runTest {
        // PR #53 review: a refresh's slow /me, read while the account was AUTO, arrives after the save.
        val controller = openTree()
        val gate = CompletableDeferred<Unit>()
        api.meGate = gate
        controller.refresh()
        runCurrent()
        controller.setDateFormat(DateFormat.MONTH_NAME)
        runCurrent()
        assertEquals("MONTH_NAME", controller.state.value.account.valueOrNull?.dateFormat)
        gate.complete(Unit)
        runCurrent()
        assertEquals("MONTH_NAME", controller.state.value.account.valueOrNull?.dateFormat, "the older read doesn't undo it")
        controller.setDateFormat(DateFormat.AUTO)
        runCurrent()
        assertEquals("dateFormat:AUTO", api.calls.last { it.startsWith("dateFormat") }, "choosing Automatic is sent, not taken as unchanged")
        assertEquals("AUTO", api.account.dateFormat)
    }

    @Test
    fun anAccountReadBegunWhileAChangeIsSavingDoesntUndoIt() = runTest {
        // PR #53 review: /me read AUTO while the PUT was pending, and arrives after it finished.
        val controller = openTree()
        val save = CompletableDeferred<Unit>()
        api.dateFormatGate = save
        controller.setDateFormat(DateFormat.MONTH_NAME)
        runCurrent()
        val read = CompletableDeferred<Unit>()
        api.meGate = read
        controller.refresh()
        runCurrent()
        save.complete(Unit)
        runCurrent()
        assertEquals("MONTH_NAME", controller.state.value.account.valueOrNull?.dateFormat)
        assertFalse(controller.state.value.dateFormatSaving)
        read.complete(Unit)
        runCurrent()
        assertEquals("MONTH_NAME", controller.state.value.account.valueOrNull?.dateFormat, "the read begun during the save doesn't undo it")

        // A read begun after the save settles is current again and is taken as it is.
        api.meGate = null
        controller.refresh()
        runCurrent()
        assertEquals("MONTH_NAME", controller.state.value.account.valueOrNull?.dateFormat)
    }

    @Test
    fun aDateFormatAnswerArrivingAfterSignOutChangesNothing() = runTest {
        val gate = CompletableDeferred<Unit>()
        api.dateFormatGate = gate
        val controller = openTree()
        controller.setDateFormat(DateFormat.MONTH_NAME)
        controller.signOut()
        gate.complete(Unit)
        runCurrent()
        assertFalse(controller.state.value.dateFormatSaving)
        assertIs<Loadable.Loading>(controller.state.value.account)
    }

    @Test
    fun theAccountMenuIsTheTopLayerForBack() = runTest {
        // PR #53 review: Back and Escape close the account menu before anything under it.
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.toggleAccountMenu()
        assertTrue(controller.hasOpenLayer())
        assertTrue(controller.closeTopPane())
        assertFalse(controller.state.value.accountMenuOpen)
        assertNotNull(controller.state.value.editor, "the editor stays")
        assertTrue(controller.closeTopPane())
        assertNull(controller.state.value.editor)
    }

    @Test
    fun browserBackClosesTheAccountMenuFirst() = runTest {
        val controller = openTreeInBrowser()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        runCurrent()
        controller.toggleAccountMenu()
        runCurrent()
        bridge.back()
        runCurrent()
        assertFalse(controller.state.value.accountMenuOpen)
        assertNotNull(controller.state.value.editor)
        assertEquals(Route.Tree(TREE_ID), controller.state.value.route)
    }

    // --- FT-158: the account menu and Settings ----------------------------------------------

    @Test
    fun backClosesTheMenuThenSettingsThenWhatWasUnderThem() = runTest {
        val controller = openTreeInBrowser()
        controller.selectPerson("kid")
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        runCurrent()
        val before = controller.state.value
        controller.toggleAccountMenu()
        controller.openSettings()
        runCurrent()
        assertFalse(controller.state.value.accountMenuOpen, "choosing Settings closes the menu")
        controller.toggleAccountMenu()
        runCurrent()

        bridge.back()
        runCurrent()
        assertFalse(controller.state.value.accountMenuOpen)
        assertTrue(controller.state.value.settingsOpen, "one layer at a time")
        assertEquals(openTreeFragment, bridge.history[bridge.historyPosition])

        bridge.back()
        runCurrent()
        assertEquals(before, controller.state.value, "the tree, its selection and the draft are as they were")
        assertEquals(openTreeFragment, bridge.history[bridge.historyPosition], "the draft keeps its entry")
    }

    @Test
    fun leavingSettingsForTheTreeListOrAnotherAddressShowsThatPage() = runTest {
        val controller = openTreeInBrowser()
        controller.openSettings()
        runCurrent()
        controller.openTreeList()
        runCurrent()
        assertEquals(Route.Trees, controller.state.value.route)
        assertFalse(controller.state.value.settingsOpen)

        controller.openSettings()
        runCurrent()
        bridge.changeHash(treeFragment)
        runCurrent()
        assertEquals(Route.Tree(TREE_ID), controller.state.value.route)
        assertFalse(controller.state.value.settingsOpen)
    }

    @Test
    fun signingOutOverSettingsLeavesNothingForBackToShow() = runTest {
        val controller = openTreeInBrowser()
        controller.openSettings()
        controller.toggleAccountMenu()
        runCurrent()
        controller.signOut()
        runCurrent()
        assertEquals(0, bridge.historyBacks, "no Back can cancel the end-session navigation")
        bridge.back()
        runCurrent()
        assertIs<AuthState.SignedOut>(controller.state.value.auth)
        assertFalse(controller.state.value.settingsOpen)
        assertNull(controller.state.value.account.valueOrNull)
    }

    // --- FT-160: changing the password at Keycloak ------------------------------------------

    @Test
    fun aPasswordChangeKeepsThePageAndItsDraftAndSaysHowItEnded() = runTest {
        val controller = openTreeInBrowser()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        controller.openSettings()
        runCurrent()
        val before = controller.state.value
        controller.openAccountAction(AccountAction.CHANGE_PASSWORD)
        runCurrent()
        assertEquals(listOf(treeFragment), session.passwordRoutes)
        assertEquals(before, controller.state.value, "nothing is claimed or lost while the browser is open")
        assertTrue(bridge.warnsOnLeave, "the web asks before leaving the draft")

        session.ended(AccountAction.CHANGE_PASSWORD, AccountActionOutcome.CANCELLED)
        runCurrent()
        assertEquals(before, controller.state.value)

        session.ended(AccountAction.CHANGE_PASSWORD, AccountActionOutcome.CHANGED)
        runCurrent()
        assertEquals(before.copy(accountMessage = AccountMessage.PASSWORD_CHANGED), controller.state.value)
        assertNull(session.accountAction.value, "said once")
        controller.closeSettings()
        controller.openSettings()
        assertNull(controller.state.value.accountMessage)
    }

    @Test
    fun theWebAsksBeforeLeavingAMergeWithChoicesMade() = runTest {
        bridge.withHistory = true
        val controller = openMerge()
        runCurrent()
        assertFalse(bridge.warnsOnLeave)
        controller.chooseSurvivor("ana")
        runCurrent()
        assertTrue(bridge.warnsOnLeave)
        controller.cancelMerge()
        runCurrent()
        assertFalse(bridge.warnsOnLeave)
    }

    @Test
    fun aPageLoadedAgainAfterAPasswordChangeOpensSettingsWhicheverArrivesFirst() = runTest {
        val controller = openTree()
        for (outcomeFirst in listOf(true, false)) {
            session.state.value = AuthState.Starting
            runCurrent()
            assertFalse(controller.state.value.settingsOpen)
            if (outcomeFirst) session.ended(AccountAction.CHANGE_PASSWORD, AccountActionOutcome.CHANGED)
            runCurrent()
            session.state.value = AuthState.SignedIn("user-1")
            runCurrent()
            if (!outcomeFirst) session.ended(AccountAction.CHANGE_PASSWORD, AccountActionOutcome.CHANGED)
            runCurrent()
            assertTrue(controller.state.value.settingsOpen, "$outcomeFirst")
            assertEquals(AccountMessage.PASSWORD_CHANGED, controller.state.value.accountMessage)
            assertEquals(Route.Tree(TREE_ID), controller.state.value.route)
        }
    }

    @Test
    fun aPasswordChangeThatCannotStartSaysSoAndOneCalledOffDoesNotOpen() = runTest {
        val controller = openTree()
        controller.openSettings()
        session.passwordStarts = false
        controller.openAccountAction(AccountAction.CHANGE_PASSWORD)
        runCurrent()
        assertEquals(AccountMessage.FAILED, controller.state.value.accountMessage)

        // Again: one at a time, and not after Settings was left.
        session.passwordStarts = true
        val gate = CompletableDeferred<Unit>().also { session.passwordGate = it }
        controller.openAccountAction(AccountAction.CHANGE_PASSWORD)
        controller.openAccountAction(AccountAction.CHANGE_PASSWORD)
        runCurrent()
        assertTrue(controller.state.value.accountActionStarting != null)
        assertNull(controller.state.value.accountMessage, "the earlier error goes")
        controller.closeSettings()
        gate.complete(Unit)
        runCurrent()
        assertTrue(session.passwordRoutes.isEmpty())
        assertFalse(controller.state.value.accountActionStarting != null)
        controller.openSettings()
        controller.openAccountAction(AccountAction.CHANGE_PASSWORD)
        runCurrent()
        assertEquals(1, session.passwordRoutes.size)
    }

    /** PR #107 review: Settings opened again is not the one that asked. */
    @Test
    fun aPasswordChangeCalledOffStaysSoWhenSettingsOpensAgain() = runTest {
        val leaving = listOf<(FamilyTreeController) -> Unit>(
            { it.closeSettings() },
            { it.openTreeList() },
            { bridge.changeHash(Route.Trees.toFragment()) },
        )
        for ((index, leave) in leaving.withIndex()) for (starts in listOf(true, false)) {
            val controller = openTree()
            session.passwordRoutes.clear()
            session.passwordStarts = starts
            val first = CompletableDeferred<Unit>().also { session.passwordGate = it }
            controller.openSettings()
            controller.openAccountAction(AccountAction.CHANGE_PASSWORD)
            runCurrent()
            leave(controller)
            runCurrent()
            controller.openSettings()
            assertFalse(controller.state.value.accountActionStarting != null, "case $index")
            // Asked again while the first is still waiting: only the new one counts.
            val second = CompletableDeferred<Unit>().also { session.passwordGate = it }
            controller.openAccountAction(AccountAction.CHANGE_PASSWORD)
            runCurrent()
            first.complete(Unit)
            runCurrent()
            assertTrue(session.passwordRoutes.isEmpty(), "case $index")
            assertTrue(controller.state.value.accountActionStarting != null)
            assertNull(controller.state.value.accountMessage, "nor is its error the new one's")
            second.complete(Unit)
            runCurrent()
            assertEquals(if (starts) listOf(controller.state.value.route.toFragment()) else emptyList(), session.passwordRoutes)
            assertEquals(if (starts) null else AccountMessage.FAILED, controller.state.value.accountMessage)
            assertFalse(controller.state.value.accountActionStarting != null)
        }
    }

    @Test
    fun aPasswordChangeEndingAfterSignOutShowsNothing() = runTest {
        val controller = openTree()
        controller.openSettings()
        controller.openAccountAction(AccountAction.CHANGE_PASSWORD)
        runCurrent()
        controller.signOut()
        runCurrent()
        session.ended(AccountAction.CHANGE_PASSWORD, AccountActionOutcome.CHANGED)
        runCurrent()
        assertIs<AuthState.SignedOut>(controller.state.value.auth)
        assertFalse(controller.state.value.settingsOpen)
        assertNull(controller.state.value.accountMessage)
    }

    // --- FT-161: editing the account's name and email ---------------------------------------

    private fun FamilyTreeController.details() = state.value.account.valueOrNull?.let { it.displayName to it.email }

    @Test
    fun aProfileEditShowsTheNewDetailsAndKeepsThePageAndItsDraft() = runTest {
        val controller = openTreeInBrowser()
        controller.openRelationshipEditor(EditorStart.Shortcut("mum", RelationshipKind.PARTNERS))
        controller.edit(EditorAction.SetType(UnionType.MARRIED))
        controller.openSettings()
        runCurrent()
        val before = controller.state.value
        controller.openAccountAction(AccountAction.EDIT_PROFILE)
        runCurrent()
        assertEquals(listOf(treeFragment), session.passwordRoutes)

        api.account = api.account.copy(displayName = "New Name", email = "new@example.com", emailVerified = false)
        session.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CHANGED)
        runCurrent()
        assertEquals("New Name" to "new@example.com", controller.details())
        assertEquals(before.copy(account = Loadable.Ready(api.account), accountMessage = AccountMessage.PROFILE_CONFIRMED), controller.state.value)
        assertEquals(0, session.renewals, "the sign-in it came back with is new already")
    }

    @Test
    fun aProfileEditThatCannotBeReadAgainSaysSoUntilItIsWithoutSendingItAgain() = runTest {
        val controller = openTree()
        val old = controller.details()
        controller.openSettings()
        api.account = api.account.copy(displayName = "New Name")
        // Unconfirmed, and Keycloak out of reach; then the server.
        session.renews = false
        session.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.UNCONFIRMED)
        runCurrent()
        assertEquals(AccountMessage.PROFILE_UNCONFIRMED, controller.state.value.accountMessage)
        assertEquals(old, controller.details(), "what is shown stays")
        session.renews = true
        api.meFailure = ApiFailure.UNAVAILABLE
        controller.confirmProfile()
        runCurrent()
        assertEquals(AccountMessage.PROFILE_UNCONFIRMED, controller.state.value.accountMessage)

        // It is still so when Settings opens again, and Try again only reads.
        controller.closeSettings()
        controller.openSettings()
        assertEquals(AccountMessage.PROFILE_UNCONFIRMED, controller.state.value.accountMessage)
        api.meFailure = null
        controller.refresh()
        runCurrent()
        assertEquals(AccountMessage.PROFILE_CONFIRMED, controller.state.value.accountMessage)
        assertEquals("New Name", controller.details()?.first)
        assertEquals(3, session.renewals)
        assertTrue(session.passwordRoutes.isEmpty(), "Keycloak's page never opened again")
        controller.closeSettings()
        assertNull(controller.state.value.accountMessage)
    }

    @Test
    fun aCancelledProfileEditSaysNothingButShowsWhatWasSavedByThen() = runTest {
        val controller = openTree()
        controller.openSettings()
        api.account = api.account.copy(displayName = "Saved Before Leaving")
        session.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CANCELLED)
        runCurrent()
        assertNull(controller.state.value.accountMessage)
        assertEquals("Saved Before Leaving", controller.details()?.first)
        // Out of reach: nothing changes, and nothing is said.
        session.renews = false
        session.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CANCELLED)
        runCurrent()
        assertNull(controller.state.value.accountMessage)
    }

    /** PR #109 review: another session's token of the same second got there first with the former details. */
    @Test
    fun detailsOtherThanTheSignInsAreReadOnceMoreWithALaterTokenBeforeTheyCount() = runTest {
        val controller = openTree()
        controller.openSettings()
        val former = api.account.copy(matchesSignIn = false)
        api.account = former
        session.onRenew = { api.account = former.copy(displayName = "New Name", matchesSignIn = true) }
        session.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CHANGED)
        runCurrent()
        assertEquals(AccountMessage.PROFILE_CHECKING, controller.state.value.accountMessage)
        assertEquals(0, session.renewals, "not within the same second")
        advanceTimeBy(1001)
        runCurrent()
        assertEquals(1, session.renewals)
        assertEquals(AccountMessage.PROFILE_CONFIRMED, controller.state.value.accountMessage)
        assertEquals("New Name", controller.details()?.first)

        // Still not the sign-in's: said so, with a retry that settles it.
        api.account = former
        session.onRenew = {}
        session.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CHANGED)
        advanceTimeBy(1001)
        runCurrent()
        assertEquals(AccountMessage.PROFILE_UNCONFIRMED, controller.state.value.accountMessage)
        assertEquals(2, session.renewals)
        api.account = former.copy(displayName = "New Name", matchesSignIn = true)
        controller.confirmProfile()
        runCurrent()
        assertEquals(AccountMessage.PROFILE_CONFIRMED, controller.state.value.accountMessage)
    }

    /** PR #109 review: a server from before FT-161 keeps the former name and doesn't say whose details they are. */
    @Test
    fun anAnswerThatDoesNotSayItMatchesTheSignInConfirmsNothing() = runTest {
        val controller = openTree()
        controller.openSettings()
        api.account = api.account.copy(matchesSignIn = null)
        session.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CHANGED)
        runCurrent()
        assertEquals(AccountMessage.PROFILE_UNCONFIRMED, controller.state.value.accountMessage)
        api.account = api.account.copy(displayName = "New Name", matchesSignIn = true)
        controller.confirmProfile()
        runCurrent()
        assertEquals(AccountMessage.PROFILE_CONFIRMED, controller.state.value.accountMessage)
        assertEquals("New Name", controller.details()?.first)
        assertTrue(session.passwordRoutes.isEmpty(), "only read again")
    }

    @Test
    fun aDateFormatAnswerBeforeTheReadOfAnEditKeepsBoth() = runTest {
        val controller = openTree()
        controller.openSettings()
        val format = CompletableDeferred<Unit>().also { api.dateFormatGate = it }
        controller.setDateFormat(DateFormat.MONTH_NAME)
        runCurrent()
        api.account = api.account.copy(displayName = "New Name")
        val read = CompletableDeferred<Unit>().also { api.meGate = it }
        session.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CHANGED)
        runCurrent()
        format.complete(Unit)
        runCurrent()
        read.complete(Unit)
        runCurrent()
        val shown = controller.state.value.account.valueOrNull
        assertEquals("New Name" to "MONTH_NAME", shown?.displayName to shown?.dateFormat)
    }

    @Test
    fun aCheckForAnEarlierEditDoesNotConfirmALaterOne() = runTest {
        val controller = openTree()
        controller.openSettings()
        val first = CompletableDeferred<Unit>().also { api.meGate = it }
        session.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CHANGED)
        runCurrent()
        val second = CompletableDeferred<Unit>().also { api.meGate = it }
        api.account = api.account.copy(displayName = "Second")
        session.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CHANGED)
        runCurrent()
        first.complete(Unit)
        runCurrent()
        assertEquals(AccountMessage.PROFILE_CHECKING, controller.state.value.accountMessage)
        second.complete(Unit)
        runCurrent()
        assertEquals(AccountMessage.PROFILE_CONFIRMED, controller.state.value.accountMessage)
        assertEquals("Second", controller.details()?.first)
    }

    @Test
    fun aLateAnswerNeverBringsFormerDetailsBack() = runTest {
        val controller = openTree()
        controller.openSettings()
        // An account read and a date format change on their way since before the edit.
        val read = CompletableDeferred<Unit>().also { api.meGate = it }
        controller.refresh()
        val format = CompletableDeferred<Unit>().also { api.dateFormatGate = it }
        controller.setDateFormat(DateFormat.MONTH_NAME)
        runCurrent()
        api.meGate = null
        api.account = api.account.copy(displayName = "New Name", email = "new@example.com")
        session.ended(AccountAction.EDIT_PROFILE, AccountActionOutcome.CHANGED)
        runCurrent()
        assertEquals("New Name" to "new@example.com", controller.details())

        read.complete(Unit)
        runCurrent()
        assertEquals("New Name" to "new@example.com", controller.details())
        format.complete(Unit)
        runCurrent()
        assertEquals("New Name" to "new@example.com", controller.details())
        assertEquals("MONTH_NAME", controller.state.value.account.valueOrNull?.dateFormat)
        assertFalse(controller.state.value.dateFormatSaving)
    }

    // --- FT-134: failures recovered where they happen -------------------------------------

    @Test
    fun aPersonWithAnUnreachablePhotoOpensAsReliablyAsOneWithout() = runTest {
        // The reported defect: the same pages failed every time, others never. Only a person with
        // a photo fetches from photo storage; that failure belongs to the photo, not the page.
        api.replacePerson(personOf("kid").copy(profileMediaId = "m9"))
        repeat(4) { transfer.downloadFailures += ApiFailure.UNAVAILABLE } // the first opening and three more
        val controller = openPersonPage("kid")
        repeat(3) {
            controller.navigate(Route.Person(TREE_ID, "kid"))
            runCurrent()
            val page = controller.state.value.personScreen!!
            assertIs<Loadable.Ready<*>>(page.person, "the person with the photo")
            assertIs<Loadable.Ready<*>>(page.graph)
            assertIs<Loadable.Ready<*>>(page.events)
            assertEquals(Loadable.Failed(ApiFailure.UNAVAILABLE), controller.state.value.photos[PhotoKey(TREE_ID, "m9")])

            controller.navigate(Route.Person(TREE_ID, "mum"))
            runCurrent()
            assertIs<Loadable.Ready<*>>(controller.state.value.personScreen!!.person, "the control person, without a photo")
        }
        assertFalse(controller.state.value.unexpectedFailure)

        // Photo storage reachable again: Try again fetches the photo, with no reload of the tab.
        controller.navigate(Route.Person(TREE_ID, "kid"))
        runCurrent()
        controller.retry()
        runCurrent()
        assertIs<Loadable.Ready<*>>(controller.state.value.photos[PhotoKey(TREE_ID, "m9")])
    }

    @Test
    fun aReadFailingOutsideTheApiContractIsThatSectionsFailureNotACrash() = runTest {
        api.eventErrors += IllegalStateException("internal detail at https://internal.example/sql?select")
        val controller = openPersonPage()
        val page = controller.state.value.personScreen!!
        assertEquals(Loadable.Failed(ApiFailure.SERVER), page.events)
        assertIs<Loadable.Ready<*>>(page.person, "the rest of the page is shown")
        assertFalse(controller.state.value.unexpectedFailure)
        controller.retry()
        runCurrent()
        assertIs<Loadable.Ready<*>>(controller.state.value.personScreen!!.events, "Try again reads it again")
    }

    @Test
    fun aWriteFailingOutsideTheApiContractStaysUsableAndIsNeverResent() = runTest {
        // PR #49 review: the failure belongs to the write. Its busy state clears, it says so in
        // place, and the user can keep it or try again; nothing is sent again by itself.
        api.graph = graphOf(listOf("mum", "dad", "kid"), unionOf("u1", "mum", "dad", "kid"))
        api.removalErrors += Error("Fail to fetch")
        val controller = openTree()
        controller.selectFamily(CanvasTarget.Family("u1"))
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        controller.confirmRemoval()
        runCurrent()
        val failed = controller.removal()!!
        assertFalse(failed.sending, "no longer waiting")
        assertEquals(RemovalError.SERVER, failed.error)
        assertTrue(failed.canConfirm)
        assertFalse(controller.state.value.unexpectedFailure, "handled where it happened")
        assertEquals(1, api.calls.count { it.startsWith("deleteChild") }, "not resent")

        controller.cancelRemoval()
        assertNull(controller.removal(), "Keep it closes the confirmation")
        controller.askRemoval(RemovalTarget.Child("u1", "kid"))
        controller.confirmRemoval()
        runCurrent()
        assertNull(controller.removal(), "trying again, when the user chooses, removes the child")
        assertTrue(controller.graphNow().unions.single().children.isEmpty())
    }

    @Test
    fun aRelationshipSaveFailingOutsideTheContractKeepsTheDraftAndItsRequestId() = runTest {
        api.withChildErrors += IllegalStateException("internal detail")
        val controller = openTree()
        childOfMum(controller)
        controller.saveRelationship()
        runCurrent()
        val draft = controller.state.value.editor!!
        assertFalse(draft.saving)
        assertEquals(EditorError.SERVER, draft.error)
        val firstId = draft.sent!!.requestId
        controller.saveRelationship()
        runCurrent()
        assertNull(controller.state.value.editor, "saved on the user's own second Save")
        assertEquals(listOf(firstId, firstId), api.withChildRequests.map { it.requestId }, "the same request ID, so a save that did arrive isn't made twice")
    }

    @Test
    fun theLastResortShowsTheStandardMessageUntilTriedAgainOrSignedOut() = runTest {
        val controller = openTree()
        // Every operation handles its own failures; this is for one that doesn't (a bug).
        controller.lastResort.handleException(kotlin.coroutines.EmptyCoroutineContext, Error("unhandled"))
        assertTrue(controller.state.value.unexpectedFailure)
        assertNotNull(controller.state.value.treeScreen, "the screen stays")
        val reads = api.calls.count { it.startsWith("graph") }
        controller.recoverFromUnexpectedFailure()
        runCurrent()
        assertFalse(controller.state.value.unexpectedFailure)
        assertTrue(api.calls.count { it.startsWith("graph") } > reads, "what is shown is read again")

        controller.lastResort.handleException(kotlin.coroutines.EmptyCoroutineContext, Error("unhandled"))
        controller.signOut()
        assertFalse(controller.state.value.unexpectedFailure, "it goes with the session")
    }

    @Test
    fun backHasSomethingToDoOnlyWhileSomethingIsOpen() = runTest {
        // FT-117: the apps take Back only then, leaving predictive back-to-home to the system.
        val controller = openTree()
        assertFalse(controller.hasOpenLayer())
        controller.selectPerson("kid")
        assertTrue(controller.hasOpenLayer())
        controller.openRelationshipEditor(EditorStart.Shortcut("kid", RelationshipKind.PARTNERS))
        assertTrue(controller.hasOpenLayer())
        assertTrue(controller.closeTopPane())
        assertTrue(controller.hasOpenLayer(), "the person is still selected")
        assertTrue(controller.closeTopPane())
        assertFalse(controller.hasOpenLayer())
        assertFalse(controller.closeTopPane())
    }

    @Test
    fun theAppsKeepTheirOwnBackAndAddNoEntries() = runTest {
        val controller = openTree()
        controller.selectPerson("kid")
        runCurrent()
        assertEquals("http://localhost:3000/#$treeFragment", bridge.url)
        assertTrue(controller.closeTopPane())
        assertNull(controller.state.value.treeScreen?.selectedPersonId)
    }

    // --- FT-151: the canvas goes to the chosen person ------------------------------------

    private fun FamilyTreeController.move() = state.value.treeScreen?.move

    private fun FamilyTreeController.takeMove(): Pair<String, CanvasMove.Kind>? =
        move()?.let { canvasMoved(it.id); it.personId to it.kind }

    @Test
    fun centeringMakesThePersonTheRootAndAsksTheCanvasEachTime() = runTest {
        val controller = openTree()
        assertNull(controller.move(), "a link without a root person moves nothing")

        controller.centerOn("kid")
        val first = controller.move()!!
        assertEquals("kid" to CanvasMove.Kind.CENTER, first.personId to first.kind)
        assertEquals("kid", controller.state.value.treeScreen?.rootPersonId)
        controller.canvasMoved(first.id)
        assertNull(controller.move())

        // Again, although the root person hasn't changed; the earlier move's late answer doesn't end it.
        controller.centerOn("kid")
        assertNotEquals(first.id, controller.move()?.id)
        controller.canvasMoved(first.id)
        assertEquals("kid" to CanvasMove.Kind.CENTER, controller.takeMove())
    }

    @Test
    fun sideOfAParentCentersThatParentNotTheSelectedPerson() = runTest {
        api.sideIds["dad"] = listOf("dad", "kid", "mum")
        val controller = openTree()
        controller.selectPerson("kid")
        controller.showSideOf("dad")
        assertEquals("dad" to CanvasMove.Kind.CENTER, controller.takeMove())
    }

    @Test
    fun aLinkThatNamesARootPersonCentersThemAlsoWithinTheOpenTree() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?root=kid"
        val controller = controller()
        signIn()
        assertEquals("kid" to CanvasMove.Kind.CENTER, controller.takeMove())

        bridge.changeHash("/trees/$TREE_ID?root=mum")
        runCurrent()
        assertEquals("mum" to CanvasMove.Kind.CENTER, controller.move()?.let { it.personId to it.kind })
        bridge.changeHash("/trees/$TREE_ID")
        runCurrent()
        assertNull(controller.move(), "an address without a root person drops what was still waiting")
    }

    @Test
    fun showInTreeCentersThePersonAndBackToTreeOnlyBringsThemIntoView() = runTest {
        val controller = openTree()
        controller.navigate(Route.Person(TREE_ID, "kid"))
        runCurrent()
        controller.showInTree()
        assertEquals("kid" to CanvasMove.Kind.CENTER, controller.takeMove())

        controller.navigate(Route.Person(TREE_ID, "mum"))
        runCurrent()
        controller.backToTree()
        assertEquals("mum" to CanvasMove.Kind.REVEAL, controller.takeMove())
        assertEquals("kid", controller.state.value.treeScreen?.rootPersonId)

        // The browser's own Back to the same view leaves the canvas where it was.
        controller.navigate(Route.Person(TREE_ID, "mum"))
        runCurrent()
        bridge.changeHash("/trees/$TREE_ID?root=kid")
        runCurrent()
        assertNull(controller.move())
    }

    @Test
    fun backToATreeNeverOpenedCentersThePerson() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID/people/kid"
        val controller = controller()
        signIn()
        controller.backToTree()
        assertEquals("kid" to CanvasMove.Kind.CENTER, controller.takeMove())
    }

    @Test
    fun aRelativeFromTheListsIsBroughtIntoViewButATappedCardMovesNothing() = runTest {
        val controller = openTree()
        controller.selectPerson("kid")
        assertNull(controller.move())
        controller.selectRelative("mum")
        assertEquals("mum", controller.state.value.treeScreen?.selectedPersonId)
        assertEquals("mum" to CanvasMove.Kind.REVEAL, controller.takeMove())

        // While picking on the tree the list fills the draft's choice instead.
        controller.openRelationshipEditor(EditorStart.Connect("mum"))
        controller.editRelationship(EditorAction.OpenPickOnTree(PersonSlot.SECOND))
        controller.selectRelative("kid")
        assertEquals("kid", controller.state.value.editor?.second)
        assertNull(controller.move())
    }

    @Test
    fun aWaitingRevealEndsWithItsViewRootOrSelection() = runTest {
        // PR #97 review: the branch failed, so no canvas carried it out.
        val leave = mapOf<String, FamilyTreeController.() -> Unit>(
            "another view" to { showView(TreeViewKind.FULL) },
            "a link without a root" to { bridge.changeHash("/trees/$TREE_ID?view=ancestors") },
            "deselected" to { selectPerson(null) },
            "a card tapped" to { selectPerson("dad") },
        )
        for ((name, action) in leave) {
            val controller = openTree()
            controller.centerOn("kid")
            controller.showView(TreeViewKind.ANCESTORS)
            controller.takeMove()
            controller.selectRelative("mum")
            controller.retry()
            runCurrent()
            assertEquals("mum" to CanvasMove.Kind.REVEAL, controller.move()?.let { it.personId to it.kind }, "$name: the same view tried again still waits")
            controller.action()
            runCurrent()
            assertNull(controller.move(), name)
            bridge.changeHash("/trees/$TREE_ID")
            runCurrent()
        }
    }

    @Test
    fun aWaitingCenteringStaysWithItsRootAcrossViews() = runTest {
        val controller = openTree()
        controller.centerOn("kid")
        controller.showView(TreeViewKind.ANCESTORS)
        controller.selectPerson("mum")
        assertEquals("kid" to CanvasMove.Kind.CENTER, controller.move()?.let { it.personId to it.kind })
        controller.centerOn("mum")
        assertEquals("mum" to CanvasMove.Kind.CENTER, controller.takeMove())
    }

    // --- FT-153: finding a person by name ------------------------------------------------

    private fun FamilyTreeController.tree() = state.value.treeScreen!!

    @Test
    fun findingSomeoneSelectsAndCentersThemWithTheSameViewAndRootAndNoRequest() = runTest {
        val controller = openTree()
        controller.centerOn("mum")
        controller.takeMove()
        controller.hideSidebar()
        val calls = api.calls.toList()

        controller.openFinder()
        controller.setFinderQuery("ki")
        assertEquals("ki", controller.tree().finder)
        controller.findPerson("kid")
        runCurrent()

        val screen = controller.tree()
        assertEquals("kid", screen.selectedPersonId)
        assertEquals("kid" to CanvasMove.Kind.FIND, screen.move?.let { it.personId to it.kind })
        assertEquals(TreeViewKind.FULL to "mum", screen.view to screen.rootPersonId)
        assertNull(screen.finder)
        assertFalse(screen.sidebarCollapsed, "FT-143: a selection shows the panel")
        assertEquals(calls, api.calls.toList(), "the names are already here")

        controller.canvasMoved(screen.move!!.id, MoveEnd.ARRIVED)
        assertNull(controller.tree().outsideView)
    }

    @Test
    fun someoneOutsideTheViewIsSaidAndOnlyShownWhenAsked() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=ancestors&root=mum"
        val controller = controller()
        signIn()
        controller.takeMove()

        controller.openFinder()
        controller.findPerson("kid")
        assertNull(controller.tree().outsideView, "only the drawn view can tell")
        controller.canvasMoved(controller.move()!!.id, MoveEnd.NOT_DRAWN)

        assertEquals("kid", controller.tree().outsideView)
        assertEquals("kid", controller.tree().selectedPersonId)
        assertEquals(Route.Tree(TREE_ID, TreeViewKind.ANCESTORS, "mum"), controller.state.value.route)

        controller.showFoundInWholeTree()
        runCurrent()
        assertEquals(Route.Tree(TREE_ID, TreeViewKind.FULL, "mum"), controller.state.value.route)
        assertNull(controller.tree().outsideView)
        assertEquals("kid", controller.tree().selectedPersonId)
        assertEquals("kid" to CanvasMove.Kind.FIND, controller.takeMove())
    }

    @Test
    fun aBranchViewWithoutItsPersonDrawsNobodySoItSaysSoAtOnce() = runTest {
        bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=ancestors"
        val controller = controller()
        signIn()
        controller.openFinder()
        controller.findPerson("kid")
        assertEquals("kid", controller.tree().outsideView)
        assertNull(controller.move())
    }

    @Test
    fun theOutsideMessageEndsWithTheSelectionTheViewOrOnDismiss() = runTest {
        val ends = mapOf<String, (FamilyTreeController) -> Unit>(
            "another person" to { it.selectPerson("dad") },
            "deselected" to { it.selectPerson(null) },
            "another view" to { it.showView(TreeViewKind.FULL) },
            "another root" to { it.centerOn("dad") },
            "dismissed" to { it.dismissOutsideView() },
        )
        for ((name, end) in ends) {
            bridge.url = "http://localhost:3000/#/trees/$TREE_ID?view=ancestors&root=mum"
            val controller = controller()
            signIn()
            controller.openFinder()
            controller.findPerson("kid")
            controller.canvasMoved(controller.move()!!.id, MoveEnd.NOT_DRAWN)
            assertEquals("kid", controller.tree().outsideView, name)
            end(controller)
            runCurrent()
            assertNull(controller.tree().outsideView, name)
        }
    }

    @Test
    fun onlyAFindSaysThatSomeoneIsOutsideTheView() = runTest {
        val controller = openTree()
        controller.centerOn("kid")
        controller.canvasMoved(controller.move()!!.id, MoveEnd.NOT_DRAWN)
        assertNull(controller.tree().outsideView)

        controller.openFinder()
        controller.findPerson("kid")
        controller.canvasMoved(controller.move()!!.id, MoveEnd.STOPPED)
        assertNull(controller.tree().outsideView, "the user moved the tree on the way")
    }

    @Test
    fun aHiddenOrUnknownPersonIsNeverFound() = runTest {
        api.graph = api.graph.copy(people = api.graph.people + placeholder("secret"))
        val controller = openTree()
        controller.openFinder()
        for (id in listOf("secret", "nobody")) {
            controller.findPerson(id)
            assertNull(controller.tree().selectedPersonId, id)
            assertNull(controller.move(), id)
        }
    }

    @Test
    fun findingKeepsAnUnsavedDraftAlsoHiddenOrWaitingForAPick() = runTest {
        val controller = openTree()
        controller.openRelationshipEditor(EditorStart.Connect("mum"))
        controller.edit(EditorAction.ChooseKind(RelationshipKind.CHILD))
        controller.hideSidebar()
        val draft = controller.state.value.editor!!

        controller.openFinder()
        assertEquals(draft, controller.state.value.editor)
        assertTrue(controller.closeTopPane())
        assertNull(controller.tree().finder, "Back closes the search, not the draft")
        assertEquals(draft, controller.state.value.editor)

        controller.openFinder()
        controller.findPerson("kid")
        assertEquals(draft, controller.state.value.editor)
        assertEquals("kid", controller.tree().selectedPersonId)

        // While picking on the tree, finding shows the person's card; it doesn't pick them.
        controller.edit(EditorAction.OpenPickOnTree(PersonSlot.SECOND))
        val picking = controller.state.value.editor!!
        controller.openFinder()
        controller.findPerson("dad")
        assertEquals(picking, controller.state.value.editor)
        assertEquals("kid", controller.tree().selectedPersonId)
        assertEquals("dad" to CanvasMove.Kind.FIND, controller.takeMove())
    }

    @Test
    fun browserBackClosesTheSearchBeforeTheSelection() = runTest {
        val controller = openTreeInBrowser()
        controller.selectPerson("mum")
        controller.openFinder()
        runCurrent()
        bridge.back()
        runCurrent()
        assertNull(controller.tree().finder)
        assertEquals("mum", controller.tree().selectedPersonId)
        bridge.back()
        runCurrent()
        assertNull(controller.tree().selectedPersonId)
        assertEquals(Route.Tree(TREE_ID), controller.state.value.route)
    }

    @Test
    fun theSearchClosesWithItsPageOrAnotherFlow() = runTest {
        val controller = openTree()
        val flows = mapOf<String, () -> Unit>(
            "another view" to { controller.showView(TreeViewKind.BLOODLINE) },
            "the activity" to { controller.openActivity() },
            "the editor" to { controller.openRelationshipEditor(EditorStart.Connect("kid")) },
            "a person page" to { controller.navigate(Route.Person(TREE_ID, "kid")) },
        )
        for ((name, open) in flows) {
            controller.openFinder()
            assertEquals("", controller.tree().finder, name)
            open()
            runCurrent()
            assertNull(controller.tree().finder, name)
            controller.closeActivity()
        }
    }
}

private fun birthOf(personId: String) = eventOf("e-$personId", personId, "BIRTH", "1990", "1990-01-01")

/** FT-016: an activity entry about person `kid` that the server marked [revert]. */
private fun activityEntry(id: String, revert: String = "AVAILABLE") = ActivityEntryDto(
    id = id,
    treeId = TREE_ID,
    at = "2026-12-01T10:00:00Z",
    actorAccountId = "owner",
    actorName = "Owner",
    entityType = "Person",
    entityId = "kid",
    action = "UPDATE",
    revert = revert,
)

/** A sent link's relationships in call logs: one name when every entry shares it, "NONE" when none is recorded. */
private fun relationText(parents: List<ParentRelationDto>): String = when {
    parents.isEmpty() -> "NONE"
    parents.map { it.relation }.toSet().size == 1 -> parents.first().relation
    else -> parents.joinToString(",") { "${it.parentId}=${it.relation}" }
}
