package com.moxietech.family_tree.client

import com.moxietech.family_tree.api.CreateMediaUploadRequest
import com.moxietech.family_tree.api.MergePeopleRequest
import com.moxietech.family_tree.api.PresignedUploadDto
import com.moxietech.family_tree.api.SetProfilePhotoRequest
import com.moxietech.family_tree.auth.AccessTokenSource
import com.moxietech.family_tree.auth.TokenResult
import com.moxietech.family_tree.domain.CitationTarget
import com.moxietech.family_tree.domain.EventId
import com.moxietech.family_tree.domain.PersonId
import com.moxietech.family_tree.domain.UnionId
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HttpFamilyTreeApiTest {

    private class Tokens(var current: String = "token-1", var refreshTo: TokenResult = TokenResult.Token("token-2", 1)) :
        AccessTokenSource {
        var ended = false
        val rejected = mutableListOf<String>()

        override suspend fun accessToken(): TokenResult = TokenResult.Token(current, 1)

        override suspend fun onRejected(rejected: TokenResult.Token): TokenResult {
            this.rejected += rejected.value
            return refreshTo.also { if (it is TokenResult.Token) current = it.value }
        }

        override fun endSession(rejected: TokenResult.Token) {
            ended = true
        }
    }

    private val seen = mutableListOf<Pair<String, String?>>()
    private val sent = mutableListOf<Pair<HttpMethod, String?>>()

    private fun api(tokens: AccessTokenSource, vararg replies: Pair<HttpStatusCode, String>): HttpFamilyTreeApi {
        val queue = ArrayDeque(replies.toList())
        val client = HttpClient(
            MockEngine { request ->
                seen += request.url.toString() to request.headers[HttpHeaders.Authorization]
                sent += request.method to (request.body as? TextContent)?.text
                val (status, body) = queue.removeFirst()
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            },
        )
        return HttpFamilyTreeApi(client, "http://localhost:3000", tokens)
    }

    @Test
    fun sendsTheBearerTokenToTheSameOriginApi() = runTest {
        val api = api(Tokens(), HttpStatusCode.OK to """[{"id":"t1","name":"Tree","ownerAccountId":"a","version":0}]""")

        val trees = api.trees()

        assertEquals("t1", trees.single().id)
        assertEquals("http://localhost:3000/api/v1/trees" to "Bearer token-1", seen.single())
    }

    @Test
    fun anInvitationIsRedeemedInItsTreeWithTheTokenOnlyInTheBody() = runTest {
        val token = "abcDEF0123456789_-abcDEF0123456789_-abcDEF0"
        val api = api(
            Tokens(),
            HttpStatusCode.OK to """{"member":{"treeId":"t1","accountId":"a","displayName":"Dev","status":"ACTIVE","version":1},"grants":[]}""",
        )

        assertEquals("ACTIVE", api.redeemInvitation("t1", token).member.status)
        assertEquals("http://localhost:3000/api/v1/trees/t1/invitations/redeem", seen.single().first)
        assertEquals(HttpMethod.Post to """{"token":"$token"}""", sent.single())
    }

    @Test
    fun aQueuedUnionOrChildLinkIsAProposalNotARecord() = runTest {
        val union = """{"id":"u1","treeId":"t1","partner1Id":"a","partner2Id":"b","type":"MARRIED","startDate":null,"endDate":null,"children":[],"version":1}"""
        val proposal = """{"id":"p1","treeId":"t1","operation":"ADD_CHILD","targetId":"u1","status":"PENDING","reason":"WIDENS_REACH",""" +
            """"proposerAccountId":"me","createdAt":"2026-11-18T00:00:00Z","fields":[{"field":"RECORD","proposed":{"childId":"c","relation":"BIRTH"}}],""" +
            """"canWithdraw":true,"version":1,"futureField":true}"""
        val api = api(Tokens(), HttpStatusCode.Created to union, HttpStatusCode.Accepted to proposal)

        val created = api.createUnion("t1", com.moxietech.family_tree.api.CreateUnionRequest("a", "b", "MARRIED"))
        assertEquals("u1", (created as WriteResult.Applied).value.id)
        val queued = api.addChild("t1", "u1", com.moxietech.family_tree.api.AddUnionChildRequest("c", listOf(com.moxietech.family_tree.api.ParentRelationDto("a", "BIRTH"))))
        assertEquals("p1", (queued as WriteResult.Queued).proposal.id)
        assertEquals("http://localhost:3000/api/v1/trees/t1/unions/u1/children", seen.last().first)
    }

    @Test
    fun theOneStepSavePostsToItsRouteIsQueuedAsOneAndErrorsKeepOnlyTheirCode() = runTest {
        val union = """{"id":"u1","treeId":"t1","partner1Id":"a","partner2Id":null,"type":"UNKNOWN","startDate":null,"endDate":null,""" +
            """"children":[{"childId":"c","parents":[{"parentId":"a","relation":"BIRTH"}],"version":7}],"version":1}"""
        val proposal = """{"id":"p1","treeId":"t1","operation":"CREATE_UNION_WITH_CHILD","status":"PENDING","reason":"OUTSIDE_BRANCH",""" +
            """"proposerAccountId":"me","createdAt":"2026-12-13T00:00:00Z","fields":[],"version":1}"""
        val refused = """{"message":"Outside your branch","code":"RELATIONSHIP_CYCLE"}"""
        val api = api(
            Tokens(),
            HttpStatusCode.Created to union,
            HttpStatusCode.Accepted to proposal,
            HttpStatusCode.BadRequest to refused,
            HttpStatusCode.Conflict to "not json",
        )
        val request = com.moxietech.family_tree.api.CreateUnionWithChildRequest("a", null, "UNKNOWN", childId = "c", parents = listOf(com.moxietech.family_tree.api.ParentRelationDto("a", "BIRTH")), requestId = "r1")

        assertEquals("u1", (api.createUnionWithChild("t1", request) as WriteResult.Applied).value.id)
        assertEquals("http://localhost:3000/api/v1/trees/t1/unions/with-child", seen.last().first)
        assertTrue("\"requestId\":\"r1\"" in sent.last().second.orEmpty())

        // FT-122: both parts queued as one proposal.
        assertEquals("p1", (api.createUnionWithChild("t1", request) as WriteResult.Queued).proposal.id)
        val invalid = assertFailsWith<ApiException> { api.createUnionWithChild("t1", request) }
        assertEquals(ApiFailure.INVALID to "RELATIONSHIP_CYCLE", invalid.failure to invalid.code)
        // A body that isn't an error response still gives the failure, with no code.
        val conflict = assertFailsWith<ApiException> { api.createUnionWithChild("t1", request) }
        assertEquals(ApiFailure.CONFLICT to null, conflict.failure to conflict.code)
    }

    @Test
    fun capabilitiesAndProposalDecisionsUseTheTreeScopedRoutes() = runTest {
        val proposal = """{"id":"p1","treeId":"t1","operation":"UPDATE_PERSON","status":"APPLIED","reason":"OUTSIDE_BRANCH",""" +
            """"proposerAccountId":"me","createdAt":"2026-11-22T00:00:00Z","fields":[],"version":2}"""
        val api = api(
            Tokens(),
            HttpStatusCode.OK to """{"treeId":"t1","isOwner":false,"canEdit":true,"canWriteTreeWide":false,"canReview":true,"proposals":true}""",
            HttpStatusCode.OK to "[$proposal]",
            HttpStatusCode.OK to proposal,
            HttpStatusCode.OK to proposal,
            HttpStatusCode.OK to proposal,
        )

        assertTrue(api.capabilities("t1").canReview)
        assertEquals("p1", api.proposals("t1").single().id)
        api.approveProposal("t1", "p1", com.moxietech.family_tree.api.ApproveProposalRequest(1, listOf("GIVEN_NAMES")))
        api.rejectProposal("t1", "p1", 1)
        api.withdrawProposal("t1", "p1", 1)

        assertEquals(
            listOf(
                "http://localhost:3000/api/v1/trees/t1/capabilities",
                "http://localhost:3000/api/v1/trees/t1/proposals",
                "http://localhost:3000/api/v1/trees/t1/proposals/p1/approve",
                "http://localhost:3000/api/v1/trees/t1/proposals/p1/reject",
                "http://localhost:3000/api/v1/trees/t1/proposals/p1/withdraw",
            ),
            seen.map { it.first },
        )
        assertEquals("""{"version":1,"fields":["GIVEN_NAMES"]}""", sent[2].second)
        assertEquals("""{"version":1}""", sent[3].second)
    }

    @Test
    fun unauthorizedRetriesOnceWithARefreshedToken() = runTest {
        val tokens = Tokens()
        val api = api(
            tokens,
            HttpStatusCode.Unauthorized to "",
            HttpStatusCode.OK to """{"id":"a","email":"dev@example.com","displayName":"Dev","locale":"en"}""",
        )

        assertEquals("a", api.me().id)
        assertEquals(listOf("token-1"), tokens.rejected)
        assertEquals(listOf("Bearer token-1", "Bearer token-2"), seen.map { it.second })
    }

    @Test
    fun secondUnauthorizedEndsTheSession() = runTest {
        val tokens = Tokens()
        val api = api(tokens, HttpStatusCode.Unauthorized to "", HttpStatusCode.Unauthorized to "")

        val error = assertFailsWith<ApiException> { api.me() }
        assertEquals(ApiFailure.SESSION_EXPIRED, error.failure)
        assertTrue(tokens.ended)
    }

    @Test
    fun failedRefreshReportsAnExpiredSessionWithoutRetrying() = runTest {
        val tokens = Tokens(refreshTo = TokenResult.Expired)
        val api = api(tokens, HttpStatusCode.Unauthorized to "")

        assertEquals(ApiFailure.SESSION_EXPIRED, assertFailsWith<ApiException> { api.me() }.failure)
        assertEquals(1, seen.size)
    }

    @Test
    fun errorStatusesMapToFailureKindsWithoutServerText() = runTest {
        val cases = listOf(
            HttpStatusCode.BadRequest to ApiFailure.INVALID,
            HttpStatusCode.Forbidden to ApiFailure.FORBIDDEN,
            HttpStatusCode.NotFound to ApiFailure.NOT_FOUND,
            HttpStatusCode.Conflict to ApiFailure.CONFLICT,
            HttpStatusCode.InternalServerError to ApiFailure.SERVER,
            HttpStatusCode.ServiceUnavailable to ApiFailure.UNAVAILABLE,
        )
        for ((status, failure) in cases) {
            val api = api(Tokens(), status to """{"message":"Person 123 secret"}""")
            val error = assertFailsWith<ApiException> { api.graph("t1") }
            assertEquals(failure, error.failure)
            assertTrue("secret" !in (error.message ?: ""))
        }
    }

    @Test
    fun pathIdsFromTheUrlAreEncoded() = runTest {
        val api = api(Tokens(), HttpStatusCode.OK to "[]")

        api.ancestors("t1", "../me?x")

        assertEquals("http://localhost:3000/api/v1/trees/t1/people/..%2Fme%3Fx/ancestors", seen.single().first)
    }

    @Test
    fun theSideOfAnExplicitAnchorSendsPartnersAndAnOptionalDepth() = runTest {
        val person = """{"id":"p1","treeId":"t1","givenNames":"Ana","surnamePaternal":null,"surnameMaternal":null,"fullName":"Ana",""" +
            """"sex":"FEMALE","isLiving":false,"profileMediaId":null,"bio":null,"version":1}"""
        val api = api(Tokens(), HttpStatusCode.OK to "[$person]", HttpStatusCode.OK to "[]", HttpStatusCode.OK to "[]")

        assertEquals("p1", api.side("t1", "p1", includePartners = true).single().id)
        api.side("t1", "p1", depth = 2)
        api.side("t1", "../me?x", includePartners = true)

        assertEquals(
            listOf(
                "http://localhost:3000/api/v1/trees/t1/people/p1/side?partners=true",
                "http://localhost:3000/api/v1/trees/t1/people/p1/side?partners=false&depth=2",
                "http://localhost:3000/api/v1/trees/t1/people/..%2Fme%3Fx/side?partners=true",
            ),
            seen.map { it.first },
        )
        assertFailsWith<IllegalArgumentException> { api.side("t1", "p1", depth = 0) }
    }

    @Test
    fun activityPagesAndRevertsUseTheActivityRoutes() = runTest {
        val entry = """{"id":"e/1","treeId":"t1","at":"2026-12-01T10:00:00Z","actorAccountId":"a","actorName":"Owner",""" +
            """"entityType":"Person","entityId":"p1","action":"UPDATE","before":{"givenNames":"Ana"},"after":{"givenNames":"Eva"},""" +
            """"revert":"AVAILABLE","futureField":1}"""
        val api = api(
            Tokens(),
            HttpStatusCode.OK to """{"entries":[$entry],"nextBefore":"e/1"}""",
            HttpStatusCode.OK to """{"entries":[]}""",
            HttpStatusCode.OK to entry,
        )

        val page = api.activity("t1")
        assertEquals("e/1", page.nextBefore)
        assertEquals("Eva", page.entries.single().after?.get("givenNames")?.toString()?.trim('"'))
        assertNull(api.activity("t1", before = "e/1", limit = 20).nextBefore)
        assertEquals("e/1", api.revertActivity("t1", "e/1").id)

        assertEquals(
            listOf(
                "http://localhost:3000/api/v1/trees/t1/activity",
                "http://localhost:3000/api/v1/trees/t1/activity?before=e%2F1&limit=20",
                "http://localhost:3000/api/v1/trees/t1/activity/e%2F1/revert",
            ),
            seen.map { it.first },
        )
        assertEquals(listOf(HttpMethod.Get, HttpMethod.Get, HttpMethod.Post), sent.map { it.first })
        assertNull(sent[2].second)
        assertFailsWith<IllegalArgumentException> { api.activity("t1", limit = 0) }
    }

    @Test
    fun personEventsAreReadFromTheTimelineRoute() = runTest {
        val api = api(
            Tokens(),
            HttpStatusCode.OK to """[{"id":"e1","treeId":"t1","personId":"p/1","unionId":null,"type":"BIRTH",
                "date":{"displayText":"abt 1890","earliestIso":"1889-01-01","latestIso":"1891-12-31"},
                "place":{"id":"pl","name":"Toledo","hierarchy":null,"latitude":null,"longitude":null},
                "notes":null,"version":0,"futureField":true}]""",
        )

        val events = api.events("t1", "p/1")

        assertEquals("http://localhost:3000/api/v1/trees/t1/people/p%2F1/events", seen.single().first)
        // FT-140: an answer in the shape from before ISO dates (an offline copy) still decodes.
        assertEquals("abt 1890", events.single().date?.value)
        assertEquals("Toledo", events.single().place?.name)
    }

    @Test
    fun sourcesAndCitationsAreReadFromTheirRoutesWithEncodedIds() = runTest {
        val api = api(
            Tokens(),
            HttpStatusCode.OK to """[{"id":"s1","treeId":"t1","title":"Parish book","type":"CHURCH_RECORD","author":null,
                "publisher":null,"repository":null,"url":"https://example.org/x","date":null,"version":1,"futureField":0}]""",
            HttpStatusCode.OK to """[{"id":"c1","sourceId":"s1","targetType":"EVENT","targetId":"e/1","page":"p. 4",
                "confidence":3,"note":null,"mediaId":"m1","futureField":"x"}]""",
            HttpStatusCode.OK to "[]",
            HttpStatusCode.OK to "[]",
        )

        assertEquals("Parish book", api.sources("t1").single().title)
        val citation = api.citations("t1", CitationTarget.OnEvent(EventId("e/1"))).single()
        api.citations("t1", CitationTarget.OnPerson(PersonId("p?1")))
        api.citations("t1", CitationTarget.OnUnion(UnionId("u1")))

        assertEquals("m1", citation.mediaId)
        assertEquals(
            listOf(
                "http://localhost:3000/api/v1/trees/t1/sources",
                "http://localhost:3000/api/v1/trees/t1/events/e%2F1/citations",
                "http://localhost:3000/api/v1/trees/t1/people/p%3F1/citations",
                "http://localhost:3000/api/v1/trees/t1/unions/u1/citations",
            ),
            seen.map { it.first },
        )
        assertTrue(sent.all { it.first == HttpMethod.Get && it.second == null })
    }

    @Test
    fun mergePostsTheWholeDecisionAndReadsTheSurvivor() = runTest {
        val api = api(
            Tokens(),
            HttpStatusCode.OK to """{"survivor":{"id":"p1","treeId":"t/1","givenNames":"Ana","surnamePaternal":null,
                "surnameMaternal":null,"fullName":"Ana","sex":"FEMALE","isLiving":false,"profileMediaId":null,"bio":null,
                "version":4,"futureField":1},"retiredId":"p2"}""",
        )
        val request = MergePeopleRequest("p1", 3, "p2", 7, mapOf("IS_LIVING" to "RETIRED"))

        val result = api.mergePeople("t/1", request)

        assertEquals("http://localhost:3000/api/v1/trees/t%2F1/people/merge", seen.single().first)
        val (method, body) = sent.single()
        assertEquals(HttpMethod.Post, method)
        assertEquals(request, Json.decodeFromString<MergePeopleRequest>(body!!))
        assertEquals(4, result.survivor.version)
        assertEquals("p2", result.retiredId)

        val conflict = api(Tokens(), HttpStatusCode.Conflict to """{"message":"Person p1 has been changed"}""")
        assertEquals(ApiFailure.CONFLICT, assertFailsWith<ApiException> { conflict.mergePeople("t1", request) }.failure)
    }

    @Test
    fun photoRoutesUseTheApiWithTheTokenAndNeverSendImageBytes() = runTest {
        val media = """{"id":"m/1","treeId":"t1","purpose":"PROFILE_PHOTO","status":"READY","contentType":"image/png",
            "byteSize":10,"width":2,"height":3,"version":2}"""
        val api = api(
            Tokens(),
            HttpStatusCode.Created to """{"media":$media,"upload":{"url":"https://store.test/u","method":"PUT",
                "headers":{"content-type":"image/png"},"expiresAt":"2026-11-16T10:10:00Z"}}""",
            HttpStatusCode.OK to media,
            HttpStatusCode.OK to """{"mediaId":"m/1","url":"https://store.test/g","contentType":"image/png","expiresAt":"x"}""",
            HttpStatusCode.OK to """{"id":"p1","treeId":"t1","givenNames":"Ana","surnamePaternal":null,"surnameMaternal":null,
                "fullName":"Ana","sex":"FEMALE","isLiving":false,"profileMediaId":"m/1","bio":null,"version":5}""",
        )

        val upload = api.createMediaUpload("t1", CreateMediaUploadRequest("PROFILE_PHOTO", "image/png", 10))
        assertEquals("https://store.test/u", upload.upload.url)
        assertEquals("READY", api.finalizeMedia("t1", "m/1").status)
        assertEquals("https://store.test/g", api.mediaDownload("t1", "m/1").url)
        assertEquals("m/1", api.setProfilePhoto("t1", "p1", "m/1", 4).profileMediaId)

        assertEquals(
            listOf(
                "http://localhost:3000/api/v1/trees/t1/media",
                "http://localhost:3000/api/v1/trees/t1/media/m%2F1/finalize",
                "http://localhost:3000/api/v1/trees/t1/media/m%2F1/download",
                "http://localhost:3000/api/v1/trees/t1/people/p1/profile-photo",
            ),
            seen.map { it.first },
        )
        assertTrue(seen.all { it.second == "Bearer token-1" })
        assertEquals(listOf(HttpMethod.Post, HttpMethod.Post, HttpMethod.Get, HttpMethod.Put), sent.map { it.first })
        assertEquals(SetProfilePhotoRequest("m/1", 4), Json.decodeFromString<SetProfilePhotoRequest>(sent.last().second!!))
    }

    @Test
    fun presignedTransfersCarryOnlyTheSignedHeadersAndNoToken() = runTest {
        val requests = mutableListOf<Triple<HttpMethod, String, Map<String, List<String>>>>()
        val replies = ArrayDeque(listOf(HttpStatusCode.OK, HttpStatusCode.OK, HttpStatusCode.Forbidden, HttpStatusCode.ServiceUnavailable))
        val transfer = HttpMediaTransfer(
            HttpClient(
                MockEngine { request ->
                    requests += Triple(request.method, request.url.toString(), request.headers.entries().associate { it.key to it.value })
                    respond(byteArrayOf(9, 8, 7), replies.removeFirst(), headersOf(HttpHeaders.ContentType, "image/png"))
                },
            ),
        )
        val upload = PresignedUploadDto("https://store.test/u?X-Amz-Signature=s", "PUT", mapOf("content-type" to "image/png"), "x")

        transfer.upload(upload, byteArrayOf(1, 2, 3))
        assertTrue(transfer.download("https://store.test/g").contentEquals(byteArrayOf(9, 8, 7)))
        assertEquals(ApiFailure.FORBIDDEN, assertFailsWith<ApiException> { transfer.upload(upload, byteArrayOf(1)) }.failure)
        assertEquals(ApiFailure.UNAVAILABLE, assertFailsWith<ApiException> { transfer.download("https://store.test/g") }.failure)
        assertEquals(ApiFailure.SERVER, assertFailsWith<ApiException> { transfer.download("javascript:alert(1)") }.failure)

        assertEquals(HttpMethod.Put to "https://store.test/u?X-Amz-Signature=s", requests.first().first to requests.first().second)
        assertTrue(requests.none { (_, _, headers) -> headers.keys.any { it.equals(HttpHeaders.Authorization, ignoreCase = true) } })
    }
    // --- FT-134: a refused fetch on the web ------------------------------------------------

    /** What Ktor's JS and Wasm engines throw for "Failed to fetch": a kotlin.Error, not an Exception. */
    private fun refusingClient() = HttpClient(MockEngine { throw Error("Fail to fetch: TypeError at https://store.test/g?X-Amz-Signature=secret") })

    @Test
    fun aRefusedFetchToTheApiIsUnavailableWithoutItsText() = runTest {
        val api = HttpFamilyTreeApi(refusingClient(), "http://localhost:3000", Tokens())
        val failure = assertFailsWith<ApiException> { api.person("t1", "p1") }
        assertEquals(ApiFailure.UNAVAILABLE, failure.failure)
        assertTrue("secret" !in failure.message!! && "TypeError" !in failure.message!!)
        assertNull(failure.cause, "the engine's error, which may quote URLs, isn't kept")
    }

    @Test
    fun aRefusedFetchToPhotoStorageIsUnavailable() = runTest {
        // The cause of the reported person-page failure: only a person with a photo fetches from
        // photo storage, and an unreachable store (or one without a CORS rule for the web origin)
        // escaped as an uncaught error with its stack trace.
        val transfer = HttpMediaTransfer(refusingClient())
        val failure = assertFailsWith<ApiException> { transfer.download("https://store.test/g?X-Amz-Signature=secret") }
        assertEquals(ApiFailure.UNAVAILABLE, failure.failure)
        assertNull(failure.cause)
        val upload = PresignedUploadDto("https://store.test/u?X-Amz-Signature=s", "PUT", mapOf("content-type" to "image/png"), "x")
        assertEquals(ApiFailure.UNAVAILABLE, assertFailsWith<ApiException> { transfer.upload(upload, byteArrayOf(1)) }.failure)
    }
    @Test
    fun aDateIsReadAsItsStoredIsoValue() = runTest {
        val api = api(
            Tokens(),
            HttpStatusCode.OK to """[{"id":"e1","treeId":"t1","personId":"p1","unionId":null,"type":"RESIDENCE",
                "date":{"value":"1880/1885","earliestIso":"1880-01-01","latestIso":"1885-12-31"},
                "place":null,"notes":null,"version":0}]""",
        )
        val date = api.events("t1", "p1").single().date!!
        assertEquals("1880/1885", date.value)
        assertEquals("1880-01-01", date.earliestIso)
    }
}
