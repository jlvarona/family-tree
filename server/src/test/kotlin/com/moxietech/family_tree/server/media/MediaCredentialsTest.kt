package com.moxietech.family_tree.server.media

import org.junit.After
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Test
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.core.exception.SdkClientException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * FT-146: photos failed for every upload and image when the server ran from a shell without
 * the local store's key pair. The SDK's default chain then signed with a `~/.aws` profile
 * (another account's key), which the store refused. For an explicit endpoint the server takes
 * only the environment's key pair; Amazon S3 keeps the default chain. The profile is a
 * temporary file named through the SDK's system properties, so the developer's own is never read.
 */
class MediaCredentialsTest {

    private lateinit var dir: Path
    private val properties = listOf("aws.sharedCredentialsFile", "aws.configFile", "aws.accessKeyId", "aws.secretAccessKey", "aws.profile")
    private val saved = mutableMapOf<String, String?>()

    @Before
    fun profileWithAnotherAccountsKey() {
        properties.forEach { saved[it] = System.getProperty(it); System.clearProperty(it) }
        dir = Files.createTempDirectory("ft146-aws")
        val credentials = dir.resolve("credentials")
        Files.writeString(credentials, "[default]\naws_access_key_id = PROFILEKEY\naws_secret_access_key = profile-secret\n")
        val config = dir.resolve("config")
        Files.writeString(config, "[default]\nregion = us-east-1\n")
        System.setProperty("aws.sharedCredentialsFile", credentials.toString())
        System.setProperty("aws.configFile", config.toString())
    }

    @After
    fun restore() {
        saved.forEach { (name, value) -> if (value == null) System.clearProperty(name) else System.setProperty(name, value) }
        dir.toFile().deleteRecursively()
    }

    private val local = MediaSettings(endpoint = "http://127.0.0.1:8333")
    private val aws = MediaSettings(endpoint = null)

    /** The environment's key pair is read first; these tests need a process without one. */
    private val environmentHasKey = System.getenv("AWS_ACCESS_KEY_ID") != null || System.getenv("AWS_SECRET_ACCESS_KEY") != null

    @Test
    fun `the local store never signs with a profile's key`() {
        assumeFalse("the environment has a key pair, which is read first", environmentHasKey)
        assertFailsWith<SdkClientException> { S3ObjectStore.credentialsFor(local).resolveCredentials() }
        // Amazon S3 still finds it through the default chain, as a deployment's profile or role.
        assertEquals("PROFILEKEY", S3ObjectStore.credentialsFor(aws).resolveCredentials().accessKeyId())
    }

    @Test
    fun `the local store signs with the key pair it is given`() {
        assumeFalse("the environment has a key pair, which is read first", environmentHasKey)
        System.setProperty("aws.accessKeyId", "local-dev-only")
        System.setProperty("aws.secretAccessKey", "local-secret")
        val resolved = S3ObjectStore.credentialsFor(local).resolveCredentials()
        assertEquals("local-dev-only", resolved.accessKeyId())
        assertEquals("local-secret", resolved.secretAccessKey())
    }

    @Test
    fun `the local store signs with the key pair from env file, never the profile's`() {
        assumeFalse("the environment has a key pair, which is read first", environmentHasKey)
        val fromFile = AwsBasicCredentials.create("local-dev-only", "file-secret")
        val resolved = S3ObjectStore.credentialsFor(local, fromFile).resolveCredentials()
        assertEquals("local-dev-only", resolved.accessKeyId())
        assertEquals("file-secret", resolved.secretAccessKey())
        // A key pair set for the process still wins over the file, as it does for Docker Compose.
        System.setProperty("aws.accessKeyId", "process-key")
        System.setProperty("aws.secretAccessKey", "process-secret")
        assertEquals("process-key", S3ObjectStore.credentialsFor(local, fromFile).resolveCredentials().accessKeyId())
    }
}
