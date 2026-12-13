package com.moxietech.family_tree.server.graph

import com.moxietech.family_tree.server.toEveryParent
import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.moxietech.family_tree.api.AddUnionChildRequest
import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.api.ApproveProposalRequest
import com.moxietech.family_tree.api.ChangeProposalDto
import com.moxietech.family_tree.api.CreateEventRequest
import com.moxietech.family_tree.api.CreateGrantRequest
import com.moxietech.family_tree.api.CreatePersonRequest
import com.moxietech.family_tree.api.CreatePersonResponse
import com.moxietech.family_tree.api.CreateUnionRequest
import com.moxietech.family_tree.api.EventDto
import com.moxietech.family_tree.api.LifeEventChange
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.SavePersonRequest
import com.moxietech.family_tree.api.SavePersonResponse
import com.moxietech.family_tree.api.UpdatePersonRequest
import com.moxietech.family_tree.domain.Account
import com.moxietech.family_tree.domain.Locale
import com.moxietech.family_tree.domain.MembershipStatus
import com.moxietech.family_tree.domain.PersonId
import com.moxietech.family_tree.domain.TreeId
import com.moxietech.family_tree.domain.UnionId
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
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.AfterClass
import org.junit.BeforeClass
import org.junit.ClassRule
import org.junit.Test
import org.testcontainers.containers.PostgreSQLContainer
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

/**
 * FT-132: optional birth and death dates on person create and the one-unit person save
 * (`PUT …/people/{id}/with-life-dates`), over HTTP through the production routes against
 * PostgreSQL 16.
 *
 * Every test builds its own tree (people marked * are living; the owner created everyone):
 *
 *   mum + dad      ->  me*
 *   aunt + uncle   ->  cousin
 *   out                         (no relationships)
 *
 * CONTRIBUTOR is linked to `me` (home branch: mum, dad, me) with a CONTRIBUTOR grant on
 * aunt's descendants (aunt, cousin), so `out` is outside their branches. OTHER_OWNER owns
 * another tree.
 */
class PersonLifeDatesTest {

    private enum class Actor(val email: String) {
        OWNER("ft132-owner@example.com"),
        CONTRIBUTOR("ft132-contributor@example.com"),
        OTHER_OWNER("ft132-other-owner@example.com"),
    }

    companion object {
        @JvmField
        @ClassRule
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")

        private const val TEST_SECRET = "person-life-dates-test-only"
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
        fun id(label: String) = people.getValue(label)
        val path get() = "/api/v1/trees/$tree"
        val treeId get() = TreeId(tree)
        val treeUuid get() = Uuid.parse(tree)
    }

    private suspend fun newFamily(): Family {
        val owner = Actor.OWNER.id
        val f = Family(TreeService.createTree(owner, "FT-132 family").id.value)
        for (label in listOf("mum", "dad", "me", "aunt", "uncle", "cousin", "out")) {
            f.people[label] = PersonService.createPerson(
                f.treeId, owner, CreatePersonRequest(givenNames = label, sex = "UNKNOWN", isLiving = label == "me"),
            ).first.id.value
        }
        suspend fun union(a: String, b: String, kid: String) {
            val union = UnionService.createUnion(f.treeId, owner, CreateUnionRequest(f.id(a), f.id(b), "MARRIED"))
            UnionService.addChild(f.treeId, UnionId(union.id), owner, AddUnionChildRequest(f.id(kid), union.toEveryParent("BIRTH")))
        }
        union("mum", "dad", "me")
        union("aunt", "uncle", "cousin")
        MembershipRepository.insert(f.treeUuid, Actor.CONTRIBUTOR.uuid, Uuid.parse(f.id("me")), MembershipStatus.ACTIVE)
        GrantService.createGrant(f.treeId, owner, CreateGrantRequest(Actor.CONTRIBUTOR.id.value, "CONTRIBUTOR", f.id("aunt"), "DESCENDANTS"))
        return f
    }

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
                eventRoutes(settings)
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

    private suspend fun HttpResponse.expectCode(status: HttpStatusCode, code: String?, context: String) {
        val body = bodyAsText()
        assertEquals(status, this.status, "$context: $body")
        assertEquals(code, json.decodeFromString<ApiErrorResponse>(body).code, "$context: $body")
    }

    private suspend fun HttpClient.create(f: Family, actor: Actor, request: CreatePersonRequest): HttpResponse =
        send(HttpMethod.Post, "${f.path}/people", actor, encode(request))

    private suspend fun HttpClient.save(f: Family, actor: Actor, person: String, request: SavePersonRequest): HttpResponse =
        send(HttpMethod.Put, "${f.path}/people/$person/with-life-dates", actor, encode(request))

    private suspend fun HttpClient.person(f: Family, person: String): PersonDto =
        send(HttpMethod.Get, "${f.path}/people/$person", Actor.OWNER).decoded()

    private suspend fun HttpClient.events(f: Family, person: String): List<EventDto> =
        send(HttpMethod.Get, "${f.path}/people/$person/events", Actor.OWNER).decoded()

    private suspend fun HttpClient.lifeDates(f: Family, person: String): Map<String, List<String?>> =
        events(f, person).groupBy({ it.type }, { it.date?.value })

    private suspend fun HttpClient.edit(f: Family, person: String, change: (UpdatePersonRequest) -> UpdatePersonRequest = { it }): UpdatePersonRequest {
        val current = person(f, person)
        return change(
            UpdatePersonRequest(
                givenNames = current.givenNames,
                surnamePaternal = current.surnamePaternal,
                surnameMaternal = current.surnameMaternal,
                sex = current.sex,
                isLiving = current.isLiving,
                bio = current.bio,
                version = current.version,
            ),
        )
    }

    private fun addEvent(f: Family, person: String, type: String, date: String?): EventDto =
        kotlinx.coroutines.runBlocking {
            EventService.createEvent(f.treeId, Actor.OWNER.id, CreateEventRequest(personId = f.id(person), type = type, date = date))
        }

    private fun count(sql: String, vararg args: Any?): Long = dataSource.query(sql, *args)!!.toLong()

    /** People, events (with versions), audit entries and proposals of the tree. */
    private fun state(f: Family): List<Long> {
        val tree = UUID.fromString(f.tree)
        return listOf(
            "select count(*) from person where tree_id = ?",
            "select coalesce(sum(version), 0) from person where tree_id = ?",
            "select count(*) from event where tree_id = ?",
            "select coalesce(sum(version), 0) from event where tree_id = ?",
            "select count(*) from audit_log where tree_id = ?",
            "select count(*) from change_proposal where tree_id = ?",
        ).map { count(it, tree) }
    }

    private fun newRequestId() = Uuid.random().toString()

    // --- Create ----------------------------------------------------------------------------

    @Test
    fun `a new person's life dates are saved as audited events in the same transaction`() = api {
        val f = newFamily()
        val created = client.create(
            f,
            Actor.OWNER,
            CreatePersonRequest(givenNames = "Rosa", sex = "FEMALE", isLiving = false, birthDate = "1890~", deathDate = "[1960..1965]"),
        ).decoded<CreatePersonResponse>(HttpStatusCode.Created)
        val id = created.person.id
        assertEquals(mapOf("BIRTH" to listOf("1890~"), "DEATH" to listOf("[1960..1965]")), client.lifeDates(f, id))
        assertEquals(1, count("select count(*) from audit_log where tree_id = ? and entity_type = 'Person' and entity_id = ?", f.treeUuid.toJava(), id))
        assertEquals(2, count("select count(*) from audit_log where tree_id = ? and entity_type = 'Event'", f.treeUuid.toJava()))

        // No dates: no events. Deceased with an unknown death date: no death event either.
        val plain = client.create(f, Actor.OWNER, CreatePersonRequest(givenNames = "Ana", sex = "FEMALE", isLiving = false))
            .decoded<CreatePersonResponse>(HttpStatusCode.Created)
        assertEquals(emptyMap(), client.lifeDates(f, plain.person.id))

        // A contributor's new person gets its events too (their own unattached creation).
        val theirs = client.create(f, Actor.CONTRIBUTOR, CreatePersonRequest(givenNames = "Kid", sex = "UNKNOWN", isLiving = true, birthDate = "2020-02-29"))
            .decoded<CreatePersonResponse>(HttpStatusCode.Created)
        assertEquals(mapOf("BIRTH" to listOf("2020-02-29")), client.lifeDates(f, theirs.person.id))
    }

    @Test
    fun `refused creates write nothing`() = api {
        val f = newFamily()
        val before = state(f)
        client.create(f, Actor.OWNER, CreatePersonRequest(givenNames = "x", sex = "UNKNOWN", isLiving = true, deathDate = "1990"))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.DEATH_RECORDED, "living with a death date")
        client.create(f, Actor.OWNER, CreatePersonRequest(givenNames = "x", sex = "UNKNOWN", isLiving = false, birthDate = "1950", deathDate = "1940"))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.LIFE_DATES_OUT_OF_ORDER, "birth after death")
        client.create(f, Actor.OWNER, CreatePersonRequest(givenNames = "x", sex = "UNKNOWN", isLiving = false, birthDate = "1950-02-30"))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.INVALID_DATE, "impossible date")
        assertEquals(before, state(f))
        // Overlapping uncertain dates are possible, so they save.
        client.create(f, Actor.OWNER, CreatePersonRequest(givenNames = "x", sex = "UNKNOWN", isLiving = false, birthDate = "1890~", deathDate = "1889"))
            .decoded<CreatePersonResponse>(HttpStatusCode.Created)
    }

    @Test
    fun `a repeated create returns the same person and never duplicates events`() = api {
        val f = newFamily()
        val request = CreatePersonRequest(givenNames = "Rosa", sex = "FEMALE", isLiving = false, birthDate = "1890", requestId = newRequestId())
        val first = client.create(f, Actor.OWNER, request).decoded<CreatePersonResponse>(HttpStatusCode.Created)
        val after = state(f)
        val again = client.create(f, Actor.OWNER, request).decoded<CreatePersonResponse>(HttpStatusCode.Created)
        assertEquals(first.person.id, again.person.id)
        assertEquals(after, state(f))

        client.create(f, Actor.OWNER, request.copy(birthDate = "1891"))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.REQUEST_ID_REUSED, "another body")

        // Once the person is gone, the request is never applied again.
        val events = client.events(f, first.person.id)
        events.forEach { EventService.deleteEvent(f.treeId, com.moxietech.family_tree.domain.EventId(it.id), Actor.OWNER.id, listOf(it.version.toString())) }
        PersonService.deletePerson(f.treeId, PersonId(first.person.id), Actor.OWNER.id, listOf(first.person.version.toString()))
        client.create(f, Actor.OWNER, request).expectCode(HttpStatusCode.Conflict, ApiErrorCodes.REQUEST_ALREADY_APPLIED, "deleted since")
    }

    // --- Save -----------------------------------------------------------------------------

    @Test
    fun `a save changes the person and their life events as one unit`() = api {
        val f = newFamily()
        val death = addEvent(f, "mum", "DEATH", "1990")
        val audits = count("select count(*) from audit_log where tree_id = ?", f.treeUuid.toJava())
        val saved = client.save(
            f,
            Actor.OWNER,
            f.id("mum"),
            SavePersonRequest(
                person = client.edit(f, f.id("mum")) { it.copy(givenNames = "Mother") },
                birth = LifeEventChange(date = "1920-05"),
                death = LifeEventChange(eventId = death.id, version = death.version, date = "1991"),
            ),
        ).decoded<SavePersonResponse>()
        assertEquals("Mother", saved.person.givenNames)
        assertEquals(emptyList(), saved.queued)
        assertEquals(mapOf("BIRTH" to listOf("1920-05"), "DEATH" to listOf("1991")), client.lifeDates(f, f.id("mum")))
        // One audit entry per changed record.
        assertEquals(audits + 3, count("select count(*) from audit_log where tree_id = ?", f.treeUuid.toJava()))

        // Nothing changed: nothing written, the version still checked.
        val unchanged = state(f)
        client.save(f, Actor.OWNER, f.id("mum"), SavePersonRequest(person = client.edit(f, f.id("mum")))).decoded<SavePersonResponse>()
        assertEquals(unchanged, state(f))
        client.save(f, Actor.OWNER, f.id("mum"), SavePersonRequest(person = client.edit(f, f.id("mum")) { it.copy(version = 1) }))
            .expectCode(HttpStatusCode.Conflict, null, "stale person")

        // Clearing a date keeps the event (and its place and notes).
        val stored = client.events(f, f.id("mum")).single { it.type == "DEATH" }
        client.save(
            f,
            Actor.OWNER,
            f.id("mum"),
            SavePersonRequest(person = client.edit(f, f.id("mum")), death = LifeEventChange(eventId = stored.id, version = stored.version, date = null)),
        ).decoded<SavePersonResponse>()
        assertEquals(listOf(null), client.lifeDates(f, f.id("mum"))["DEATH"])
    }

    @Test
    fun `a failing part rolls the whole save back`() = api {
        val f = newFamily()
        val death = addEvent(f, "mum", "DEATH", "1990")
        val other = addEvent(f, "dad", "DEATH", "1980")
        val before = state(f)
        val rename = client.edit(f, f.id("mum")) { it.copy(givenNames = "Mother") }
        client.save(f, Actor.OWNER, f.id("mum"), SavePersonRequest(rename, death = LifeEventChange(eventId = death.id, version = death.version + 1, date = "1991")))
            .expectCode(HttpStatusCode.Conflict, null, "stale event")
        client.save(f, Actor.OWNER, f.id("mum"), SavePersonRequest(rename, death = LifeEventChange(eventId = other.id, version = other.version, date = "1991")))
            .expectCode(HttpStatusCode.NotFound, null, "another person's event")
        client.save(f, Actor.OWNER, f.id("mum"), SavePersonRequest(rename, birth = LifeEventChange(date = "1990-13")))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.INVALID_DATE, "invalid birth date")
        client.save(f, Actor.OWNER, f.id("mum"), SavePersonRequest(rename, birth = LifeEventChange(date = "1995")))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.LIFE_DATES_OUT_OF_ORDER, "birth after the recorded death")
        client.save(f, Actor.OWNER, f.id("mum"), SavePersonRequest(rename, birth = LifeEventChange(date = null)))
            .expectCode(HttpStatusCode.BadRequest, null, "new event without a date")
        assertEquals(before, state(f))
        assertEquals("mum", client.person(f, f.id("mum")).givenNames)

        // Another tree's person is the generic 404.
        val elsewhere = TreeService.createTree(Actor.OTHER_OWNER.id, "Elsewhere").id.value
        client.send(HttpMethod.Put, "/api/v1/trees/$elsewhere/people/${f.id("mum")}/with-life-dates", Actor.OTHER_OWNER, encode(SavePersonRequest(rename)))
            .expectCode(HttpStatusCode.NotFound, null, "cross-tree")
    }

    @Test
    fun `marking someone living needs their recorded death removed in the same save`() = api {
        val f = newFamily()
        val death = addEvent(f, "dad", "DEATH", "1990")
        val before = state(f)
        val living = client.edit(f, f.id("dad")) { it.copy(isLiving = true) }
        client.save(f, Actor.OWNER, f.id("dad"), SavePersonRequest(living))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.DEATH_RECORDED, "death still recorded")
        client.save(f, Actor.OWNER, f.id("dad"), SavePersonRequest(living, death = LifeEventChange(eventId = death.id, version = death.version, date = "1991")))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.DEATH_RECORDED, "a death date for a living person")
        assertEquals(before, state(f))

        val saved = client.save(f, Actor.OWNER, f.id("dad"), SavePersonRequest(living, death = LifeEventChange(eventId = death.id, version = death.version, remove = true)))
            .decoded<SavePersonResponse>()
        assertTrue(saved.person.isLiving)
        assertEquals(emptyMap(), client.lifeDates(f, f.id("dad")))
    }

    @Test
    fun `an existing inconsistency doesn't block an unrelated edit`() = api {
        val f = newFamily()
        addEvent(f, "aunt", "BIRTH", "1950")
        addEvent(f, "aunt", "DEATH", "1940")
        // Two recorded births stay as they are; only the one chosen changes.
        val second = addEvent(f, "aunt", "BIRTH", "1930")
        client.save(f, Actor.OWNER, f.id("aunt"), SavePersonRequest(client.edit(f, f.id("aunt")) { it.copy(bio = "Notes") })).decoded<SavePersonResponse>()
        client.save(
            f,
            Actor.OWNER,
            f.id("aunt"),
            SavePersonRequest(client.edit(f, f.id("aunt")), birth = LifeEventChange(eventId = second.id, version = second.version, date = "1931")),
        ).decoded<SavePersonResponse>()
        assertEquals(listOf("1950", "1931"), client.lifeDates(f, f.id("aunt"))["BIRTH"].orEmpty().filterNotNull().sortedDescending())
    }

    // --- Authorization, proposals and retries ------------------------------------------------

    @Test
    fun `an out-of-branch save is queued part by part, and refused with sharing off`() {
        lateinit var f: Family
        lateinit var request: SavePersonRequest
        api(proposals = false) {
            f = newFamily()
            val death = addEvent(f, "out", "DEATH", "1990")
            request = SavePersonRequest(
                person = client.edit(f, f.id("out")) { it.copy(givenNames = "Outsider") },
                birth = LifeEventChange(date = "1920"),
                death = LifeEventChange(eventId = death.id, version = death.version, date = "1991"),
                requestId = newRequestId(),
            )
            val before = state(f)
            client.save(f, Actor.CONTRIBUTOR, f.id("out"), request).expectCode(HttpStatusCode.Forbidden, null, "sharing off")
            assertEquals(before, state(f))
        }
        api(proposals = true) {
            val before = state(f)
            val queued = client.save(f, Actor.CONTRIBUTOR, f.id("out"), request).decoded<SavePersonResponse>(HttpStatusCode.Accepted)
            assertEquals(listOf("UPDATE_PERSON", "CREATE_EVENT", "UPDATE_EVENT"), queued.queued.map { it.operation })
            assertEquals("out", queued.person.givenNames)
            // Only the proposals (and their audit entries) were written.
            val after = state(f)
            assertEquals(before.take(4), after.take(4))
            assertEquals(before[5] + 3, after[5])

            // A repeated delivery returns the same proposals.
            val again = client.save(f, Actor.CONTRIBUTOR, f.id("out"), request).decoded<SavePersonResponse>(HttpStatusCode.Accepted)
            assertEquals(queued.queued.map { it.id }, again.queued.map { it.id })
            assertEquals(after, state(f))

            // Each part is approved like any proposal.
            for (proposal in queued.queued) {
                client.send(HttpMethod.Post, "${f.path}/proposals/${proposal.id}/approve", Actor.OWNER, encode(ApproveProposalRequest(proposal.version)))
                    .decoded<ChangeProposalDto>()
            }
            assertEquals("Outsider", client.person(f, f.id("out")).givenNames)
            assertEquals(mapOf("BIRTH" to listOf("1920"), "DEATH" to listOf("1991")), client.lifeDates(f, f.id("out")))
        }
    }

    @Test
    fun `an in-branch save is live for a contributor and retry-safe`() = api {
        val f = newFamily()
        val request = SavePersonRequest(
            person = client.edit(f, f.id("mum")) { it.copy(givenNames = "Mother") },
            birth = LifeEventChange(date = "1920"),
            requestId = newRequestId(),
        )
        val saved = client.save(f, Actor.CONTRIBUTOR, f.id("mum"), request).decoded<SavePersonResponse>()
        assertEquals("Mother", saved.person.givenNames)
        val after = state(f)
        val again = client.save(f, Actor.CONTRIBUTOR, f.id("mum"), request).decoded<SavePersonResponse>()
        assertEquals(saved.person, again.person)
        assertEquals(after, state(f))
        assertEquals(mapOf("BIRTH" to listOf("1920")), client.lifeDates(f, f.id("mum")))
        client.save(f, Actor.CONTRIBUTOR, f.id("mum"), request.copy(birth = LifeEventChange(date = "1921")))
            .expectCode(HttpStatusCode.Conflict, ApiErrorCodes.REQUEST_ID_REUSED, "another body")
    }

    @Test
    fun `a repeated create shows the person as the caller may see them now`() = api {
        val f = newFamily()
        val request = CreatePersonRequest(givenNames = "Nina", sex = "FEMALE", isLiving = true, bio = "Typed by the contributor", requestId = newRequestId())
        val created = client.create(f, Actor.CONTRIBUTOR, request).decoded<CreatePersonResponse>(HttpStatusCode.Created)
        assertEquals("Typed by the contributor", created.person.bio)

        // The owner records something private about the living person afterwards.
        client.send(
            HttpMethod.Put, "${f.path}/people/${created.person.id}", Actor.OWNER,
            encode(client.edit(f, created.person.id) { it.copy(bio = "Owner's private note") }),
        ).decoded<PersonDto>()
        val read = client.send(HttpMethod.Get, "${f.path}/people/${created.person.id}", Actor.CONTRIBUTOR).decoded<PersonDto>()
        assertTrue(read.redacted)

        // Repeating the original create reveals no more than a read.
        val again = client.create(f, Actor.CONTRIBUTOR, request).decoded<CreatePersonResponse>(HttpStatusCode.Created)
        assertEquals(read, again.person)
        assertTrue("Owner's private note" !in encode(again))
    }

    @Test
    fun `a hidden person's stored dates never decide a save's result`() = api {
        val f = newFamily()
        // `me` is living and hidden from the contributor (the home branch reveals no one).
        addEvent(f, "me", "BIRTH", "2000")
        val shown = client.send(HttpMethod.Get, "${f.path}/people/${f.id("me")}", Actor.CONTRIBUTOR).decoded<PersonDto>()
        assertTrue(shown.redacted)
        val person = UpdatePersonRequest(
            givenNames = shown.givenNames,
            surnamePaternal = shown.surnamePaternal,
            surnameMaternal = shown.surnameMaternal,
            sex = shown.sex,
            isLiving = false,
            bio = shown.bio,
            version = shown.version,
        )
        // A guessed death before and after the hidden birth: the same answer.
        val answers = listOf("1900", "2020").map { guess ->
            val response = client.save(f, Actor.CONTRIBUTOR, f.id("me"), SavePersonRequest(person, death = LifeEventChange(date = guess)))
            response.status to response.decoded<SavePersonResponse>(response.status).queued.map { it.operation }
        }
        assertEquals(answers[0], answers[1])
        assertEquals(HttpStatusCode.Accepted to listOf("UPDATE_PERSON", "CREATE_EVENT"), answers[0])
        // Nor do their stored fields: a matching and a wrong guess of a private name get the same answer.
        val nina = PersonService.createPerson(f.treeId, Actor.OWNER.id, CreatePersonRequest(givenNames = "Nina", sex = "UNKNOWN", isLiving = true)).first
        val hiddenNina = client.send(HttpMethod.Get, "${f.path}/people/${nina.id.value}", Actor.CONTRIBUTOR).decoded<PersonDto>()
        assertTrue(hiddenNina.redacted)
        val guesses = listOf("Nina", "Marta").map { guess ->
            val guessed = UpdatePersonRequest(givenNames = guess, sex = "UNKNOWN", isLiving = true, version = hiddenNina.version)
            val response = client.save(f, Actor.CONTRIBUTOR, nina.id.value, SavePersonRequest(guessed))
            response.status to response.decoded<SavePersonResponse>(response.status).queued.map { it.operation }
        }
        assertEquals(guesses[0], guesses[1])
        assertEquals(HttpStatusCode.Accepted to listOf("UPDATE_PERSON"), guesses[0])
        assertEquals("Nina", client.person(f, nina.id.value).givenNames)

        // A conflict within the request itself is still refused: it reveals nothing stored.
        client.save(f, Actor.CONTRIBUTOR, f.id("me"), SavePersonRequest(person, birth = LifeEventChange(date = "1990"), death = LifeEventChange(date = "1950")))
            .expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.LIFE_DATES_OUT_OF_ORDER, "own dates")
    }

    @Test
    fun `concurrent saves of a birth and a death can't both pass against the old dates`() = api {
        val f = newFamily()
        val birth = addEvent(f, "out", "BIRTH", "1900")
        val death = addEvent(f, "out", "DEATH", "2000")
        val person = client.edit(f, f.id("out"))
        val laterBirth = SavePersonRequest(person, birth = LifeEventChange(birth.id, birth.version, date = "1970"))
        val earlierDeath = SavePersonRequest(person, death = LifeEventChange(death.id, death.version, date = "1950"))

        fun waiting(): Long = count("select count(*) from pg_stat_activity where datname = current_database() and wait_event_type = 'Lock'")
        suspend fun awaitWaiting(n: Long) {
            val until = System.currentTimeMillis() + 15_000
            while (waiting() < n) {
                check(System.currentTimeMillis() < until) { "expected $n waiting statements" }
                kotlinx.coroutines.delay(25)
            }
        }

        dataSource.connection.use { holder ->
            holder.autoCommit = false
            // Holds the birth row so the first save waits after validating.
            holder.prepareStatement("select id from event where id = ? for update").use {
                it.setObject(1, UUID.fromString(birth.id))
                it.executeQuery().close()
            }
            kotlinx.coroutines.coroutineScope {
                val first = async { client.save(f, Actor.OWNER, f.id("out"), laterBirth) }
                awaitWaiting(1)
                val second = async { client.save(f, Actor.OWNER, f.id("out"), earlierDeath) }
                awaitWaiting(2)
                holder.rollback()
                first.await().decoded<SavePersonResponse>()
                second.await().expectCode(HttpStatusCode.BadRequest, ApiErrorCodes.LIFE_DATES_OUT_OF_ORDER, "validated against the new birth")
            }
        }
        assertEquals(mapOf("BIRTH" to listOf("1970"), "DEATH" to listOf("2000")), client.lifeDates(f, f.id("out")))
    }

    private fun Uuid.toJava(): UUID = UUID.fromString(toString())
}
