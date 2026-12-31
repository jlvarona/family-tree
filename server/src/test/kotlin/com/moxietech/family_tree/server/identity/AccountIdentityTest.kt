package com.moxietech.family_tree.server.identity

import kotlinx.serialization.json.Json
import com.moxietech.family_tree.api.AccountDto
import io.ktor.http.contentType
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.put
import com.moxietech.family_tree.domain.Locale
import com.moxietech.family_tree.module
import com.moxietech.family_tree.server.config.AppDatabase
import com.moxietech.family_tree.server.config.DEFAULT_API_AUDIENCE
import com.moxietech.family_tree.server.config.DatabaseConfig
import com.moxietech.family_tree.server.config.DatabaseSettings
import com.moxietech.family_tree.server.config.OidcSettings
import com.moxietech.family_tree.server.config.TestJwks
import com.moxietech.family_tree.server.identity.IdentityTestApi.accountsWithIdentity
import com.moxietech.family_tree.server.identity.IdentityTestApi.createPlace
import com.moxietech.family_tree.server.identity.IdentityTestApi.createTree
import com.moxietech.family_tree.server.identity.IdentityTestApi.getTree
import com.moxietech.family_tree.server.identity.IdentityTestApi.me
import com.moxietech.family_tree.server.identity.IdentityTestApi.query
import com.moxietech.family_tree.server.identity.IdentityTestApi.treeIds
import com.zaxxer.hikari.HikariDataSource
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.junit.AfterClass
import org.junit.BeforeClass
import org.junit.ClassRule
import org.junit.Test
import org.testcontainers.containers.PostgreSQLContainer
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * FT-003 acceptance through the production module and verifier ([module] with
 * a controlled JWKS) against a disposable Postgres: the verified issuer and
 * subject select the account; email is profile data.
 */
class AccountIdentityTest {

    companion object {
        @JvmField
        @ClassRule
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")

        private const val ISSUER = "http://keycloak.test/realms/family-tree"

        private lateinit var dataSource: HikariDataSource
        private lateinit var jwks: TestJwks

        @JvmStatic
        @BeforeClass
        fun setUp() {
            dataSource = DatabaseConfig.createDataSource(
                DatabaseSettings(jdbcUrl = postgres.jdbcUrl, user = postgres.username, password = postgres.password),
            )
            DatabaseConfig.migrate(dataSource)
            DatabaseConfig.connectExposed(dataSource)
            AppDatabase.init(dataSource)
            jwks = TestJwks()
        }

        @JvmStatic
        @AfterClass
        fun tearDown() {
            if (::jwks.isInitialized) jwks.close()
            if (::dataSource.isInitialized) dataSource.close()
        }
    }

    private val settings get() = OidcSettings(issuer = ISSUER, jwksUri = jwks.jwksUri, audience = DEFAULT_API_AUDIENCE)

    /** A Keycloak-shaped access token for [subject], currently using [email]. */
    private fun token(subject: String, email: String) = jwks.accessToken(ISSUER, email = email) { withSubject(subject) }

    /** FT-161: one issued [secondsAgo], with the person's name and whether the address is verified. */
    private fun profileToken(subject: String, email: String, name: String?, secondsAgo: Long, verified: Boolean = true) =
        profileToken(subject, email, name, java.time.Instant.now().minusSeconds(secondsAgo), verified)

    private fun profileToken(subject: String, email: String, name: String?, issuedAt: java.time.Instant, verified: Boolean = true) =
        jwks.accessToken(ISSUER, email = email) {
            withSubject(subject)
            withIssuedAt(issuedAt)
            withClaim("email_verified", verified)
            if (name != null) withClaim("name", name)
        }

    private fun auditRows(accountId: String): String? = dataSource.query(
        "select string_agg(field || ':' || before_value || '>' || after_value, ' ' order by at, field) from account_audit where account_id = ?",
        java.util.UUID.fromString(accountId),
    )

    @Test
    fun `a new name and address replace the stored ones and nothing else`() = testApplication {
        application { module(settings) }
        val old = profileToken("ft161-ana", "ana@old.example", "Ana Old", secondsAgo = 100)
        val account = client.me(old)
        assertEquals(listOf("Ana Old", "ana@old.example", "true"), listOf(account.displayName, account.email, "${account.emailVerified}"))
        client.setDateFormat(old, """{"dateFormat":"MONTH_NAME"}""")
        val tree = client.createTree(old, "Ana family")
        val treeId = java.util.UUID.fromString(tree.id)
        val person = client.post("/api/v1/trees/${tree.id}/people") {
            header(HttpHeaders.Authorization, "Bearer $old")
            contentType(ContentType.Application.Json)
            setBody("""{"givenNames":"Ana","surnamePaternal":"Linked","sex":"FEMALE","isLiving":true}""")
        }
        assertEquals(HttpStatusCode.Created, person.status, person.bodyAsText())
        dataSource.connection.use { it.createStatement().executeUpdate("update membership set person_id = (select id from person where tree_id = '$treeId') where tree_id = '$treeId'") }
        fun linked() = dataSource.query("select m::text || p::text from membership m join person p on p.id = m.person_id where m.tree_id = ?", treeId)
        val access = linked()

        val changed = client.me(profileToken("ft161-ana", "ana@new.example", "Ana New", secondsAgo = 50, verified = false))
        assertEquals(account.copy(displayName = "Ana New", email = "ana@new.example", dateFormat = "MONTH_NAME", emailVerified = false), changed)
        assertEquals(true, changed.matchesSignIn)
        assertEquals("dateFormat:AUTO>MONTH_NAME displayName:Ana Old>Ana New email:ana@old.example>ana@new.example", auditRows(account.id))

        // A session that still has its older token neither brings the old details back nor vouches for the new address.
        assertEquals(changed.copy(matchesSignIn = false), client.me(old))
        assertEquals(listOf(tree.id), client.treeIds(old))
        assertTrue(access != null && access == linked(), "the membership and the linked person stay as they were")
        assertEquals(changed.copy(dateFormat = "AUTO", matchesSignIn = false), Json.decodeFromString<AccountDto>(client.setDateFormat(old, """{"dateFormat":"AUTO"}""").bodyAsText()))

        // Back to the former details on purpose: a token in between that arrives last changes nothing.
        val back = client.me(profileToken("ft161-ana", "ana@old.example", "Ana Old", secondsAgo = 10))
        assertEquals("Ana Old" to "ana@old.example", back.displayName to back.email)
        assertEquals(back, client.me(profileToken("ft161-ana", "ana@new.example", "Ana New", secondsAgo = 30)).copy(emailVerified = true, matchesSignIn = true))
        // Nor when the newest token brought no change of its own.
        client.me(profileToken("ft161-ana", "ana@old.example", "Ana Old", secondsAgo = 4))
        client.me(profileToken("ft161-ana", "ana@new.example", "Ana New", secondsAgo = 6))
        assertEquals("Ana Old", client.me(old).displayName)
    }

    @Test
    fun `an account from before profile times takes the next token and a token without a name keeps the stored one`() = testApplication {
        application { module(settings) }
        val identity = OidcIdentity(ISSUER, "ft161-before")
        val id = AccountRepository.getOrCreateByIdentity(identity, "before@example.com", "Copied Once", Locale.EN).id.value
        assertEquals(null, dataSource.query("select profile_as_of from account where id = ?", java.util.UUID.fromString(id)))
        assertEquals("Copied Once", client.me(profileToken("ft161-before", "before@example.com", null, secondsAgo = 30)).displayName)
        assertEquals("Corrected", client.me(profileToken("ft161-before", "before@example.com", "Corrected", secondsAgo = 20)).displayName)
        assertEquals("Corrected", client.me(profileToken("ft161-before", "before@example.com", "  ", secondsAgo = 10)).displayName)
    }

    /** PR #109 review: a token's time is in whole seconds, so nothing says which of the two is newer. */
    @Test
    fun `tokens of one second that disagree keep the first and tell the other's caller, whose next token settles it`() = testApplication {
        application { module(settings) }
        val second = java.time.Instant.now().minusSeconds(50)
        for (editFirst in listOf(false, true)) {
            val subject = "ft161-same-$editFirst"
            val former = profileToken(subject, "$subject@old.example", "Former", second)
            val edited = profileToken(subject, "$subject@new.example", "Edited", second)
            val (first, other) = if (editFirst) edited to former else former to edited
            val stored = client.me(first)
            assertEquals(true, stored.matchesSignIn)
            repeat(2) { assertEquals(stored.copy(emailVerified = false, matchesSignIn = false), client.me(other)) }

            val renewed = client.me(profileToken(subject, "$subject@new.example", "Edited", second.plusSeconds(1)))
            assertEquals(listOf(stored.id, "Edited", "$subject@new.example", true), listOf(renewed.id, renewed.displayName, renewed.email, renewed.matchesSignIn))
            assertEquals("Edited", client.me(former).displayName)
        }
    }

    @Test
    fun `an older token waiting for a newer one's change leaves it alone`() {
        val identity = OidcIdentity(ISSUER, "ft161-race")
        val start = java.time.Instant.now().minusSeconds(100)
        fun login(name: String, second: Long) =
            AccountRepository.getOrCreateByIdentity(identity, "race@example.com", name, Locale.EN, name, start.plusSeconds(second))
        val id = java.util.UUID.fromString(login("First", 0).id.value)
        val pool = Executors.newSingleThreadExecutor()
        try {
            dataSource.connection.use { newer ->
                newer.autoCommit = false
                newer.prepareStatement("update account set display_name = 'Newest', profile_as_of = ? where id = ?").use {
                    it.setObject(1, start.plusSeconds(20).atOffset(java.time.ZoneOffset.UTC)); it.setObject(2, id); it.executeUpdate()
                }
                val older = pool.submit<String> { login("Older", 10).displayName }
                val blocked = "select count(*) from pg_stat_activity where wait_event_type = 'Lock' and query like '%for no key update%' and pid <> pg_backend_pid()"
                val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20)
                while (dataSource.query(blocked) == "0") check(System.nanoTime() < deadline && !older.isDone) { "the older login never waited" }
                newer.commit()
                assertEquals("Newest", older.get(20, TimeUnit.SECONDS))
            }
            assertEquals("Newest", dataSource.query("select display_name from account where id = ?", id))
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun `parallel first requests through the route create one account`() = testApplication {
        application { module(settings) }
        val token = token("parallel-subject", "parallel@example.com")

        val responses = coroutineScope {
            (1..24).map { async(Dispatchers.IO) { client.get("/api/v1/me") { bearerAuth(token) } } }.awaitAll()
        }

        val ids = responses.map { response ->
            val body = response.bodyAsText()
            assertEquals(HttpStatusCode.OK, response.status, body)
            Regex("\"id\":\"([^\"]+)\"").find(body)!!.groupValues[1]
        }
        assertEquals(1, ids.toSet().size, "every parallel first request resolves the same account")
        assertEquals(1L, dataSource.accountsWithIdentity(ISSUER, "parallel-subject"))
    }

    // --- FT-141: the account's date format ----------------------------------------------

    private suspend fun io.ktor.client.HttpClient.setDateFormat(token: String, body: String) = put("/api/v1/me/date-format") {
        bearerAuth(token)
        contentType(ContentType.Application.Json)
        setBody(body)
    }

    private fun audits(accountId: String): Long =
        dataSource.query("select count(*) from account_audit where account_id = ?", java.util.UUID.fromString(accountId))!!.toLong()

    @Test
    fun `a date format is read with the account, changed only by its owner and audited`() = testApplication {
        application { module(settings) }
        val alice = token("ft141-alice", "ft141-alice@example.com")
        val bob = token("ft141-bob", "ft141-bob@example.com")
        val before = client.me(alice)
        assertEquals("AUTO", before.dateFormat, "the default follows the platform's locale")
        val bobBefore = client.me(bob)

        val changed = client.setDateFormat(alice, """{"dateFormat":"MONTH_NAME"}""")
        assertEquals(HttpStatusCode.OK, changed.status, changed.bodyAsText())
        assertEquals("MONTH_NAME", Json.decodeFromString<AccountDto>(changed.bodyAsText()).dateFormat)
        assertEquals("MONTH_NAME", client.me(alice).dateFormat, "read with the account from then on")
        assertEquals("AUTO", client.me(bob).dateFormat, "nobody else's account changes")
        assertEquals(1, audits(before.id))
        assertEquals(
            "dateFormat|AUTO|MONTH_NAME",
            dataSource.query("select field || '|' || before_value || '|' || after_value from account_audit where account_id = ?", java.util.UUID.fromString(before.id)),
        )

        // The same value again writes and audits nothing; AUTO goes back to the locale.
        client.setDateFormat(alice, """{"dateFormat":"MONTH_NAME"}""")
        assertEquals(1, audits(before.id))
        client.setDateFormat(alice, """{"dateFormat":"AUTO"}""")
        assertEquals("AUTO", client.me(alice).dateFormat)
        assertEquals(2, audits(before.id))
        assertEquals(0, audits(bobBefore.id))
    }

    @Test
    fun `an unknown date format is refused and changes nothing`() = testApplication {
        application { module(settings) }
        val carol = token("ft141-carol", "ft141-carol@example.com")
        val account = client.me(carol)
        for (bad in listOf("""{"dateFormat":"DMY"}""", """{"dateFormat":"month_name"}""", """{"dateFormat":""}""", """{}""")) {
            assertEquals(HttpStatusCode.BadRequest, client.setDateFormat(carol, bad).status, bad)
        }
        assertEquals("AUTO", client.me(carol).dateFormat)
        assertEquals(0, audits(account.id))
        // Without a token the route isn't reachable at all.
        assertEquals(HttpStatusCode.Unauthorized, client.put("/api/v1/me/date-format") {
            contentType(ContentType.Application.Json)
            setBody("""{"dateFormat":"MONTH_NAME"}""")
        }.status)
    }

    @Test
    fun `parallel first logins racing in PostgreSQL create one account`() {
        // A barrier releases every thread at once so the inserts contend on account_oidc_identity_key.
        val threads = 8
        val identity = OidcIdentity(ISSUER, "barrier-subject")
        val barrier = CyclicBarrier(threads)
        val pool = Executors.newFixedThreadPool(threads)
        try {
            val futures = (1..threads).map { n ->
                pool.submit<String> {
                    barrier.await(10, TimeUnit.SECONDS)
                    AccountRepository.getOrCreateByIdentity(identity, "barrier$n@example.com", "Racer", Locale.EN).id.value
                }
            }
            val ids = futures.map { it.get(30, TimeUnit.SECONDS) }
            assertEquals(1, ids.toSet().size)
            assertEquals(1L, dataSource.accountsWithIdentity(ISSUER, "barrier-subject"))
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun `an email change keeps the account ID and tree access`() = testApplication {
        application { module(settings) }
        val before = profileToken("alice-subject", "alice@old.example", null, secondsAgo = 60)
        val account = client.me(before)
        val tree = client.createTree(before, "Alice family")

        val after = token("alice-subject", "alice@new.example")
        val changed = client.me(after)

        assertEquals(account.id, changed.id)
        assertEquals("alice@new.example", changed.email)
        assertEquals(listOf(tree.id), client.treeIds(after))
        assertEquals(HttpStatusCode.OK, client.getTree(after, tree.id).status)
        assertEquals(HttpStatusCode.Created, client.createPlace(after, tree.id, "Sevilla").status)
        assertEquals(1L, dataSource.accountsWithIdentity(ISSUER, "alice-subject"))
        assertEquals(
            "alice@new.example",
            dataSource.query("select email from account where oidc_issuer = ? and oidc_subject = ?", ISSUER, "alice-subject"),
        )
    }

    @Test
    fun `a different subject using a former or current email inherits nothing`() = testApplication {
        application { module(settings) }
        val bobOld = profileToken("bob-subject", "bob@example.com", null, secondsAgo = 60)
        val bob = client.me(bobOld)
        val tree = client.createTree(bobOld, "Bob family")
        val bobNew = token("bob-subject", "bob@new.example")
        assertEquals(bob.id, client.me(bobNew).id)

        // The provider hands Bob's former address to someone else, and another
        // identity shows up with his current one: email is not unique and links nothing.
        for (email in listOf("bob@example.com", "bob@new.example")) {
            val other = token("other-subject-$email", email)
            val stranger = client.me(other)
            assertNotEquals(bob.id, stranger.id, email)
            assertEquals(email, stranger.email)
            assertTrue(client.treeIds(other).isEmpty(), email)
            assertEquals(HttpStatusCode.Forbidden, client.getTree(other, tree.id).status, email)
            assertEquals(HttpStatusCode.Forbidden, client.createPlace(other, tree.id, "Lima").status, email)
        }

        assertEquals(listOf(tree.id), client.treeIds(bobNew))
        assertEquals(
            "0",
            dataSource.query(
                "select count(*) from membership where tree_id = ?::uuid and account_id <> ?::uuid",
                tree.id, bob.id,
            ),
        )
    }

    @Test
    fun `the same subject from another issuer is another account`() {
        val here = AccountRepository.getOrCreateByIdentity(OidcIdentity(ISSUER, "shared-subject"), "s@example.com", "S", Locale.EN)
        val elsewhere = AccountRepository.getOrCreateByIdentity(
            OidcIdentity("http://keycloak.test/realms/other", "shared-subject"), "s@example.com", "S", Locale.EN,
        )
        assertNotEquals(here.id, elsewhere.id)
    }
}
