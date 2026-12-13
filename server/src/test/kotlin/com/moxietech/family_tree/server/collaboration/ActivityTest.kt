package com.moxietech.family_tree.server.collaboration

import com.moxietech.family_tree.server.relationTo
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.moxietech.family_tree.activity.RevertStatus
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import com.moxietech.family_tree.api.ParentRelationDto
import com.moxietech.family_tree.api.UpdateUnionChildRequest
import com.moxietech.family_tree.api.ActivityEntryDto
import com.moxietech.family_tree.api.ActivityPageDto
import com.moxietech.family_tree.api.AddUnionChildRequest
import com.moxietech.family_tree.api.CreateCitationRequest
import com.moxietech.family_tree.api.CreateEventRequest
import com.moxietech.family_tree.api.CreateGrantRequest
import com.moxietech.family_tree.api.CreatePersonRequest
import com.moxietech.family_tree.api.CreatePlaceRequest
import com.moxietech.family_tree.api.CreateSourceRequest
import com.moxietech.family_tree.api.CreateUnionRequest
import com.moxietech.family_tree.api.MergePeopleRequest
import com.moxietech.family_tree.api.UpdateEventRequest
import com.moxietech.family_tree.api.UpdatePersonRequest
import com.moxietech.family_tree.api.UpdatePlaceRequest
import com.moxietech.family_tree.api.UpdateSourceRequest
import com.moxietech.family_tree.api.UpdateUnionRequest
import com.moxietech.family_tree.domain.Account
import com.moxietech.family_tree.domain.EventId
import com.moxietech.family_tree.domain.Locale
import com.moxietech.family_tree.domain.MembershipStatus
import com.moxietech.family_tree.domain.PersonId
import com.moxietech.family_tree.domain.PlaceId
import com.moxietech.family_tree.domain.SourceId
import com.moxietech.family_tree.domain.TreeId
import com.moxietech.family_tree.domain.UnionId
import com.moxietech.family_tree.server.config.ApiErrorResponse
import com.moxietech.family_tree.server.config.AppDatabase
import com.moxietech.family_tree.server.config.DatabaseConfig
import com.moxietech.family_tree.server.config.DatabaseSettings
import com.moxietech.family_tree.server.config.OIDC_AUTH_NAME
import com.moxietech.family_tree.server.config.configureErrorMapping
import com.moxietech.family_tree.server.errors.LIMIT_PARAM_MESSAGE
import com.moxietech.family_tree.server.graph.EventService
import com.moxietech.family_tree.server.graph.PersonMergeService
import com.moxietech.family_tree.server.graph.PersonService
import com.moxietech.family_tree.server.graph.PlaceService
import com.moxietech.family_tree.server.graph.UnionService
import com.moxietech.family_tree.server.identity.AccountRepository
import com.moxietech.family_tree.server.identity.IdentityTestApi.query
import com.moxietech.family_tree.server.identity.OidcIdentity
import com.moxietech.family_tree.server.permissions.GrantService
import com.moxietech.family_tree.server.sources.CitationService
import com.moxietech.family_tree.server.sources.SourceService
import com.moxietech.family_tree.server.trees.MembershipRepository
import com.moxietech.family_tree.server.trees.TreeService
import com.zaxxer.hikari.HikariDataSource
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.request
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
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
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.junit.AfterClass
import org.junit.BeforeClass
import org.junit.ClassRule
import org.junit.Test
import org.testcontainers.containers.PostgreSQLContainer
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

/**
 * FT-016: the activity feed and revert over HTTP through the production routes against
 * PostgreSQL 16.
 *
 * Every test builds its own tree, all created by the owner: `mum + dad -> kid`, and `loner`
 * with no relationships. Members: ADMIN (ADMIN over the whole tree), CONTRIBUTOR (CONTRIBUTOR
 * over the whole tree), VIEWER (VIEWER over the whole tree). OTHER_OWNER owns another tree.
 */
class ActivityTest {

    private enum class Actor(val email: String) {
        OWNER("ft016-owner@example.com"),
        ADMIN("ft016-admin@example.com"),
        CONTRIBUTOR("ft016-contributor@example.com"),
        VIEWER("ft016-viewer@example.com"),
        OTHER_OWNER("ft016-other-owner@example.com"),
    }

    companion object {
        @JvmField
        @ClassRule
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")

        private const val TEST_SECRET = "activity-test-only"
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
    }

    private val Actor.id get() = accounts.getValue(this).id
    private val Actor.uuid get() = Uuid.parse(id.value)

    private class Family(val tree: String) {
        val people = linkedMapOf<String, String>()
        var union = ""
        fun id(label: String) = people.getValue(label)
        val path get() = "/api/v1/trees/$tree"
        val treeId get() = TreeId(tree)
        val treeUuid get() = Uuid.parse(tree)
    }

    private suspend fun newFamily(): Family {
        val owner = Actor.OWNER.id
        val f = Family(TreeService.createTree(owner, "FT-016 family").id.value)
        for (label in listOf("mum", "dad", "kid", "loner")) {
            f.people[label] = PersonService.createPerson(
                f.treeId, owner, CreatePersonRequest(givenNames = label, sex = "UNKNOWN", isLiving = false),
            ).first.id.value
        }
        f.union = UnionService.createUnion(f.treeId, owner, CreateUnionRequest(f.id("mum"), f.id("dad"), "MARRIED", startDate = "1975")).id
        UnionService.addChild(f.treeId, UnionId(f.union), owner, AddUnionChildRequest(f.id("kid"), relationTo("BIRTH", f.id("mum"), f.id("dad"))))
        for ((actor, role) in listOf(Actor.ADMIN to "ADMIN", Actor.CONTRIBUTOR to "CONTRIBUTOR", Actor.VIEWER to "VIEWER")) {
            MembershipRepository.insert(f.treeUuid, actor.uuid, null, MembershipStatus.ACTIVE)
            GrantService.createGrant(f.treeId, owner, CreateGrantRequest(actor.id.value, role, f.id("mum"), "WHOLE_TREE"))
        }
        return f
    }

    private fun api(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
            install(StatusPages) { configureErrorMapping() }
            install(Authentication) {
                jwt(OIDC_AUTH_NAME) {
                    verifier(JWT.require(Algorithm.HMAC256(TEST_SECRET)).build())
                    validate { JWTPrincipal(it.payload) }
                }
            }
            routing { activityRoutes() }
        }
        block()
    }

    private suspend fun HttpClient.send(method: HttpMethod, path: String, actor: Actor): HttpResponse =
        request(path) {
            this.method = method
            bearerAuth(token(actor))
        }

    private suspend inline fun <reified T> HttpResponse.decoded(status: HttpStatusCode = HttpStatusCode.OK): T {
        val body = bodyAsText()
        assertEquals(status, this.status, body)
        return json.decodeFromString(body)
    }

    private suspend fun HttpResponse.expectError(status: HttpStatusCode, message: String, context: String) {
        val body = bodyAsText()
        assertEquals(status, this.status, "$context: $body")
        assertEquals(message, json.decodeFromString<ApiErrorResponse>(body).message, context)
    }

    private suspend fun HttpClient.page(f: Family, actor: Actor = Actor.OWNER, query: String = ""): ActivityPageDto =
        send(HttpMethod.Get, "${f.path}/activity$query", actor).decoded()

    /** Every entry of [f]'s feed, newest first, following the cursor. */
    private suspend fun HttpClient.all(f: Family, limit: Int = 100): List<ActivityEntryDto> {
        val entries = mutableListOf<ActivityEntryDto>()
        var before: String? = null
        do {
            val page = page(f, query = "?limit=$limit" + (before?.let { "&before=$it" } ?: ""))
            entries += page.entries
            before = page.nextBefore
        } while (before != null)
        return entries
    }

    /** The newest entry about [entityId] with [action]. */
    private suspend fun HttpClient.latest(f: Family, entityId: String, action: String): ActivityEntryDto =
        all(f).first { it.entityId == entityId && it.action == action }

    private suspend fun HttpClient.revert(f: Family, entry: ActivityEntryDto, actor: Actor = Actor.OWNER): HttpResponse =
        send(HttpMethod.Post, "${f.path}/activity/${entry.id}/revert", actor)

    private fun count(sql: String, vararg args: Any?): Long = dataSource.query(sql, *args)!!.toLong()

    /** Every graph table's rows and versions in [f]'s tree, plus its audit entries. */
    private fun state(f: Family): List<Long> {
        val tree = UUID.fromString(f.tree)
        return listOf(
            "select count(*) from person where tree_id = ?",
            "select coalesce(sum(version), 0) from person where tree_id = ?",
            "select count(*) from union_record where tree_id = ?",
            "select coalesce(sum(version), 0) from union_record where tree_id = ?",
            "select count(*) from union_child where tree_id = ?",
            "select count(*) from event where tree_id = ?",
            "select count(*) from place where tree_id = ?",
            "select count(*) from source where tree_id = ?",
            "select count(*) from citation where tree_id = ?",
            "select count(*) from audit_log where tree_id = ?",
        ).map { count(it, tree) }
    }

    private suspend fun person(f: Family, label: String) = PersonService.getPerson(f.treeId, PersonId(f.id(label)), Actor.OWNER.id)

    private suspend fun rename(f: Family, label: String, name: String, actor: Actor = Actor.OWNER) {
        val current = person(f, label)
        PersonService.updatePerson(
            f.treeId, PersonId(f.id(label)), actor.id,
            UpdatePersonRequest(givenNames = name, sex = current.sex, isLiving = current.isLiving, bio = current.bio, version = current.version),
        )
    }

    // --- Access ------------------------------------------------------------------------

    @Test
    fun `only the owner and whole-tree admins read the feed and revert`() = api {
        val f = newFamily()
        assertTrue(client.page(f).entries.isNotEmpty())
        assertTrue(client.page(f, Actor.ADMIN).entries.isNotEmpty())
        client.send(HttpMethod.Get, "${f.path}/activity", Actor.CONTRIBUTOR)
            .expectError(HttpStatusCode.Forbidden, TreeService.managerOnlyMessage(f.tree), "contributor")
        client.send(HttpMethod.Get, "${f.path}/activity", Actor.VIEWER)
            .expectError(HttpStatusCode.Forbidden, TreeService.noEditAccessMessage(f.tree), "viewer")
        assertEquals(HttpStatusCode.Forbidden, client.send(HttpMethod.Get, "${f.path}/activity", Actor.OTHER_OWNER).status)

        rename(f, "loner", "Solo")
        val entry = client.latest(f, f.id("loner"), "UPDATE")
        val before = state(f)
        client.revert(f, entry, Actor.CONTRIBUTOR).expectError(HttpStatusCode.Forbidden, TreeService.managerOnlyMessage(f.tree), "contributor revert")
        client.revert(f, entry, Actor.VIEWER).expectError(HttpStatusCode.Forbidden, TreeService.noEditAccessMessage(f.tree), "viewer revert")
        assertEquals(HttpStatusCode.Forbidden, client.revert(f, entry, Actor.OTHER_OWNER).status)
        assertEquals(before, state(f))

        // A whole-tree admin reverts like the owner, and is the new entry's actor.
        val reverted = client.revert(f, entry, Actor.ADMIN).decoded<ActivityEntryDto>()
        assertEquals(Actor.ADMIN.id.value, reverted.actorAccountId)
        assertEquals("loner", person(f, "loner").givenNames)
    }

    @Test
    fun `another tree's entry is the generic 404 and its cursor is refused`() = api {
        val f = newFamily()
        val other = TreeService.createTree(Actor.OTHER_OWNER.id, "Other")
        val entry = client.page(f).entries.first()
        client.send(HttpMethod.Post, "/api/v1/trees/${other.id.value}/activity/${entry.id}/revert", Actor.OTHER_OWNER)
            .expectError(HttpStatusCode.NotFound, "No activity entry with id ${entry.id}", "other tree")
        client.send(HttpMethod.Get, "/api/v1/trees/${other.id.value}/activity?before=${entry.id}", Actor.OTHER_OWNER)
            .expectError(HttpStatusCode.BadRequest, ActivityService.CURSOR_MESSAGE, "foreign cursor")
        assertEquals(HttpStatusCode.BadRequest, client.send(HttpMethod.Post, "${f.path}/activity/not-a-uuid/revert", Actor.OWNER).status)
        // The other tree's feed never shows this tree's entries.
        assertTrue(client.page(Family(other.id.value), Actor.OTHER_OWNER).entries.none { it.treeId == f.tree })
    }

    // --- The feed ----------------------------------------------------------------------

    @Test
    fun `the feed pages newest first and checks its query values after authorizing`() = api {
        val f = newFamily()
        val everything = client.all(f, limit = 100)
        val paged = client.all(f, limit = 3)
        assertEquals(everything.map { it.id }, paged.map { it.id })
        assertEquals(paged.size, paged.map { it.id }.toSet().size)
        val times = everything.map { java.time.Instant.parse(it.at) }
        assertEquals(times.sortedDescending(), times)
        assertEquals(count("select count(*) from audit_log where tree_id = ?", UUID.fromString(f.tree)), everything.size.toLong())
        // The default page is at most 50 entries.
        assertTrue(client.page(f).entries.size <= ActivityService.DEFAULT_LIMIT)

        for (limit in listOf("0", "101", "-1", "01", "x", "")) {
            client.send(HttpMethod.Get, "${f.path}/activity?limit=$limit", Actor.OWNER)
                .expectError(HttpStatusCode.BadRequest, LIMIT_PARAM_MESSAGE, "limit=$limit")
        }
        client.send(HttpMethod.Get, "${f.path}/activity?limit=1&limit=2", Actor.OWNER)
            .expectError(HttpStatusCode.BadRequest, LIMIT_PARAM_MESSAGE, "two limits")
        client.send(HttpMethod.Get, "${f.path}/activity?before=${UUID.randomUUID()}", Actor.OWNER)
            .expectError(HttpStatusCode.BadRequest, ActivityService.CURSOR_MESSAGE, "unknown cursor")
        // Query values are checked only after authorization.
        assertEquals(HttpStatusCode.Forbidden, client.send(HttpMethod.Get, "${f.path}/activity?limit=0", Actor.VIEWER).status)
    }

    @Test
    fun `graph entries carry their snapshots and other entries none`() = api {
        val f = newFamily()
        rename(f, "loner", "Solo")
        val entries = client.all(f)
        val update = entries.first { it.entityId == f.id("loner") && it.action == "UPDATE" }
        assertEquals(JsonPrimitive("loner"), update.before!!["givenNames"])
        assertEquals(JsonPrimitive("Solo"), update.after!!["givenNames"])
        assertEquals("OWNER", update.actorName)
        val grant = entries.first { it.entityType == "Grant" }
        assertNull(grant.before)
        assertNull(grant.after)
        assertEquals(RevertStatus.UNSUPPORTED.name, grant.revert)
        val tree = entries.first { it.entityType == "Tree" }
        assertNull(tree.after)
        // The creation of a since-renamed person is superseded; the rename is available.
        assertEquals(RevertStatus.SUPERSEDED.name, entries.first { it.entityId == f.id("loner") && it.action == "CREATE" }.revert)
        assertEquals(RevertStatus.AVAILABLE.name, update.revert)
    }

    // --- Reverting ---------------------------------------------------------------------

    @Test
    fun `reverting an update restores the before values and reverting the revert redoes it`() = api {
        val f = newFamily()
        rename(f, "loner", "Solo")
        val rename = client.latest(f, f.id("loner"), "UPDATE")
        val revert = client.revert(f, rename).decoded<ActivityEntryDto>()
        assertEquals("loner", person(f, "loner").givenNames)
        assertEquals(rename.id, revert.revertsEntryId)
        assertEquals("UPDATE", revert.action)
        assertEquals(RevertStatus.AVAILABLE.name, revert.revert)
        assertEquals(RevertStatus.SUPERSEDED.name, client.all(f).first { it.id == rename.id }.revert)

        client.revert(f, revert).decoded<ActivityEntryDto>()
        assertEquals("Solo", person(f, "loner").givenNames)
    }

    @Test
    fun `only the latest change can be reverted, and nothing is written otherwise`() = api {
        val f = newFamily()
        rename(f, "loner", "First")
        val first = client.latest(f, f.id("loner"), "UPDATE")
        rename(f, "loner", "Second")
        val before = state(f)
        client.revert(f, first).expectError(HttpStatusCode.Conflict, ActivityService.SUPERSEDED_MESSAGE, "superseded")
        val grant = client.all(f).first { it.entityType == "Grant" }
        client.revert(f, grant).expectError(HttpStatusCode.Conflict, "This change can't be reverted", "grant")
        assertEquals(before, state(f))
        assertEquals("Second", person(f, "loner").givenNames)
    }

    @Test
    fun `a create is undone by deleting, refused while referenced, and a delete restores the same ID`() = api {
        val f = newFamily()
        val before = state(f)
        // mum's creation is her latest change, but a union refers to her.
        client.revert(f, client.latest(f, f.id("mum"), "CREATE")).expectError(
            HttpStatusCode.Conflict, "Person ${f.id("mum")} is still referenced by other records; remove those references first", "referenced",
        )
        assertEquals(before, state(f))

        val created = PersonService.createPerson(f.treeId, Actor.OWNER.id, CreatePersonRequest("Temp", sex = "FEMALE", isLiving = true, bio = "b")).first
        val deletion = client.revert(f, client.latest(f, created.id.value, "CREATE")).decoded<ActivityEntryDto>()
        assertEquals("DELETE", deletion.action)
        assertEquals(0, count("select count(*) from person where id = ?", UUID.fromString(created.id.value)))

        val restored = client.revert(f, deletion).decoded<ActivityEntryDto>()
        assertEquals("CREATE", restored.action)
        val person = PersonService.getPerson(f.treeId, created.id, Actor.OWNER.id)
        assertEquals(listOf("Temp", "FEMALE", "b"), listOf(person.givenNames, person.sex, person.bio))
        assertTrue(person.isLiving)
        // Deleted at version 1, restored after it.
        assertEquals(2, person.version)
    }

    @Test
    fun `an update prepared before a deletion stays stale after the restore and a newer edit`() = api {
        val f = newFamily()
        val owner = Actor.OWNER.id
        rename(f, "loner", "Read at version 2")
        val stale = person(f, "loner")
        assertEquals(2, stale.version)
        PersonService.deletePerson(f.treeId, PersonId(f.id("loner")), owner, listOf(stale.version.toString()))
        client.revert(f, client.latest(f, f.id("loner"), "DELETE")).decoded<ActivityEntryDto>()
        assertEquals(3, person(f, "loner").version)
        rename(f, "loner", "Edited after the restore")

        val error = kotlin.runCatching {
            PersonService.updatePerson(
                f.treeId, PersonId(f.id("loner")), owner,
                UpdatePersonRequest(givenNames = "Stale overwrite", sex = stale.sex, isLiving = stale.isLiving, version = stale.version),
            )
        }.exceptionOrNull()
        assertTrue(error is com.moxietech.family_tree.server.errors.ConflictException, "stale update: $error")
        assertEquals("Edited after the restore", person(f, "loner").givenNames)
    }

    @Test
    fun `restored unions, events, places and sources continue after their deleted versions`() = api {
        val f = newFamily()
        val owner = Actor.OWNER.id
        val place = PlaceService.createPlace(f.treeId, owner, CreatePlaceRequest("Toledo"))
        val placeV2 = PlaceService.updatePlace(f.treeId, PlaceId(place.id), owner, UpdatePlaceRequest("Toledo, ES", null, null, null, place.version))
        PlaceService.deletePlace(f.treeId, PlaceId(place.id), owner, listOf(placeV2.version.toString()))
        client.revert(f, client.latest(f, place.id, "DELETE")).decoded<ActivityEntryDto>()
        assertEquals(placeV2.version + 1, PlaceService.listPlaces(f.treeId, owner).single().version)

        val source = SourceService.createSource(f.treeId, owner, CreateSourceRequest("Census", "CENSUS"))
        val sourceV2 = SourceService.updateSource(f.treeId, SourceId(source.id), owner, UpdateSourceRequest("Census 1900", "CENSUS", version = source.version))
        SourceService.deleteSource(f.treeId, SourceId(source.id), owner, listOf(sourceV2.version.toString()))
        client.revert(f, client.latest(f, source.id, "DELETE")).decoded<ActivityEntryDto>()
        assertEquals(sourceV2.version + 1, SourceService.listSources(f.treeId, owner).single().version)

        val event = EventService.createEvent(f.treeId, owner, CreateEventRequest(personId = f.id("loner"), type = "DEATH", date = "2000"))
        val eventV2 = EventService.updateEvent(
            f.treeId, EventId(event.id), owner,
            UpdateEventRequest(personId = f.id("loner"), type = "DEATH", date = "2001", version = event.version),
        )
        EventService.deleteEvent(f.treeId, EventId(event.id), owner, listOf(eventV2.version.toString()))
        client.revert(f, client.latest(f, event.id, "DELETE")).decoded<ActivityEntryDto>()
        assertEquals(eventV2.version + 1, EventService.listEventsForPerson(f.treeId, PersonId(f.id("loner")), owner).single().version)

        val union = UnionService.createUnion(f.treeId, owner, CreateUnionRequest(f.id("loner"), f.id("kid"), "PARTNERS"))
        val unionV2 = UnionService.updateUnion(
            f.treeId, UnionId(union.id), owner,
            UpdateUnionRequest(union.partner1Id, union.partner2Id, "MARRIED", version = union.version),
        )
        UnionService.deleteUnion(f.treeId, UnionId(union.id), owner, listOf(unionV2.version.toString()))
        client.revert(f, client.latest(f, union.id, "DELETE")).decoded<ActivityEntryDto>()
        assertEquals(unionV2.version + 1, UnionService.listUnions(f.treeId, owner).single { it.id == union.id }.version)
    }

    @Test
    fun `a person retired by a merge isn't restored`() = api {
        val f = newFamily()
        val a = PersonService.createPerson(f.treeId, Actor.OWNER.id, CreatePersonRequest("Dup", sex = "UNKNOWN", isLiving = false)).first
        val b = PersonService.createPerson(f.treeId, Actor.OWNER.id, CreatePersonRequest("Dup", sex = "UNKNOWN", isLiving = false)).first
        PersonMergeService.merge(f.treeId, Actor.OWNER.id, MergePeopleRequest(a.id.value, a.version, b.id.value, b.version, emptyMap()))
        val deletion = client.latest(f, b.id.value, "DELETE")
        assertEquals(RevertStatus.UNSUPPORTED.name, deletion.revert)
        client.revert(f, deletion).expectError(HttpStatusCode.Conflict, "This change can't be reverted", "merged away")
    }

    @Test
    fun `union and child-link changes revert through the union writes`() = api {
        val f = newFamily()
        val union = UnionService.listUnions(f.treeId, Actor.OWNER.id).single()
        UnionService.updateUnion(
            f.treeId, UnionId(union.id), Actor.OWNER.id,
            UpdateUnionRequest(union.partner1Id, union.partner2Id, "DIVORCED", startDate = "1975", endDate = "1990", version = union.version),
        )
        client.revert(f, client.latest(f, union.id, "UPDATE")).decoded<ActivityEntryDto>()
        val back = UnionService.listUnions(f.treeId, Actor.OWNER.id).single()
        assertEquals("MARRIED", back.type)
        assertNull(back.endReason)
        assertEquals("1975", back.startDate?.value)
        assertNull(back.endDate)

        // Unlinking the child, then restoring the link with its relation.
        val link = "${f.union}:${f.id("kid")}"
        val unlink = client.revert(f, client.latest(f, link, "CREATE")).decoded<ActivityEntryDto>()
        assertEquals(0, count("select count(*) from union_child where union_id = ?", UUID.fromString(f.union)))
        client.revert(f, unlink).decoded<ActivityEntryDto>()
        assertEquals(relationTo("BIRTH", f.id("mum"), f.id("dad")), UnionService.listUnions(f.treeId, Actor.OWNER.id).single().children.single().parents)

        // The union's creation is superseded by its updates; once deleted, it is restored with its ID.
        assertEquals(RevertStatus.SUPERSEDED.name, client.latest(f, f.union, "CREATE").revert)
        suspend fun removeKid() = UnionService.deleteChild(f.treeId, UnionId(f.union), PersonId(f.id("kid")), Actor.OWNER.id, listOf(
            UnionService.listUnions(f.treeId, Actor.OWNER.id).single().children.single().version.toString(),
        ))
        // FT-120: *Remove from family* is undone by restoring the link; both people stayed throughout.
        removeKid()
        assertEquals(2, count("select count(*) from person where id in (?, ?)", UUID.fromString(f.id("kid")), UUID.fromString(f.id("mum"))))
        client.revert(f, client.latest(f, link, "DELETE")).decoded<ActivityEntryDto>()
        assertEquals(relationTo("BIRTH", f.id("mum"), f.id("dad")), UnionService.listUnions(f.treeId, Actor.OWNER.id).single().children.single().parents)
        removeKid()
        val current = UnionService.listUnions(f.treeId, Actor.OWNER.id).single()
        UnionService.deleteUnion(f.treeId, UnionId(current.id), Actor.OWNER.id, listOf(current.version.toString()))
        client.revert(f, client.latest(f, f.union, "DELETE")).decoded<ActivityEntryDto>()
        val restored = UnionService.listUnions(f.treeId, Actor.OWNER.id).single()
        assertEquals(f.union, restored.id)
        assertEquals(setOf(f.id("mum"), f.id("dad")), setOfNotNull(restored.partner1Id, restored.partner2Id))
    }

    /**
     * FT-140: audit snapshots are immutable, so one written before ISO dates holds the old
     * written form. Test only: this rewrites an entry's snapshot into that form.
     */
    private fun legacySnapshot(entryId: String, key: String, text: String) {
        val id = UUID.fromString(entryId)
        val before = json.parseToJsonElement(dataSource.query("select before_json from audit_log where id = ?", id)!!).jsonObject
        val legacy = JsonObject(before + (key to JsonObject(mapOf("displayText" to JsonPrimitive(text), "earliestIso" to JsonNull, "latestIso" to JsonNull))))
        dataSource.query("update audit_log set before_json = ? where id = ? returning id", legacy.toString(), id)
    }

    @Test
    fun `a snapshot written before ISO dates reverts through the converter, and an unreadable one isn't offered`() = api {
        val f = newFamily()
        val owner = Actor.OWNER.id
        val event = EventService.createEvent(f.treeId, owner, CreateEventRequest(personId = f.id("kid"), type = "BIRTH", date = "1980"))
        val updated = EventService.updateEvent(
            f.treeId, EventId(event.id), owner,
            UpdateEventRequest(personId = f.id("kid"), type = "BIRTH", date = "1981", version = event.version),
        )
        legacySnapshot(client.latest(f, event.id, "UPDATE").id, "date", "abt 1980")
        val update = client.latest(f, event.id, "UPDATE")
        assertEquals(RevertStatus.AVAILABLE.name, update.revert)
        client.revert(f, update).decoded<ActivityEntryDto>()
        assertEquals("1980~", EventService.listEventsForPerson(f.treeId, PersonId(f.id("kid")), owner).single().date?.value, "written back in ISO form")

        val current = EventService.listEventsForPerson(f.treeId, PersonId(f.id("kid")), owner).single()
        EventService.updateEvent(
            f.treeId, EventId(event.id), owner,
            UpdateEventRequest(personId = f.id("kid"), type = "BIRTH", date = "1982", version = current.version),
        )
        legacySnapshot(client.latest(f, event.id, "UPDATE").id, "date", "sometime in spring")
        val unreadable = client.latest(f, event.id, "UPDATE")
        assertEquals(RevertStatus.UNSUPPORTED.name, unreadable.revert, "no Revert offered")
        client.revert(f, unreadable).expectError(HttpStatusCode.Conflict, "This change can't be reverted", "unreadable snapshot date")
        assertEquals("1982", EventService.listEventsForPerson(f.treeId, PersonId(f.id("kid")), owner).single().date?.value, "nothing changed")
        assertEquals(updated.id, event.id)
    }

    @Test
    fun `a child-link entry written before per-parent relationships isn't offered and its revert is refused`() = api {
        val f = newFamily()
        val owner = Actor.OWNER.id
        val link = "${f.union}:${f.id("kid")}"
        val kid = UnionService.listUnions(f.treeId, owner).single().children.single()
        UnionService.updateChild(
            f.treeId, UnionId(f.union), PersonId(f.id("kid")), owner,
            UpdateUnionChildRequest(relationTo("ADOPTED", f.id("mum")), kid.version),
        )
        val update = client.latest(f, link, "UPDATE")
        assertEquals(RevertStatus.AVAILABLE.name, update.revert)
        // The same entry as FT-111's family-level shape wrote it: a relation and no entries.
        val id = UUID.fromString(update.id)
        fun legacy(column: String) {
            val snapshot = json.parseToJsonElement(dataSource.query("select $column from audit_log where id = ?", id)!!).jsonObject
            val children = snapshot.getValue("children").jsonArray.map { child ->
                JsonObject(child.jsonObject - "parents" + ("relation" to JsonPrimitive("BIRTH")))
            }
            dataSource.query("update audit_log set $column = ? where id = ? returning id", JsonObject(snapshot + ("children" to JsonArray(children))).toString(), id)
        }
        legacy("before_json")
        legacy("after_json")
        val old = client.latest(f, link, "UPDATE")
        assertEquals(RevertStatus.UNSUPPORTED.name, old.revert, "no Revert offered")
        client.revert(f, old).expectError(HttpStatusCode.Conflict, "This change can't be reverted", "family-level snapshot")
        assertEquals(
            listOf(ParentRelationDto(f.id("mum"), "ADOPTED")),
            UnionService.listUnions(f.treeId, owner).single().children.single().parents,
            "nothing changed",
        )
    }

    @Test
    fun `events, places, sources and citations revert, and a vanished reference is a 409`() = api {
        val f = newFamily()
        val owner = Actor.OWNER.id
        val place = PlaceService.createPlace(f.treeId, owner, CreatePlaceRequest("Madrid", hierarchy = "Spain"))
        val event = EventService.createEvent(f.treeId, owner, CreateEventRequest(personId = f.id("kid"), type = "BIRTH", date = "1980~", placeId = place.id))
        EventService.updateEvent(
            f.treeId, EventId(event.id), owner,
            UpdateEventRequest(personId = f.id("kid"), type = "BIRTH", date = "1981", placeId = null, notes = "n", version = event.version),
        )
        client.revert(f, client.latest(f, event.id, "UPDATE")).decoded<ActivityEntryDto>()
        val back = EventService.listEventsForPerson(f.treeId, PersonId(f.id("kid")), owner).single()
        assertEquals("1980~", back.date?.value)
        assertEquals(place.id, back.place?.id)
        assertNull(back.notes)

        PlaceService.updatePlace(f.treeId, PlaceId(place.id), owner, UpdatePlaceRequest("Madrid, ES", null, 40.4, -3.7, place.version))
        client.revert(f, client.latest(f, place.id, "UPDATE")).decoded<ActivityEntryDto>()
        val placeBack = PlaceService.listPlaces(f.treeId, owner).single()
        assertEquals(listOf<Any?>("Madrid", "Spain", null), listOf(placeBack.name, placeBack.hierarchy, placeBack.latitude))

        val source = SourceService.createSource(f.treeId, owner, CreateSourceRequest("Parish book", "CHURCH_RECORD", date = "1980"))
        SourceService.updateSource(f.treeId, SourceId(source.id), owner, UpdateSourceRequest("Parish register", "CHURCH_RECORD", author = "Fr. A", version = source.version))
        client.revert(f, client.latest(f, source.id, "UPDATE")).decoded<ActivityEntryDto>()
        val sourceBack = SourceService.listSources(f.treeId, owner).single()
        assertEquals(listOf("Parish book", null, "1980"), listOf(sourceBack.title, sourceBack.author, sourceBack.date?.value))

        val citation = CitationService.createCitation(f.treeId, owner, CreateCitationRequest(source.id, "EVENT", event.id, page = "p. 4", confidence = 2))
        val uncited = client.revert(f, client.latest(f, citation.id, "CREATE")).decoded<ActivityEntryDto>()
        assertEquals(0, count("select count(*) from citation where id = ?", UUID.fromString(citation.id)))
        client.revert(f, uncited).decoded<ActivityEntryDto>()
        val recited = CitationService.listCitations(f.treeId, com.moxietech.family_tree.server.sources.CitationTargetKind.EVENT, event.id, owner).single()
        assertEquals(listOf(citation.id, "p. 4", 2), listOf(recited.id, recited.page, recited.confidence))

        // The event's place is deleted after the event was: restoring the event is a 409.
        client.revert(f, client.latest(f, citation.id, "CREATE")).decoded<ActivityEntryDto>()
        val current = EventService.listEventsForPerson(f.treeId, PersonId(f.id("kid")), owner).single()
        EventService.deleteEvent(f.treeId, EventId(event.id), owner, listOf(current.version.toString()))
        PlaceService.deletePlace(f.treeId, PlaceId(place.id), owner, listOf(placeBack.version.toString()))
        val before = state(f)
        client.revert(f, client.latest(f, event.id, "DELETE")).expectError(HttpStatusCode.Conflict, ActivityService.GONE_MESSAGE, "gone place")
        assertEquals(before, state(f))

        // Restoring the place, then the event, brings both back with their IDs.
        client.revert(f, client.latest(f, place.id, "DELETE")).decoded<ActivityEntryDto>()
        client.revert(f, client.latest(f, event.id, "DELETE")).decoded<ActivityEntryDto>()
        val restored = EventService.listEventsForPerson(f.treeId, PersonId(f.id("kid")), owner).single()
        assertEquals(event.id, restored.id)
        assertEquals(place.id, restored.place?.id)
    }

    @Test
    fun `two reverts of the same entry apply once`() = api {
        val f = newFamily()
        rename(f, "loner", "Solo")
        val entry = client.latest(f, f.id("loner"), "UPDATE")
        val statuses = coroutineScope {
            listOf(async { client.revert(f, entry).status }, async { client.revert(f, entry).status }).map { it.await() }
        }
        assertEquals(listOf(HttpStatusCode.OK, HttpStatusCode.Conflict), statuses.sortedBy { it.value })
        assertEquals("loner", person(f, "loner").givenNames)
        assertNotNull(client.all(f).singleOrNull { it.revertsEntryId == entry.id })
    }
}
