plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ktor)
}

group = "com.moxietech.family_tree"
version = "1.0.0"
application {
    mainClass = "com.moxietech.family_tree.ApplicationKt"
}

kotlin {
    compilerOptions {
        // Exposed 1.0's uuid() columns are typed kotlin.uuid.Uuid.
        freeCompilerArgs.add("-opt-in=kotlin.uuid.ExperimentalUuidApi")
    }
}

// FT-146: the local photo store's key pair (and bucket) come from the git-ignored .env that
// Docker Compose reads for the store, so the server signs with the store's own key whichever
// shell or IDE starts it. A variable already set in the environment wins, as it does for Compose.
val localStoreVariables = setOf("AWS_ACCESS_KEY_ID", "AWS_SECRET_ACCESS_KEY", "MEDIA_S3_BUCKET")
tasks.named<JavaExec>("run") {
    val dotEnv = providers.fileContents(rootProject.layout.projectDirectory.file(".env")).asText.orNull.orEmpty()
    dotEnv.lineSequence()
        .map { it.trim().removePrefix("export ").trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") && '=' in it }
        .map { it.substringBefore('=').trim() to it.substringAfter('=').trim().unquoted() }
        .filter { (name, value) -> name in localStoreVariables && value.isNotEmpty() }
        .forEach { (name, value) ->
            if (providers.environmentVariable(name).orNull.isNullOrEmpty()) environment(name, value)
        }
}

fun String.unquoted(): String =
    if (length >= 2 && (first() == '"' || first() == '\'') && last() == first()) substring(1, length - 1) else this

tasks.test {
    // FT-008: the S3-compatible image used by the media round-trip tests (MediaTestStore).
    // Override with -PobjectStoreImage=<image:tag> to try another release.
    providers.gradleProperty("objectStoreImage").orNull?.let { systemProperty("family_tree.objectStoreImage", it) }
}

// FT-123: opt-in live/browser checks have their own classpath. Ordinary test/check
// never resolves Playwright or its driver bundle, and never discovers this suite.
val keycloakTest by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[keycloakTest.implementationConfigurationName].extendsFrom(configurations.testImplementation.get())
configurations[keycloakTest.runtimeOnlyConfigurationName].extendsFrom(configurations.testRuntimeOnly.get())
kotlin.target.compilations.getByName("keycloakTest").associateWith(kotlin.target.compilations.getByName("main"))

dependencies {
    api(project(":core"))
    implementation(libs.logback)
    implementation(libs.kotlinx.coroutinesCore)
    implementation(libs.kotlinx.serializationJson)
    implementation(libs.kotlinx.datetime)
    implementation(libs.ktor.serverCore)
    implementation(libs.ktor.serverNetty)
    implementation(libs.ktor.serverContentNegotiation)
    implementation(libs.ktor.serializationKotlinxJson)
    implementation(libs.ktor.serverStatusPages)
    implementation(libs.ktor.serverCallLogging)
    implementation(libs.ktor.serverAuth)
    implementation(libs.ktor.serverAuthJwt)

    implementation(libs.exposed.core)
    implementation(libs.exposed.jdbc)
    implementation(libs.exposed.javaTime)
    implementation(libs.exposed.dao)
    implementation(libs.flyway.core)
    implementation(libs.flyway.postgresql)
    implementation(libs.postgresql)
    implementation(libs.hikaricp)
    implementation(libs.awssdk.s3)

    testImplementation(libs.ktor.serverTestHost)
    testImplementation(libs.kotlin.testJunit)
    testImplementation(libs.testcontainers)
    testImplementation(libs.testcontainers.postgresql)
    add(keycloakTest.implementationConfigurationName, libs.playwright)
}

tasks.register<Test>("keycloakTest") {
    group = "verification"
    description = "Run the isolated live Keycloak authentication and Chromium theme suite."
    testClassesDirs = keycloakTest.output.classesDirs
    classpath = keycloakTest.runtimeClasspath
    shouldRunAfter(tasks.test)
    // Live service checks and screenshot evidence must be regenerated on each explicit run.
    outputs.upToDateWhen { false }
    outputs.doNotCacheIf("Live Keycloak and browser evidence") { true }
    providers.gradleProperty("keycloakImage").orNull?.let { systemProperty("family_tree.keycloakImage", it) }
}

// Install only Chromium for the opt-in theme checks; normal server tests need no browser.
tasks.register<JavaExec>("installKeycloakTestBrowser") {
    group = "verification"
    description = "Install Chromium for Keycloak theme tests (add -PplaywrightWithDeps=true on Linux CI)."
    classpath = configurations[keycloakTest.runtimeClasspathConfigurationName]
    mainClass.set("com.microsoft.playwright.CLI")
    args("install", "chromium")
    if (providers.gradleProperty("playwrightWithDeps").getOrElse("false").toBoolean()) args("--with-deps")
}
