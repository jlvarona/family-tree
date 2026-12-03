package com.moxietech.family_tree.server.graph

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.moxietech.family_tree.api.AddUnionChildRequest
import com.moxietech.family_tree.api.ApproveProposalRequest
import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.api.ChangeProposalDto
import com.moxietech.family_tree.api.CreateGrantRequest
import com.moxietech.family_tree.api.CreatePersonRequest
import com.moxietech.family_tree.api.CreateUnionRequest
import com.moxietech.family_tree.api.CreateUnionWithChildRequest
import com.moxietech.family_tree.api.GrantDto
import com.moxietech.family_tree.api.UnionDto
import com.moxietech.family_tree.api.UpdateUnionChildRequest
import com.moxietech.family_tree.api.UpdateUnionRequest
import com.moxietech.family_tree.domain.Account
import com.moxietech.family_tree.domain.GrantId
import com.moxietech.family_tree.domain.Locale
import com.moxietech.family_tree.domain.MembershipStatus
import com.moxietech.family_tree.domain.TreeId
import com.moxietech.family_tree.domain.UnionId
import com.moxietech.family_tree.server.collaboration.ActivityService
import com.moxietech.family_tree.server.collaboration.ChangeProposalSettings
import com.moxietech.family_tree.server.collaboration.changeProposalRoutes
import com.moxietech.family_tree.server.config.ApiErrorResponse
import com.moxietech.family_tree.server.config.AppDatabase
import com.moxietech.family_tree.server.config.DatabaseConfig
import com.moxietech.family_tree.server.config.DatabaseSettings
import com.moxietech.family_tree.server.config.OIDC_AUTH_NAME
import com.moxietech.family_tree.server.config.configureErrorMapping
import com.moxietech.family_tree.server.identity.AccountRepository
import com.moxietech.family_tree.server.identity.IdentityTestApi.query
import com.moxietech.family_tree.server.identity.OidcIdentity
import com.moxietech.family_tree.server.permissions.GrantService
import com.moxietech.family_tree.server.permissions.WriteAccess
import com.moxietech.family_tree.server.trees.MembershipRepository
import com.moxietech.family_tree.server.trees.TreeService
import com.moxietech.family_tree.server.trees.treeRoutes
import com.zaxxer.hikari.HikariDataSource
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.AfterClass
import org.junit.BeforeClass
import org.junit.ClassRule
import org.junit.Test
import org.testcontainers.containers.PostgreSQLContainer
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

/**
 * FT-113: the one-step family-and-child save, request IDs on every create, the `:core`
 * relationship rules and union end reasons, over HTTP through the production routes
 * against PostgreSQL 16.
 *
 * Every test builds its own tree (people marked * are living; the owner created everyone):
 *
 *   gp1 + gp2      ->  mum, aunt
 *   mum + dad*     ->  me
 *   aunt + uncle   ->  cousin
 *   out1 + out2                     (another family)
 *   loner, kid                      (no relationships)
 *
 * CONTRIBUTOR is linked to `me` (home branch: mum, dad, me) with a CONTRIBUTOR grant on
 * aunt's descendants with partners (aunt, uncle, cousin). OTHER_OWNER owns another tree.
 */
class OneStepFamilySaveTest {

    private enum class Actor(val email: String) {
        OWNER("ft113-owner@example.com"),
        CONTRIBUTOR("ft113-contributor@example.com"),
        OTHER_OWNER("ft113-other-owner@example.com"),
    }

    companion object {
        @JvmField
        @ClassRule
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")

        private const val TEST_SECRET = "one-step-family-save-test-only"
        private const val TEST_ISSUER = "https://issuer.test"
        private val json = Json { ignoreUnknownKeys = true }

        private lateinit var dataSource: HikariDataSource
        private lateinit var accounts: Map<Actor, Account>

        @JvmStatic
        @BeforeClass
        fun setUp() {
            dataSource = DatabaseConfig.createDataSource(
                DatabaseSettings(jdbcUrl = postgres.jdbcUrl, user = postgres.username, password = postgres.password),
            )
            DatabaseConfig.migrate(dataSource)
            DatabaseConfig.connectExposed(dataSource)
            AppDatabase.init(dataSource)
            accounts = Actor.entries.associateWith {
                AccountRepository.getOrCreateByIdentity(OidcIdentity(TEST_ISSUER, it.email), it.email, it.name, Locale.EN)
            }
        }

        @JvmStatic
        @AfterClass
        fun tearDown() {
            if (::dataSource.isInitialized) dataSource.close()
        }

        private fun token(actor: Actor): String =
            JWT.create().withIssuer(TEST_ISSUER).withSubject(actor.email).withClaim("email", actor.email)
                .sign(Algorithm.HMAC256(TEST_SECRET))

        private inline fun <reified T> encode(value: T): String = json.encodeToString(value)
    }

    private val Actor.id get() = accounts.getValue(this).id
    private val Actor.uuid get() = Uuid.parse(id.value)

    private class Family(val tree: String) {
        val people = linkedMapOf<String, String>()
        val unions = linkedMapOf<String, String>()
        lateinit var contributorGrant: GrantDto
        fun id(label: String) = people.getValue(label)
        fun union(label: String) = unions.getValue(label)
        val path get() = "/api/v1/trees/$tree"
        val treeId get() = TreeId(tree)
        val treeUuid get() = Uuid.parse(tree)
    }

    private suspend fun newFamily(): Family {
        val owner = Actor.OWNER.id
        val f = Family(TreeService.createTree(owner, "FT-113 family").id.value)
        for (label in listOf("gp1", "gp2", "mum", "aunt", "dad", "uncle", "me", "cousin", "out1", "out2", "loner", "kid")) {
            f.people[label] = PersonService.createPerson(
                f.treeId, owner, CreatePersonRequest(givenNames = label, sex = "UNKNOWN", isLiving = label == "dad"),
            ).first.id.value
        }
        suspend fun union(label: String, a: String, b: String, vararg kids: String) {
            val union = UnionService.createUnion(f.treeId, owner, CreateUnionRequest(f.id(a), f.id(b), "MARRIED"))
            f.unions[label] = union.id
            for (kid in kids) UnionService.addChild(f.treeId, UnionId(union.id), owner, AddUnionChildRequest(f.id(kid), "BIRTH"))
        }
        union("G", "gp1", "gp2", "mum", "aunt")
        union("P", "mum", "dad", "me")
        union("A", "aunt", "uncle", "cousin")
        union("O", "out1", "out2")
        MembershipRepository.insert(f.treeUuid, Actor.CONTRIBUTOR.uuid, Uuid.parse(f.id("me")), MembershipStatus.ACTIVE)
        f.contributorGrant = GrantService.createGrant(
            f.treeId, owner, CreateGrantRequest(Actor.CONTRIBUTOR.id.value, "CONTRIBUTOR", f.id("aunt"), "DESCENDANTS", includePartners = true),
        )
        return f
    }

    /** The production routes; [proposals] is the sharing gate (`INVITATIONS_ENABLED`). */
    private fun api(proposals: Boolean = true, block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
            install(StatusPages) { configureErrorMapping() }
            install(Authentication) {
                jwt(OIDC_AUTH_NAME) {
                    verifier(JWT.require(Algorithm.HMAC256(TEST_SECRET)).build())
                    validate { JWTPrincipal(it.payload) }
                }
            }
            routing {
                val settings = ChangeProposalSettings(enabled = proposals)
                treeRoutes(sharingEnabled = proposals)
                personRoutes(settings)
                unionRoutes(settings)
                changeProposalRoutes(settings)
            }
        }
        block()
    }

    private suspend fun HttpClient.send(method: HttpMethod, path: String, actor: Actor, body: String? = null): HttpResponse =
        request(path) {
            this.method = method
            bearerAuth(token(actor))
            if (body != null) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }

    private suspend inline fun <reified T> HttpResponse.decoded(status: HttpStatusCode = HttpStatusCode.OK): T {
        val body = bodyAsText()
        assertEquals(status, this.status, body)
        return json.decodeFromString(body)
    }

    /** The error's status and code (null: no code). */
    private suspend fun HttpResponse.expectCode(status: HttpStatusCode, code: String?, context: String): ApiErrorResponse {
        val body = bodyAsText()
        assertEquals(status, this.status, "$context: $body")
        val error = json.decodeFromString<ApiErrorResponse>(body)
        assertEquals(code, error.code, "$context: $body")
        return error
    }

    private suspend fun HttpClient.withChild(f: Family, actor: Actor, request: CreateUnionWithChildRequest): HttpResponse =
        send(HttpMethod.Post, "${f.path}/unions/with-child", actor, encode(request))

    private suspend fun HttpClient.createUnion(f: Family, actor: Actor, request: CreateUnionRequest): HttpResponse =
        send(HttpMethod.Post, "${f.path}/unions", actor, encode(request))

    private suspend fun HttpClient.addChild(f: Family, actor: Actor, union: String, request: AddUnionChildRequest): HttpResponse =
        send(HttpMethod.Post, "${f.path}/unions/$union/children", actor, encode(request))

    private suspend fun HttpClient.unions(f: Family, actor: Actor): List<UnionDto> =
        send(HttpMethod.Get, "${f.path}/unions", actor).decoded()

    private fun count(sql: String, vararg args: Any?): Long = dataSource.query(sql, *args)!!.toLong()

    /** Everything a relationship write can change, plus the audit log and proposals. */
    private fun state(f: Family): List<Long> {
        val tree = UUID.fromString(f.tree)
        return listOf(
            "select count(*) from union_record where tree_id = ?",
            "select coalesce(sum(version), 0) from union_record where tree_id = ?",
            "select count(*) from union_child where tree_id = ?",
            "select coalesce(sum(version), 0) from union_child where tree_id = ?",
            "select generation from tree_graph_generation where tree_id = ?",
            "select count(*) from audit_log where tree_id = ?",
            "select count(*) from change_proposal where tree_id = ?",
        ).map { count(it, tree) }
    }

    private fun audits(f: Family, entity: String, entityId: String): Long =
        count("select count(*) from audit_log where tree_id = ? and entity_type = ? and entity_id = ?", UUID.fromString(f.tree), entity, entityId)

    private fun auditId(f: Family, entity: String, entityId: String): String = dataSource.query(
        "select id from audit_log where tree_id = ? and entity_type = ? and entity_id = ? order by at desc, id desc limit 1",
        UUID.fromString(f.tree), entity, entityId,
    )!!

    private fun newRequestId() = Uuid.random().toString()

    private fun Family.withChild(p1: String, p2: String?, child: String, relation: String = "BIRTH", requestId: String? = null, confirm: Boolean = false) =
        CreateUnionWithChildRequest(
            partner1Id = id(p1),
            partner2Id = p2?.let(::id),
            type = "UNKNOWN",
            childId = id(child),
            relation = relation,
            requestId = requestId,
            confirmBiologicalParents = confirm,
        )

    // --- The one-step save ------------------------------------------------------------------

    @Test
    fun `the one-step save creates the family and the link, each audited and revertable`() = api {
        val f = newFamily()
        val created = client.withChild(f, Actor.OWNER, f.withChild("loner", null, "kid")).decoded<UnionDto>(HttpStatusCode.Created)
        assertEquals(f.id("loner"), created.partner1Id)
        assertNull(created.partner2Id)
        assertEquals("UNKNOWN", created.type)
        assertEquals(listOf(f.id("kid") to "BIRTH"), created.children.map { it.childId to it.relation })
        assertEquals(1, audits(f, "Union", created.id))
        assertEquals(1, audits(f, "UnionChild", "${created.id}:${f.id("kid")}"))

        // Each audited record reverts as today: the link first, then the family.
        ActivityService.revert(f.treeId, auditId(f, "UnionChild", "${created.id}:${f.id("kid")}"), Actor.OWNER.id)
        assertEquals(emptyList(), client.unions(f, Actor.OWNER).single { it.id == created.id }.children)
        ActivityService.revert(f.treeId, auditId(f, "Union", created.id), Actor.OWNER.id)
        assertEquals(null, client.unions(f, Actor.OWNER).firstOrNull { it.id == created.id })
    }

    @Test
    fun `a refused one-step save leaves no family behind`() = api {
        val f = newFamily()
        val other = TreeService.createTree(Actor.OTHER_OWNER.id, "Elsewhere").id
        val stranger = PersonService.createPerson(other, Actor.OTHER_OWNER.id, CreatePersonRequest(givenNames = "x", sex = "UNKNOWN", isLiving = false))
            .first.id.value
        val before = state(f)

        // A child in another tree is the generic 404 after the family was inserted: rolled back.
        client.withChild(f, Actor.OWNER, f.withChild("loner", null, "kid").copy(childId = stranger))
            .expectCode(HttpStatusCode.NotFound, null, "cross-tree child")
        // gp1 is me's grandparent: me can't be gp1's parent.
        client.withChild(f, Actor.OWNER, f.withChild("me", null, "gp1"))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.RELATIONSHIP_CYCLE, "cycle")
        client.withChild(f, Actor.OWNER, f.withChild("me", "loner", "me"))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.SAME_PERSON, "child as partner")
        client.withChild(f, Actor.OWNER, f.withChild("loner", "loner", "kid"))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.SAME_PERSON, "same partner twice")
        // me already has two biological parents (mum, dad).
        client.withChild(f, Actor.OWNER, f.withChild("loner", null, "me"))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS, "third biological parent")
        assertEquals(before, state(f))

        // Confirmed, or not biological, it saves.
        client.withChild(f, Actor.OWNER, f.withChild("loner", null, "me", confirm = true)).decoded<UnionDto>(HttpStatusCode.Created)
        client.withChild(f, Actor.OWNER, f.withChild("out1", null, "me", relation = "ADOPTED")).decoded<UnionDto>(HttpStatusCode.Created)
    }

    // --- Request IDs ----------------------------------------------------------------------------

    @Test
    fun `a repeated delivery returns the first result for every create`() = api {
        val f = newFamily()

        val save = f.withChild("loner", null, "kid", requestId = newRequestId())
        val first = client.withChild(f, Actor.OWNER, save).decoded<UnionDto>(HttpStatusCode.Created)
        val afterFirst = state(f)
        val again = client.withChild(f, Actor.OWNER, save).decoded<UnionDto>(HttpStatusCode.Created)
        assertEquals(first, again)
        assertEquals(afterFirst, state(f))

        val partnership = CreateUnionRequest(f.id("out1"), f.id("loner"), "PARTNERS", startDate = "1990", requestId = newRequestId())
        val union = client.createUnion(f, Actor.OWNER, partnership).decoded<UnionDto>(HttpStatusCode.Created)
        val afterUnion = state(f)
        assertEquals(union, client.createUnion(f, Actor.OWNER, partnership).decoded<UnionDto>(HttpStatusCode.Created))
        assertEquals(afterUnion, state(f))

        val link = AddUnionChildRequest(f.id("out2"), "STEP", requestId = newRequestId())
        val linked = client.addChild(f, Actor.OWNER, union.id, link).decoded<UnionDto>(HttpStatusCode.Created)
        val afterLink = state(f)
        // Without the request ID the retry would be a duplicate-link 409; with it, the same result.
        assertEquals(linked, client.addChild(f, Actor.OWNER, union.id, link).decoded<UnionDto>(HttpStatusCode.Created))
        assertEquals(afterLink, state(f))
        assertEquals(1, audits(f, "UnionChild", "${union.id}:${f.id("out2")}"))

        // Once what a request created is gone, a late retry doesn't create it again.
        UnionService.deleteChild(f.treeId, UnionId(union.id), com.moxietech.family_tree.domain.PersonId(f.id("out2")), Actor.OWNER.id,
            listOf(linked.children.single { it.childId == f.id("out2") }.version.toString()))
        client.addChild(f, Actor.OWNER, union.id, link).expectCode(HttpStatusCode.Conflict, ApiErrorCodes.REQUEST_ALREADY_APPLIED, "gone")
    }

    private suspend fun HttpClient.deleteLink(f: Family, union: UnionDto, child: String) {
        val version = union.children.single { it.childId == f.id(child) }.version
        val response = send(HttpMethod.Delete, "${f.path}/unions/${union.id}/children/${f.id(child)}?version=$version", Actor.OWNER)
        assertEquals(HttpStatusCode.NoContent, response.status, response.bodyAsText())
    }

    @Test
    fun `a request whose link was deleted never replays a later link of the same people`() = api {
        val f = newFamily()
        val o = f.union("O")

        // A link create: deleted, then made again by another request.
        val link = AddUnionChildRequest(f.id("kid"), "STEP", requestId = newRequestId())
        val first = client.addChild(f, Actor.OWNER, o, link).decoded<UnionDto>(HttpStatusCode.Created)
        client.deleteLink(f, first, "kid")
        val replacement = client.addChild(f, Actor.OWNER, o, AddUnionChildRequest(f.id("kid"), "ADOPTED", requestId = newRequestId()))
            .decoded<UnionDto>(HttpStatusCode.Created)
        val afterReplacement = state(f)
        client.addChild(f, Actor.OWNER, o, link).expectCode(HttpStatusCode.Conflict, ApiErrorCodes.REQUEST_ALREADY_APPLIED, "replaced link")
        assertEquals(afterReplacement, state(f))

        // The one-step save: its link deleted and made again in the same family.
        val save = f.withChild("loner", null, "kid", requestId = newRequestId())
        val saved = client.withChild(f, Actor.OWNER, save).decoded<UnionDto>(HttpStatusCode.Created)
        client.deleteLink(f, saved, "kid")
        client.addChild(f, Actor.OWNER, saved.id, AddUnionChildRequest(f.id("kid"), "BIRTH")).decoded<UnionDto>(HttpStatusCode.Created)
        val afterRelink = state(f)
        client.withChild(f, Actor.OWNER, save).expectCode(HttpStatusCode.Conflict, ApiErrorCodes.REQUEST_ALREADY_APPLIED, "replaced one-step link")
        assertEquals(afterRelink, state(f))

        // An edit of a link that still exists keeps replaying, as it is now.
        val edited = AddUnionChildRequest(f.id("loner"), "STEP", requestId = newRequestId())
        val created = client.addChild(f, Actor.OWNER, replacement.id, edited).decoded<UnionDto>(HttpStatusCode.Created)
        val version = created.children.single { it.childId == f.id("loner") }.version
        val changed = client.send(
            HttpMethod.Put, "${f.path}/unions/${created.id}/children/${f.id("loner")}", Actor.OWNER,
            encode(UpdateUnionChildRequest("FOSTER", version)),
        ).decoded<UnionDto>()
        assertEquals(changed, client.addChild(f, Actor.OWNER, created.id, edited).decoded<UnionDto>(HttpStatusCode.Created))
    }

    @Test
    fun `two deliveries of one request at the same time create one family`() = api {
        val f = newFamily()
        val before = count("select count(*) from union_record where tree_id = ?", UUID.fromString(f.tree))
        val save = f.withChild("loner", null, "kid", requestId = newRequestId())
        val results = coroutineScope {
            List(4) { async { client.withChild(f, Actor.OWNER, save).decoded<UnionDto>(HttpStatusCode.Created) } }.awaitAll()
        }
        assertEquals(1, results.map { it.id }.distinct().size)
        assertEquals(before + 1, count("select count(*) from union_record where tree_id = ?", UUID.fromString(f.tree)))
        assertEquals(1, audits(f, "UnionChild", "${results.first().id}:${f.id("kid")}"))
    }

    @Test
    fun `only the request ID tells a retry apart, and an ID is used for one request`() = api {
        val f = newFamily()
        // Married, divorced, remarried: two intentional partnerships of the same pair.
        val first = client.createUnion(f, Actor.OWNER, CreateUnionRequest(f.id("out1"), f.id("loner"), "MARRIED", requestId = newRequestId()))
            .decoded<UnionDto>(HttpStatusCode.Created)
        val second = client.createUnion(f, Actor.OWNER, CreateUnionRequest(f.id("out1"), f.id("loner"), "MARRIED", requestId = newRequestId()))
            .decoded<UnionDto>(HttpStatusCode.Created)
        assertNotEquals(first.id, second.id)

        val id = newRequestId()
        client.createUnion(f, Actor.OWNER, CreateUnionRequest(f.id("out2"), f.id("loner"), "MARRIED", requestId = id))
            .decoded<UnionDto>(HttpStatusCode.Created)
        val before = state(f)
        client.createUnion(f, Actor.OWNER, CreateUnionRequest(f.id("out2"), f.id("loner"), "PARTNERS", requestId = id))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.REQUEST_ID_REUSED, "another body")
        client.withChild(f, Actor.OWNER, f.withChild("out2", "loner", "kid", requestId = id))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.REQUEST_ID_REUSED, "another operation")
        client.createUnion(f, Actor.OWNER, CreateUnionRequest(f.id("out2"), f.id("loner"), "MARRIED", requestId = "not-a-uuid"))
            .expectCode(HttpStatusCode.BadRequest, null, "malformed ID")
        assertEquals(before, state(f))

        // A refused request isn't recorded: the same ID decides afresh once it can be saved.
        val warned = newRequestId()
        client.withChild(f, Actor.OWNER, f.withChild("loner", null, "me", requestId = warned))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS, "warning")
        client.withChild(f, Actor.OWNER, f.withChild("loner", null, "me", requestId = warned, confirm = true))
            .decoded<UnionDto>(HttpStatusCode.Created)
    }

    // --- Approval and grants ---------------------------------------------------------------------

    @Test
    fun `outside the branch a partnership queues once, and a one-step save is refused with nothing written`() = api {
        val f = newFamily()
        val partnership = CreateUnionRequest(f.id("out1"), f.id("loner"), "MARRIED", requestId = newRequestId())
        val queued = client.createUnion(f, Actor.CONTRIBUTOR, partnership).decoded<ChangeProposalDto>(HttpStatusCode.Accepted)
        val afterQueue = state(f)
        assertEquals(queued.id, client.createUnion(f, Actor.CONTRIBUTOR, partnership).decoded<ChangeProposalDto>(HttpStatusCode.Accepted).id)
        assertEquals(afterQueue, state(f))
        // The request ID isn't part of the change a reviewer approves.
        assertNull(queued.fields.flatMap { it.proposed.keys }.firstOrNull { it == "requestId" })

        val save = f.withChild("out1", null, "loner", requestId = newRequestId())
        client.withChild(f, Actor.CONTRIBUTOR, save)
            .expectCode(HttpStatusCode.Forbidden, ApiErrorCodes.NEEDS_APPROVAL_COMBINED, "family outside the branch")
        // Inside the branch for the family, outside for the child: refused the same way.
        client.withChild(f, Actor.CONTRIBUTOR, f.withChild("cousin", null, "out2"))
            .expectCode(HttpStatusCode.Forbidden, ApiErrorCodes.NEEDS_APPROVAL_COMBINED, "child outside the branch")
        assertEquals(afterQueue, state(f))
    }

    @Test
    fun `with proposals off the one-step save keeps the plain refusal`() = api(proposals = false) {
        val f = newFamily()
        val before = state(f)
        val error = client.withChild(f, Actor.CONTRIBUTOR, f.withChild("out1", null, "loner"))
            .expectCode(HttpStatusCode.Forbidden, null, "outside the branch")
        assertEquals(WriteAccess.outsideBranchMessage(f.tree), error.message)
        assertEquals(before, state(f))
    }

    @Test
    fun `inside the branch a contributor saves live, until the grant is removed`() = api {
        val f = newFamily()
        val baby = PersonService.createPerson(f.treeId, Actor.CONTRIBUTOR.id, CreatePersonRequest(givenNames = "baby", sex = "UNKNOWN", isLiving = true))
            .first.id.value
        f.people["baby"] = baby
        val created = client.withChild(f, Actor.CONTRIBUTOR, f.withChild("cousin", null, "baby")).decoded<UnionDto>(HttpStatusCode.Created)
        assertEquals(listOf(baby), created.children.map { it.childId })

        GrantService.deleteGrant(f.treeId, GrantId(f.contributorGrant.id), Actor.OWNER.id, f.contributorGrant.version)
        val before = state(f)
        // With no editing grant left the member can't edit anywhere: the plain refusal, never a queue.
        val error = client.withChild(f, Actor.CONTRIBUTOR, f.withChild("cousin", null, "uncle", relation = "STEP"))
            .expectCode(HttpStatusCode.Forbidden, null, "grant removed")
        assertEquals(WriteAccess.noEditAccessMessage(f.tree), error.message)
        assertEquals(before, state(f))
    }

    // --- Relationship rules on the existing routes -------------------------------------------------

    @Test
    fun `child links refuse cycles, the same person, duplicates and an unconfirmed third biological parent`() = api {
        val f = newFamily()
        val before = state(f)
        client.addChild(f, Actor.OWNER, f.union("P"), AddUnionChildRequest(f.id("gp1"), "ADOPTED"))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.RELATIONSHIP_CYCLE, "cycle")
        client.addChild(f, Actor.OWNER, f.union("P"), AddUnionChildRequest(f.id("mum"), "FOSTER"))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.SAME_PERSON, "partner as child")
        client.addChild(f, Actor.OWNER, f.union("P"), AddUnionChildRequest(f.id("me"), "BIRTH"))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.DUPLICATE_CHILD_LINK, "duplicate")
        client.addChild(f, Actor.OWNER, f.union("A"), AddUnionChildRequest(f.id("me"), "BIRTH"))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS, "third and fourth biological parents")
        assertEquals(before, state(f))

        // Adopted by aunt and uncle: no warning. Changing it to biological asks first.
        val adopted = client.addChild(f, Actor.OWNER, f.union("A"), AddUnionChildRequest(f.id("me"), "ADOPTED"))
            .decoded<UnionDto>(HttpStatusCode.Created)
        val link = adopted.children.single { it.childId == f.id("me") }
        val path = "${f.path}/unions/${f.union("A")}/children/${f.id("me")}"
        client.send(HttpMethod.Put, path, Actor.OWNER, encode(UpdateUnionChildRequest("BIRTH", link.version)))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS, "relation change")
        val changed = client.send(HttpMethod.Put, path, Actor.OWNER, encode(UpdateUnionChildRequest("BIRTH", link.version, confirmBiologicalParents = true)))
            .decoded<UnionDto>()
        assertEquals("BIRTH", changed.children.single { it.childId == f.id("me") }.relation)
    }

    @Test
    fun `a union update can't make a child its own parent or ancestor`() = api {
        val f = newFamily()
        val unions = client.unions(f, Actor.OWNER)
        val p = unions.single { it.id == f.union("P") }
        val g = unions.single { it.id == f.union("G") }
        val before = state(f)
        client.send(HttpMethod.Put, "${f.path}/unions/${p.id}", Actor.OWNER, encode(UpdateUnionRequest(f.id("me"), f.id("dad"), "MARRIED", version = p.version)))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.SAME_PERSON, "child as partner")
        // cousin descends from aunt, a child of G.
        client.send(HttpMethod.Put, "${f.path}/unions/${g.id}", Actor.OWNER, encode(UpdateUnionRequest(f.id("cousin"), f.id("gp2"), "MARRIED", version = g.version)))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.RELATIONSHIP_CYCLE, "descendant as partner")
        assertEquals(before, state(f))
        // Unchanged partners skip the check; other people are fine.
        client.send(HttpMethod.Put, "${f.path}/unions/${g.id}", Actor.OWNER, encode(UpdateUnionRequest(f.id("gp1"), f.id("loner"), "MARRIED", version = g.version)))
            .decoded<UnionDto>()
    }

    @Test
    fun `new partners that give a biological child a third biological parent need confirming`() = api {
        val f = newFamily()
        // me's biological parents are mum and dad; a mum-only family of me adds no one.
        val solo = client.createUnion(f, Actor.OWNER, CreateUnionRequest(f.id("mum"), null, "UNKNOWN")).decoded<UnionDto>(HttpStatusCode.Created)
        val withMe = client.addChild(f, Actor.OWNER, solo.id, AddUnionChildRequest(f.id("me"), "BIRTH")).decoded<UnionDto>(HttpStatusCode.Created)
        val path = "${f.path}/unions/${solo.id}"
        val before = state(f)

        client.send(HttpMethod.Put, path, Actor.OWNER, encode(UpdateUnionRequest(f.id("loner"), null, "UNKNOWN", version = withMe.version)))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS, "partner replaced")
        client.send(HttpMethod.Put, path, Actor.OWNER, encode(UpdateUnionRequest(f.id("mum"), f.id("loner"), "UNKNOWN", version = withMe.version)))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS, "partner added")
        assertEquals(before, state(f))

        // No new biological parent: saved without asking. Confirmed: saved.
        val both = client.send(HttpMethod.Put, path, Actor.OWNER, encode(UpdateUnionRequest(f.id("dad"), f.id("mum"), "UNKNOWN", version = withMe.version)))
            .decoded<UnionDto>()
        val confirmed = client.send(
            HttpMethod.Put, path, Actor.OWNER,
            encode(UpdateUnionRequest(f.id("loner"), f.id("mum"), "UNKNOWN", version = both.version, confirmBiologicalParents = true)),
        ).decoded<UnionDto>()
        assertEquals(f.id("loner"), confirmed.partner1Id)

        // A revert puts the earlier partners back without asking.
        ActivityService.revert(f.treeId, auditId(f, "Union", solo.id), Actor.OWNER.id)
        assertEquals(f.id("dad"), client.unions(f, Actor.OWNER).single { it.id == solo.id }.partner1Id)
    }

    @Test
    fun `a queued partner change asks the proposer to confirm, and the approval confirms it`() = api {
        val f = newFamily()
        // cousin's biological parents are aunt and uncle; an aunt-only family of cousin adds no one.
        val solo = client.createUnion(f, Actor.OWNER, CreateUnionRequest(f.id("aunt"), null, "UNKNOWN")).decoded<UnionDto>(HttpStatusCode.Created)
        val withCousin = client.addChild(f, Actor.OWNER, solo.id, AddUnionChildRequest(f.id("cousin"), "BIRTH")).decoded<UnionDto>(HttpStatusCode.Created)
        val path = "${f.path}/unions/${solo.id}"
        val update = UpdateUnionRequest(f.id("aunt"), f.id("out1"), "UNKNOWN", version = withCousin.version)

        client.send(HttpMethod.Put, path, Actor.CONTRIBUTOR, encode(update))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.TOO_MANY_BIOLOGICAL_PARENTS, "proposer warned")
        val queued = client.send(HttpMethod.Put, path, Actor.CONTRIBUTOR, encode(update.copy(confirmBiologicalParents = true)))
            .decoded<ChangeProposalDto>(HttpStatusCode.Accepted)
        assertNull(queued.fields.flatMap { it.proposed.keys }.firstOrNull { it == "confirmBiologicalParents" })

        client.send(HttpMethod.Post, "${f.path}/proposals/${queued.id}/approve", Actor.OWNER, encode(ApproveProposalRequest(queued.version)))
            .decoded<ChangeProposalDto>()
        assertEquals(f.id("out1"), client.unions(f, Actor.OWNER).single { it.id == solo.id }.partner2Id)
    }

    // --- End reasons -------------------------------------------------------------------------------

    @Test
    fun `end reasons are stored, validated, and hidden with the dates`() = api {
        val f = newFamily()
        val ended = client.createUnion(f, Actor.OWNER, CreateUnionRequest(f.id("out1"), f.id("loner"), "MARRIED", endReason = "DIVORCE"))
            .decoded<UnionDto>(HttpStatusCode.Created)
        assertEquals("MARRIED", ended.type)
        assertEquals("DIVORCE", ended.endReason)
        assertNull(ended.endDate)
        // The former type is still accepted, as a marriage ended in divorce.
        val legacy = client.createUnion(f, Actor.OWNER, CreateUnionRequest(f.id("out2"), f.id("loner"), "DIVORCED", endDate = "2001"))
            .decoded<UnionDto>(HttpStatusCode.Created)
        assertEquals("MARRIED" to "DIVORCE", legacy.type to legacy.endReason)
        client.createUnion(f, Actor.OWNER, CreateUnionRequest(f.id("out2"), f.id("kid"), "MARRIED", endReason = "WIDOWED"))
            .expectCode(HttpStatusCode.BadRequest, null, "unknown end reason")

        // dad is living and hidden from the contributor (the home branch reveals no one).
        val p = client.unions(f, Actor.OWNER).single { it.id == f.union("P") }
        client.send(HttpMethod.Put, "${f.path}/unions/${p.id}", Actor.OWNER,
            encode(UpdateUnionRequest(p.partner1Id, p.partner2Id, "MARRIED", endDate = "1999", version = p.version, endReason = "SEPARATION")))
            .decoded<UnionDto>()
        assertEquals("SEPARATION", client.unions(f, Actor.OWNER).single { it.id == p.id }.endReason)
        val seen = client.unions(f, Actor.CONTRIBUTOR).single { it.id == p.id }
        assertNull(seen.endReason)
        assertNull(seen.endDate)
    }
}
