package com.moxietech.family_tree.server.config

import com.auth0.jwt.JWT
import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.options.ColorScheme
import com.moxietech.family_tree.module
import com.zaxxer.hikari.HikariDataSource
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.AfterClass
import org.junit.BeforeClass
import org.junit.Test
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.utility.MountableFile
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.util.Base64
import kotlin.math.pow
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * FT-067 live check, opt-in (`:server:keycloakTest`): a disposable Keycloak 26
 * imports this repo's realm, the seeded dev user signs in to the browser
 * client `family-tree-web` through authorization code + PKCE, and the issued
 * tokens are sent to the production [module] (backed by a disposable Postgres).
 * Everything runs on Testcontainers' random host ports, so it never touches a
 * Keycloak or Postgres already running on this machine.
 *
 * - the browser client's access token names the API in `aud` and gets `200`;
 * - the ID token from the same sign-in gets `401`;
 * - an access token for the same user from `admin-cli`, which has no audience
 *   mapper, gets `401`.
 *
 * FT-123 adds the rendered-theme matrix. Install Chromium explicitly with
 * `:server:installKeycloakTestBrowser`; `-PkeycloakImage` selects another test image.
 * This source set and Playwright are absent from the ordinary server-test classpath.
 */
class KeycloakBrowserTokenTest {

    companion object {
        private const val REALM = "family-tree"
        private const val CLIENT_ID = "family-tree-web"
        private const val REDIRECT_URI = "http://localhost:3000/callback"
        private const val USERNAME = "dev@example.com"
        private const val PASSWORD = "devpassword" // the seeded local dev user from realm-export.json

        /** Self-typed so Kotlin can infer Testcontainers' recursive generic. */
        private class KeycloakContainer(image: String) : GenericContainer<KeycloakContainer>(image)

        private var keycloak: KeycloakContainer? = null
        private var postgres: PostgreSQLContainer<*>? = null
        private var dataSource: HikariDataSource? = null

        @JvmStatic
        @BeforeClass
        fun setUp() {
            val realm = listOf("../ops/keycloak/realm-export.json", "ops/keycloak/realm-export.json")
                .map(::File).first { it.isFile }
            // Follow production by default. A local override can exercise a candidate upgrade.
            val image = System.getProperty("family_tree.keycloakImage")
                ?: File(realm.parentFile.parentFile, "railway/auth.Dockerfile").useLines { lines ->
                    lines.first { it.startsWith("FROM ") }.removePrefix("FROM ").trim()
                }
            val kc = KeycloakContainer(image)
            kc.withCommand("start-dev", "--import-realm")
            kc.withEnv("KC_BOOTSTRAP_ADMIN_USERNAME", "admin")
            kc.withEnv("KC_BOOTSTRAP_ADMIN_PASSWORD", "admin")
            kc.withCopyFileToContainer(MountableFile.forHostPath(realm.absolutePath), "/opt/keycloak/data/import/realm-export.json")
            // FT-123: exercise the actual themed form in the authorization-code flow.
            val theme = File(realm.parentFile, "themes/family-tree")
            kc.withCopyFileToContainer(MountableFile.forHostPath(theme.absolutePath), "/opt/keycloak/themes/family-tree")
            kc.withExposedPorts(8080)
            kc.waitingFor(
                Wait.forHttp("/realms/$REALM/.well-known/openid-configuration")
                    .forStatusCode(200)
                    .withStartupTimeout(Duration.ofMinutes(3)),
            )
            keycloak = kc
            kc.start()
            val pg: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")
            postgres = pg
            pg.start()
            dataSource = DatabaseConfig.createDataSource(
                DatabaseSettings(jdbcUrl = pg.jdbcUrl, user = pg.username, password = pg.password),
            ).also {
                DatabaseConfig.migrate(it)
                DatabaseConfig.connectExposed(it)
                AppDatabase.init(it)
            }
        }

        @JvmStatic
        @AfterClass
        fun tearDown() {
            dataSource?.close()
            postgres?.stop()
            keycloak?.stop()
        }

        private val issuer get() = "http://${keycloak!!.host}:${keycloak!!.getMappedPort(8080)}/realms/$REALM"
    }

    private val http: HttpClient = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NEVER)
        .build()

    /** FT-123: real CSS/media-query regression; HTTP-only tests cannot detect these failures. */
    @Test
    fun `the rendered theme stays readable under light and dark system preferences`() {
        // Browser installation is explicit, so ordinary server tests never download browsers.
        Playwright.create(Playwright.CreateOptions().setEnv(mapOf("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD" to "1"))).use { playwright ->
            playwright.chromium().launch(BrowserType.LaunchOptions().setHeadless(true)).use { browser ->
                for (width in listOf(360, 1280)) {
                    for (locale in listOf("en", "es")) {
                        var darkAppearance: List<Any?>? = null
                        for (scheme in listOf(ColorScheme.DARK, ColorScheme.LIGHT)) {
                            browser.newContext(Browser.NewContextOptions().setViewportSize(width, 900).setColorScheme(scheme)).use { context ->
                                val page = context.newPage()
                                val scenario = "$locale / $scheme / $width"
                                page.navigate(authorizeUrl("a".repeat(43), "theme-browser", locale))
                                page.waitForFunction("dark => document.documentElement.classList.contains('pf-v5-theme-dark') === dark",
                                    scheme == ColorScheme.DARK)
                                assertEquals(if (locale == "en") "Sign in to your family tree" else "Inicia sesión en tu árbol familiar",
                                    page.locator("#kc-page-title").innerText().trim(), scenario)
                                assertEquals(true, page.evaluate("() => document.documentElement.scrollWidth <= innerWidth"), scenario)
                                val cardWidth = page.locator(".pf-v5-c-login__main").evaluate("el => el.getBoundingClientRect().width") as Number
                                assertTrue(cardWidth.toDouble() >= minOf(width - 32, 440), "$scenario card was squeezed to $cardWidth px")
                                val toggle = page.locator("#kc-form-login button[type=button]")
                                toggle.click()
                                assertEquals("text", page.locator("#password").getAttribute("type"), scenario)
                                toggle.click()
                                assertEquals("password", page.locator("#password").getAttribute("type"), scenario)
                                val button = page.locator("#kc-login")
                                button.hover()
                                assertReadable(button, "$scenario hovered sign-in")
                                page.locator("#username").focus()
                                assertEquals(true, page.locator("#username").evaluate("""el => {
                                    const style = getComputedStyle(el.closest('.pf-v5-c-form-control'));
                                    return style.outlineStyle !== 'none' && parseFloat(style.outlineWidth) >= 2;
                                }"""), "$scenario focus ring")
                                page.locator("#username").fill("theme-test-nonexistent-user")
                                page.locator("#password").fill("incorrect-test-password")
                                button.click()
                                val errors = page.locator(".pf-v5-c-helper-text__item.pf-m-error .pf-v5-c-helper-text__item-text")
                                errors.first().waitFor()
                                page.waitForFunction("dark => document.documentElement.classList.contains('pf-v5-theme-dark') === dark",
                                    scheme == ColorScheme.DARK)
                                for (error in errors.all()) if (error.isVisible) assertReadable(error, "$scenario invalid-password message")
                                val imageVersion = keycloak!!.dockerImageName.substringAfterLast(':')
                                val screenshot = File("build/reports/keycloak-theme/$imageVersion/$locale-$scheme-$width.png")
                                screenshot.parentFile.mkdirs()
                                page.screenshot(com.microsoft.playwright.Page.ScreenshotOptions().setPath(screenshot.toPath()).setFullPage(true))

                                // Styling probes use the inherited alert classes and actual loaded CSS.
                                // They do not claim to exercise optional recovery/MFA authentication flows.
                                page.evaluate("""() => {
                                    const host = document.querySelector('.pf-v5-c-login__main-body');
                                    for (const type of ['danger', 'warning', 'success', 'info']) {
                                        const alert = document.createElement('div');
                                        alert.id = 'theme-alert-' + type;
                                        alert.className = 'pf-v5-c-alert pf-m-' + type;
                                        const title = document.createElement('h4');
                                        title.className = 'pf-v5-c-alert__title';
                                        title.textContent = type + ' alert';
                                        alert.append(title);
                                        host.append(alert);
                                    }
                                }""")
                                for (type in listOf("danger", "warning", "success", "info")) {
                                    assertReadable(page.locator("#theme-alert-$type .pf-v5-c-alert__title"), "$scenario $type alert")
                                }
                                val appearance = page.evaluate("""() => {
                                    const selectors = ['.pf-v5-c-login__main', '.pf-v5-c-helper-text__item.pf-m-error .pf-v5-c-helper-text__item-text',
                                        '#theme-alert-danger', '#theme-alert-warning', '#theme-alert-success', '#theme-alert-info',
                                        '#kc-login', '#kc-form-login button[type=button]', '.pf-v5-c-input-group > :last-child'];
                                    return selectors.map(selector => {
                                        const el = document.querySelector(selector);
                                        const style = getComputedStyle(el);
                                        return [style.color, style.backgroundColor, style.borderLeftColor,
                                            getComputedStyle(el, '::after').borderBottomColor];
                                    });
                                }""") as List<*>
                                if (scheme == ColorScheme.DARK) darkAppearance = appearance else {
                                    assertEquals(darkAppearance, appearance, "$scenario light/dark component appearance")
                                }
                                // Check the real button's disabled appearance without sending another request.
                                page.locator("#kc-login").evaluate("el => el.disabled = true")
                                val disabled = page.locator("#kc-login").evaluate("el => [getComputedStyle(el).color, getComputedStyle(el).backgroundColor]") as List<*>
                                assertEquals(listOf("rgb(91, 99, 95)", "rgb(236, 238, 234)"), disabled, "$scenario disabled button")
                            }
                        }
                    }
                }
            }
        }
    }

    private fun assertReadable(element: Locator, scenario: String) {
        val colors = element.evaluate("""el => {
            let ancestor = el;
            let background;
            do {
                background = getComputedStyle(ancestor).backgroundColor;
                ancestor = ancestor.parentElement;
            } while (ancestor && (background === 'rgba(0, 0, 0, 0)' || background === 'transparent'));
            return [getComputedStyle(el).color, background];
        }""") as List<*>
        fun luminance(color: String): Double {
            val rgb = Regex("[0-9.]+").findAll(color).map { it.value.toDouble() }.toList()
            require(rgb.size == 3 || (rgb.size == 4 && rgb[3] == 1.0)) { "Unsupported CSS color: $color" }
            val linear = rgb.take(3).map { it / 255 }.map { if (it <= 0.04045) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
            return linear.zip(listOf(0.2126, 0.7152, 0.0722)).sumOf { (channel, weight) -> channel * weight }
        }
        val foreground = luminance(colors[0] as String)
        val background = luminance(colors[1] as String)
        val contrast = (maxOf(foreground, background) + 0.05) / (minOf(foreground, background) + 0.05)
        println("$scenario: contrast=$contrast, colors=$colors")
        assertTrue(contrast >= 4.5, "$scenario: contrast $contrast < 4.5:1 ($colors)")
    }

    @Test
    fun `the theme renders both languages and serves its local assets`() {
        for ((locale, title) in mapOf("en" to "Sign in to your family tree", "es" to "Inicia sesión en tu árbol familiar")) {
            val page = openLogin("a".repeat(43), "theme-check", locale)
            assertEquals(200, page.statusCode())
            assertTrue(title in page.body(), "localized heading for $locale")
            assertTrue("family-tree-footer" in page.body(), "custom footer")
            assertTrue("id=\"password\"" in page.body(), "inherited password form")
            for (asset in listOf("css/family-tree.css", "img/favicon.ico")) {
                val url = Regex("""(?:href|src)="([^"]+/$asset)"""").find(page.body())
                    ?.groupValues?.get(1) ?: error("Missing $asset")
                val response = http.send(HttpRequest.newBuilder(URI(issuer).resolve(url)).GET().build(), HttpResponse.BodyHandlers.ofByteArray())
                assertEquals(200, response.statusCode(), asset)
                assertTrue(response.body().isNotEmpty(), asset)
            }
            if (locale == "en") assertTrue("A private place for your family&#39;s stories." in page.body(), "escaped footer copy")
        }
    }

    @Test
    fun `invalid credentials retain the themed form and Keycloak validation`() {
        val page = openLogin("a".repeat(43), "invalid-password")
        val response = postForm(
            loginAction(page),
            mapOf("username" to USERNAME, "password" to "incorrect-test-password", "credentialId" to ""),
            loginCookies(page),
        )
        assertEquals(200, response.statusCode())
        assertTrue("Invalid username or password." in response.body())
        assertTrue("aria-invalid=\"true\"" in response.body())
        assertTrue("css/family-tree.css" in response.body())
        assertTrue("id=\"kc-form-login\"" in response.body())
    }

    @Test
    fun `the browser client's access token reaches the API and its ID token does not`() {
        val tokens = signInThroughBrowserFlow()
        val accessToken = tokens.getValue("access_token")
        val idToken = tokens.getValue("id_token")

        val access = JWT.decode(accessToken)
        assertTrue(DEFAULT_API_AUDIENCE in access.audience.orEmpty(), "aud=${access.audience}")
        assertEquals(ACCESS_TOKEN_TYPE, access.getClaim("typ").asString())
        assertEquals(CLIENT_ID, access.getClaim("azp").asString())
        assertFalse(DEFAULT_API_AUDIENCE in JWT.decode(idToken).audience.orEmpty(), "ID token must not carry the API audience")

        callMe(accessToken) { status, body ->
            assertEquals(HttpStatusCode.OK, status, body)
            assertTrue("\"email\":\"$USERNAME\"" in body, body)
        }
        callMe(idToken) { status, _ -> assertEquals(HttpStatusCode.Unauthorized, status) }
    }

    @Test
    fun `an access token issued to a client without the API audience is rejected`() {
        val token = postForm(
            "$issuer/protocol/openid-connect/token",
            mapOf("grant_type" to "password", "client_id" to "admin-cli", "username" to USERNAME, "password" to PASSWORD),
        ).let { tokenResponse(it).getValue("access_token") }
        assertFalse(DEFAULT_API_AUDIENCE in JWT.decode(token).audience.orEmpty())
        callMe(token) { status, _ -> assertEquals(HttpStatusCode.Unauthorized, status) }
    }

    /**
     * FT-160: the `kc_action` the app sends, against the real server with a user made for it:
     * cancelling, a refused password, a changed one, and what the old password and the
     * session from before are worth afterwards.
     */
    @Test
    fun `the password change action returns its outcome and replaces the password`() {
        val user = "password-change@example.com"
        val old = "Old-test-password-1"
        val new = "New-test-password-2"
        createUser(user, old)
        fun signsInWith(password: String) = postForm(
            "$issuer/protocol/openid-connect/token",
            mapOf("grant_type" to "password", "client_id" to "admin-cli", "username" to user, "password" to password),
        ).statusCode() == 200
        assertTrue(signsInWith(old))

        inAccountAction("UPDATE_PASSWORD") {
            fun fill(password: String, confirmation: String) {
                page.locator("#password-new").fill(password)
                page.locator("#password-confirm").fill(confirmation)
                page.locator("#kc-passwd-update-form [type=submit]:not([name=cancel-aia])").click()
            }

            open("cancel")
            signIn(user, old)
            page.locator("#password-new").waitFor()
            assertReadable(page.locator("#kc-passwd-update-form [type=submit]:not([name=cancel-aia])"), "password change submit")
            assertReadable(page.locator("[name=cancel-aia]"), "password change cancel")
            val cancelled = answer("cancel") { page.locator("[name=cancel-aia]").click() }
            assertEquals("cancelled", cancelled["kc_action_status"])
            assertTrue(signsInWith(old))
            val before = tokens(cancelled)

            // Signed in at Keycloak by now: straight to the form, where a mistake can be corrected.
            open("change")
            fill(new, "something-else")
            page.getByText("Passwords don't match.").first().waitFor()
            assertTrue(signsInWith(old) && !signsInWith(new))
            val changed = answer("change") { fill(new, new) }
            assertEquals("success", changed["kc_action_status"])
            assertTrue(changed.getValue("code").isNotEmpty())
            assertTrue(signsInWith(new), "the new password works")
            assertFalse(signsInWith(old), "the old one doesn't")
            assertEquals(200, refresh(before).statusCode(), "the session that asked goes on")
        }
    }

    /**
     * FT-161: the profile action the app sends, up to what the API then says of the account: a cancelled
     * edit, a taken address, a saved one, a session still using its older token, and a fresh sign-in.
     */
    @Test
    fun `the profile action changes the account's name and email for every session`() {
        val user = "profile-edit@example.com"
        val password = "Profile-test-password-1"
        createUser(user, password)
        fun me(token: String): Map<String, String> {
            var account = emptyMap<String, String>()
            callMe(token) { status, body ->
                assertEquals(HttpStatusCode.OK, status, body)
                account = Regex("\"(id|email|displayName|emailVerified)\":\"?([^\",}]+)").findAll(body).associate { it.groupValues[1] to it.groupValues[2] }
            }
            return account
        }
        inAccountAction("UPDATE_PROFILE") {
            val submit = "[type=submit]:not([name=cancel-aia])"
            open("cancel")
            signIn(user, password)
            page.locator("#firstName").fill("Not Saved")
            assertReadable(page.locator(submit), "profile submit")
            assertReadable(page.locator("[name=cancel-aia]"), "profile cancel")
            val cancelled = answer("cancel") { page.locator("[name=cancel-aia]").click() }
            assertEquals("cancelled", cancelled["kc_action_status"])
            val before = tokens(cancelled)
            val account = me(before.getValue("access_token"))
            assertEquals(listOf("Test User", user, "true"), listOf(account["displayName"], account["email"], account["emailVerified"]))

            open("edit")
            page.locator("#firstName").fill("Corrected")
            page.locator("#email").fill(USERNAME)
            page.locator(submit).click()
            page.getByText("Email already exists.").first().waitFor()
            page.locator("#email").fill("profile-new@example.com")
            // A token's time is in whole seconds; an edit never takes less than one.
            Thread.sleep(1100)
            val saved = answer("edit") { page.locator(submit).click() }
            assertEquals("success", saved["kc_action_status"])
            val edited = account + mapOf("displayName" to "Corrected User", "email" to "profile-new@example.com", "emailVerified" to "false")
            assertEquals(edited, me(tokens(saved).getValue("access_token")), "the same account, its new address not verified")
            assertEquals(edited, me(before.getValue("access_token")), "an older token doesn't bring the former details back")
            assertEquals(edited, me(tokenResponse(refresh(before)).getValue("access_token")), "an app renews its sign-in to read them")
        }
        inAccountAction("") {
            open("again")
            val again = answer("again") { signIn("profile-new@example.com", password) }
            assertEquals("Corrected User", me(tokens(again).getValue("access_token"))["displayName"])
        }
    }

    private fun createUser(user: String, password: String) {
        val admin = tokenResponse(
            postForm(
                issuer.replace("/realms/$REALM", "/realms/master") + "/protocol/openid-connect/token",
                mapOf("grant_type" to "password", "client_id" to "admin-cli", "username" to "admin", "password" to "admin"),
            ),
        ).getValue("access_token")
        val created = http.send(
            HttpRequest.newBuilder(URI(issuer.replace("/realms/", "/admin/realms/") + "/users"))
                .header("Authorization", "Bearer $admin").header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                    """{"username":"$user","email":"$user","firstName":"Test","lastName":"User","enabled":true,"emailVerified":true,
                    "credentials":[{"type":"password","value":"$password","temporary":false}]}""",
                )).build(),
            HttpResponse.BodyHandlers.ofString(),
        )
        assertEquals(201, created.statusCode(), created.body())
    }

    private fun refresh(tokens: Map<String, String>): HttpResponse<String> = postForm(
        "$issuer/protocol/openid-connect/token",
        mapOf("grant_type" to "refresh_token", "client_id" to CLIENT_ID, "refresh_token" to tokens.getValue("refresh_token")),
    )

    /** One browser going to [action]'s page (none: a plain sign-in) the way the app does. */
    private inner class AccountActionBrowser(private val context: BrowserContext, private val action: String) {
        private val verifier = "v".repeat(43)
        lateinit var page: Page

        fun open(state: String) {
            val challenge = base64Url(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
            page = context.newPage()
            page.navigate(authorizeUrl(challenge, state, "en") + "&response_mode=fragment" + if (action.isEmpty()) "" else "&kc_action=$action")
        }

        fun signIn(user: String, password: String) {
            page.locator("#username").fill(user)
            page.locator("#password").fill(password)
            page.locator("#kc-login").click()
        }

        fun answer(state: String, submit: () -> Unit): Map<String, String> {
            val redirect = page.waitForResponse({ it.headers()["location"]?.startsWith(REDIRECT_URI) == true }, submit)
            return redirect.headers().getValue("location").substringAfter('#').split("&").associate { it.substringBefore('=') to it.substringAfter('=') }
                .also { assertEquals(state, it["state"]) }
        }

        fun tokens(answer: Map<String, String>): Map<String, String> = tokenResponse(postForm(
            "$issuer/protocol/openid-connect/token",
            mapOf("grant_type" to "authorization_code", "client_id" to CLIENT_ID, "code" to answer.getValue("code"),
                "redirect_uri" to REDIRECT_URI, "code_verifier" to verifier),
        ))
    }

    private fun inAccountAction(action: String, steps: AccountActionBrowser.() -> Unit) {
        Playwright.create(Playwright.CreateOptions().setEnv(mapOf("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD" to "1"))).use { playwright ->
            // The answer is read from Keycloak's own redirect. An app running at the callback's address must
            // neither be needed nor get the code, so the browser can't reach it.
            val options = BrowserType.LaunchOptions().setHeadless(true).setArgs(listOf("--host-resolver-rules=MAP localhost:3000 127.0.0.1:9"))
            playwright.chromium().launch(options).use { browser -> AccountActionBrowser(browser.newContext(), action).steps() }
        }
    }

    private fun callMe(token: String, check: suspend (HttpStatusCode, String) -> Unit) = testApplication {
        // Every field explicit, so ambient OIDC_* variables can't point this at another Keycloak.
        application {
            module(
                OidcSettings(
                    issuer = issuer,
                    jwksUri = "$issuer/protocol/openid-connect/certs",
                    audience = DEFAULT_API_AUDIENCE,
                ),
            )
        }
        val response = client.get("/api/v1/me") { bearerAuth(token) }
        check(response.status, response.bodyAsText())
    }

    /** Authorization code + PKCE, as a browser would do it, without a redirect listener. */
    private fun signInThroughBrowserFlow(): Map<String, String> {
        val verifier = base64Url(ByteArray(32).also { SecureRandom().nextBytes(it) })
        val challenge = base64Url(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        val state = base64Url(ByteArray(12).also { SecureRandom().nextBytes(it) })
        val loginPage = openLogin(challenge, state)
        assertEquals(200, loginPage.statusCode(), "login page")
        assertTrue("css/family-tree.css" in loginPage.body(), "the custom theme must render")
        val login = postForm(
            loginAction(loginPage),
            mapOf("username" to USERNAME, "password" to PASSWORD, "credentialId" to ""),
            loginCookies(loginPage),
        )
        assertEquals(302, login.statusCode(), "login should redirect back to the client")
        val location = URI(login.headers().firstValue("Location").orElseThrow())
        val query = location.rawQuery.split("&").associate {
            val (k, v) = it.split("=", limit = 2)
            k to java.net.URLDecoder.decode(v, Charsets.UTF_8)
        }
        assertEquals(state, query["state"])
        val code = query["code"] ?: error("No authorization code in redirect")

        return tokenResponse(
            postForm(
                "$issuer/protocol/openid-connect/token",
                mapOf(
                    "grant_type" to "authorization_code", "client_id" to CLIENT_ID, "code" to code,
                    "redirect_uri" to REDIRECT_URI, "code_verifier" to verifier,
                ),
            ),
        )
    }

    private fun openLogin(challenge: String, state: String, locale: String = "en"): HttpResponse<String> {
        return http.send(HttpRequest.newBuilder(URI(authorizeUrl(challenge, state, locale))).GET().build(), HttpResponse.BodyHandlers.ofString())
    }

    private fun authorizeUrl(challenge: String, state: String, locale: String) =
        "$issuer/protocol/openid-connect/auth?" + form(
            mapOf(
                "client_id" to CLIENT_ID, "response_type" to "code", "scope" to "openid",
                "redirect_uri" to REDIRECT_URI, "state" to state,
                "code_challenge" to challenge, "code_challenge_method" to "S256",
                "ui_locales" to locale,
            ),
        )

    private fun loginAction(loginPage: HttpResponse<String>): String {
        val action = Regex("""<form[^>]*id="kc-form-login"[^>]*action="([^"]+)"""").find(loginPage.body())
            ?.groupValues?.get(1)?.replace("&amp;", "&")
            ?: error("Keycloak login form not found")

        // The form must post back to this Keycloak before we forward its cookies.
        val issuerUri = URI(issuer)
        val actionUri = URI(action)
        assertEquals(
            Triple(issuerUri.scheme, issuerUri.host, issuerUri.port),
            Triple(actionUri.scheme, actionUri.host, actionUri.port),
            "login form must post to the same origin",
        )
        return action
    }

    /** Forward the login page's session cookies to the form POST, as a browser would. */
    private fun loginCookies(loginPage: HttpResponse<String>): String? =
        loginPage.headers().allValues("Set-Cookie")
            .map { it.substringBefore(';').trim() }
            .filter { it.isNotEmpty() }
            .joinToString("; ")
            .ifEmpty { null }

    private fun tokenResponse(response: HttpResponse<String>): Map<String, String> {
        assertEquals(200, response.statusCode(), "token endpoint")
        return Json.parseToJsonElement(response.body()).jsonObject
            .filterValues { it is kotlinx.serialization.json.JsonPrimitive }
            .mapValues { it.value.jsonPrimitive.content }
    }

    private fun postForm(url: String, fields: Map<String, String>, cookie: String? = null): HttpResponse<String> = http.send(
        HttpRequest.newBuilder(URI(url))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .apply { if (cookie != null) header("Cookie", cookie) }
            .POST(HttpRequest.BodyPublishers.ofString(form(fields)))
            .build(),
        HttpResponse.BodyHandlers.ofString(),
    )

    private fun form(fields: Map<String, String>) =
        fields.entries.joinToString("&") { (k, v) -> "${URLEncoder.encode(k, Charsets.UTF_8)}=${URLEncoder.encode(v, Charsets.UTF_8)}" }

    private fun base64Url(bytes: ByteArray) = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}
