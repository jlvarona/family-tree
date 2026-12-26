package com.moxietech.family_tree

import com.moxietech.family_tree.server.collaboration.ChangeProposalSettings
import com.moxietech.family_tree.server.collaboration.activityRoutes
import com.moxietech.family_tree.server.collaboration.changeProposalRoutes
import com.moxietech.family_tree.server.config.AppDatabase
import com.moxietech.family_tree.server.config.DatabaseConfig
import com.moxietech.family_tree.server.config.DatabaseSettings
import com.moxietech.family_tree.server.config.LocalDotEnv
import com.moxietech.family_tree.server.config.OidcSettings
import com.moxietech.family_tree.server.config.configureErrorMapping
import com.moxietech.family_tree.server.config.configureOidc
import com.moxietech.family_tree.server.graph.eventRoutes
import com.moxietech.family_tree.server.graph.graphRoutes
import com.moxietech.family_tree.server.graph.personRoutes
import com.moxietech.family_tree.server.graph.placeRoutes
import com.moxietech.family_tree.server.graph.unionRoutes
import com.moxietech.family_tree.server.identity.accountRoutes
import com.moxietech.family_tree.server.media.MediaService
import com.moxietech.family_tree.server.media.MediaSettings
import com.moxietech.family_tree.server.media.S3ObjectStore
import com.moxietech.family_tree.server.media.StoreAccess
import com.moxietech.family_tree.server.media.mediaRoutes
import com.moxietech.family_tree.server.sources.citationRoutes
import com.moxietech.family_tree.server.sources.sourceRoutes
import com.moxietech.family_tree.server.trees.InvitationService
import com.moxietech.family_tree.server.trees.InvitationSettings
import com.moxietech.family_tree.server.trees.MemberService
import com.moxietech.family_tree.server.trees.invitationRoutes
import com.moxietech.family_tree.server.trees.treeRoutes
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.runBlocking
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory

fun main() {
    val dataSource = DatabaseConfig.createDataSource(DatabaseSettings())
    DatabaseConfig.migrate(dataSource)
    DatabaseConfig.connectExposed(dataSource)
    AppDatabase.init(dataSource)

    // FT-146: under :server:run the local store's key pair and bucket may come from .env, read as Compose reads it.
    val dotEnv = LocalDotEnv.fromRunTask()
    val mediaSettings = MediaSettings().let { settings ->
        dotEnv.value("MEDIA_S3_BUCKET")?.let { settings.copy(bucket = it) } ?: settings
    }
    val localKeyPair = dotEnv.value("AWS_ACCESS_KEY_ID")?.let { id ->
        dotEnv.value("AWS_SECRET_ACCESS_KEY")?.let { secret -> AwsBasicCredentials.create(id, secret) }
    }
    val store = S3ObjectStore(mediaSettings, S3ObjectStore.credentialsFor(mediaSettings, localKeyPair))
    if (mediaSettings.endpoint != null) {
        runBlocking {
            // FT-146: say at startup when photos can't work, instead of failing each one later.
            val log = LoggerFactory.getLogger("PhotoStorage")
            dotEnvProblem(dotEnv.unsupported(LOCAL_STORE_VARIABLES))?.let { log.warn(it) }
            val access = store.checkAccess()
            storeAccessProblem(access, mediaSettings)?.let { log.warn(it) }
            if (mediaSettings.createBucket && (access == StoreAccess.OK || access == StoreAccess.BUCKET_MISSING)) {
                // Local development only (README "Photo storage"): bucket and browser CORS rules.
                store.ensureBucket()
                store.putLocalCors(mediaSettings.localCorsOrigins)
            }
        }
    }
    val media = MediaService(lazyOf(store), mediaSettings)

    embeddedServer(Netty, port = 8080, host = "0.0.0.0") { module(media = media) }
        .start(wait = true)
}

/** FT-146: the variables `:server:run` may take from `.env` for the local photo store. */
internal val LOCAL_STORE_VARIABLES = listOf("AWS_ACCESS_KEY_ID", "AWS_SECRET_ACCESS_KEY", "MEDIA_S3_BUCKET")

/**
 * FT-146: what to tell the developer when `.env` gives a local store variable in a form the
 * server doesn't read as Docker Compose does ([LocalDotEnv]), or null. Names no values.
 */
internal fun dotEnvProblem(unsupported: List<String>): String? =
    unsupported.takeIf { it.isNotEmpty() }?.let {
        ".env gives ${it.joinToString()} with a backslash, or a \$ outside single quotes, which Docker Compose " +
            "rewrites; this server ignores those values so it never signs differently from the photo store. Write " +
            "each in single quotes without a backslash, or set it in this process's environment."
    }

/**
 * FT-146: what to tell the developer when the local photo store can't serve this server, or
 * null when it can. Names no credential values.
 */
internal fun storeAccessProblem(access: StoreAccess, settings: MediaSettings): String? {
    val where = "Photo storage at ${settings.endpoint}"
    val consequence = "Photo uploads and images will fail until this is fixed (README \"Photo storage\")."
    return when (access) {
        StoreAccess.OK -> null
        StoreAccess.NO_CREDENTIALS ->
            "$where: no credentials. Put the store's AWS_ACCESS_KEY_ID and AWS_SECRET_ACCESS_KEY in .env " +
                "(read by Docker Compose and :server:run) or in this process's environment. $consequence"
        StoreAccess.REFUSED ->
            "$where refused this server's credentials: AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY differ from " +
                "the ones the store was started with (.env, or recreate the store after changing them). $consequence"
        StoreAccess.BUCKET_MISSING ->
            "$where has no bucket '${settings.bucket}'. Set MEDIA_S3_CREATE_BUCKET=true, or recreate the store " +
                "(docker compose --profile media up -d --force-recreate s3). $consequence"
        StoreAccess.UNREACHABLE ->
            "$where isn't answering. Start it with docker compose --profile media up -d s3. $consequence"
    }
}

/**
 * [media] defaults to a store built from the environment only when a media route first
 * needs it, so modules that never touch photos (most tests) open no S3 client.
 */
fun Application.module(
    oidc: OidcSettings = OidcSettings(),
    media: MediaService = MediaService(lazy { S3ObjectStore(MediaSettings()) }),
    // FT-011: off unless INVITATIONS_ENABLED=true (README "Invitations").
    invitationSettings: InvitationSettings = InvitationSettings(),
    invitations: InvitationService = InvitationService(invitationSettings),
) {
    // FT-014: proposals are the other half of sharing and follow INVITATIONS_ENABLED.
    val proposals = ChangeProposalSettings.forSharing(invitationSettings)
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
    install(StatusPages) {
        configureErrorMapping()
    }
    install(CallLogging)
    install(Authentication) {
        configureOidc(oidc)
    }

    routing {
        // The listener starts only after Flyway has completed. Private deployment probe.
        get("/health/live") { call.respondText("ok") }
        accountRoutes()
        treeRoutes(sharingEnabled = proposals.enabled)
        personRoutes(proposals)
        unionRoutes(proposals)
        eventRoutes(proposals)
        placeRoutes()
        sourceRoutes()
        citationRoutes(proposals)
        graphRoutes()
        mediaRoutes(media)
        invitationRoutes(invitations, MemberService(invitationSettings))
        changeProposalRoutes(proposals)
        activityRoutes()
    }
}
