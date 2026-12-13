package com.moxietech.family_tree.server.config

import com.moxietech.family_tree.LOCAL_STORE_VARIABLES
import com.moxietech.family_tree.dotEnvProblem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * FT-146 review: Docker Compose gives the photo store the key pair and bucket in `.env`, and
 * `:server:run` gives the server the same file. Read differently (an inline comment kept, quotes
 * kept), the server signs with another key and every photo fails again, so the server reads
 * `.env` with Compose's results, and refuses a value it can't read as Compose does.
 */
class LocalDotEnvTest {

    /** Synthetic entries, each with the value Docker Compose v5 gives it (checked against it below). */
    private val composeCases = linkedMapOf(
        "PLAIN" to ("PLAIN=local-dev-only" to "local-dev-only"),
        "COMMENTED" to ("COMMENTED=local-dev-only # the store's key" to "local-dev-only"),
        "TAB_HASH" to ("TAB_HASH=v2\t# kept" to "v2\t# kept"),
        "HASH_INSIDE" to ("HASH_INSIDE=v#x" to "v#x"),
        "HASH_FIRST" to ("HASH_FIRST= #c" to "#c"),
        "TWO_COMMENTS" to ("TWO_COMMENTS=x #c # d" to "x"),
        "DOUBLE" to ("DOUBLE=\"<any random string>\" # quoted secret" to "<any random string>"),
        "SINGLE" to ("SINGLE='it is # not a comment' # but this is" to "it is # not a comment"),
        "SINGLE_DOLLAR" to ("SINGLE_DOLLAR='a\$b'" to "a\$b"),
        "EXPORTED" to ("export EXPORTED = \"q d\"  " to "q d"),
        "YAML" to ("YAML: yaml-style" to "yaml-style"),
        "SPACED" to ("  SPACED  =  spaced  " to "spaced"),
        "MULTI" to ("MULTI=\"multi\nline\"" to "multi\nline"),
        "CRLF" to ("CRLF=windows\r" to "windows"),
        "LATER" to ("LATER=first\nLATER=second" to "second"),
        "AFTER_COMMENT" to ("AFTER_COMMENT=v1\n# AFTER_COMMENT=v2" to "v1"),
    )

    /**
     * Entries Compose accepts but rewrites (escapes), each of whose closing quote follows a
     * backslash. They come first in the file: skipping them must not lose the entries after them.
     */
    private val escapedEntries = linkedMapOf(
        "PATH_DOUBLE" to "PATH_DOUBLE=\"C:\\somewhere\\\\\"", // "C:\somewhere\\": ends at the last quote
        "PATH_SINGLE" to "PATH_SINGLE='C:\\somewhere\\\\' # a comment",
        "QUOTE_DOUBLE" to "QUOTE_DOUBLE=\"a\\\"b # still inside\"",
        "QUOTE_SINGLE" to "QUOTE_SINGLE='a\\'b'",
    )

    private fun composeFile() =
        (escapedEntries.values + composeCases.values.map { it.first }).joinToString("\n") + "\n"

    @Test
    fun `values read as Docker Compose reads them`() {
        val parsed = DotEnv.parse(composeFile())
        composeCases.forEach { (name, case) ->
            assertEquals(DotEnvValue.Read(case.second), parsed[name], "$name from ${case.first}")
        }
        escapedEntries.forEach { (name, line) -> assertEquals(DotEnvValue.Unsupported, parsed[name], line) }
    }

    @Test
    fun `an escaped backslash before a closing quote doesn't hide the store's settings`() {
        // PR #76 review: a Windows path ending in an escaped backslash, above the storage variables.
        val env = LocalDotEnv(
            DotEnv.parse(
                "OTHER_PATH=\"C:\\somewhere\\\\\"\n" +
                    "AWS_ACCESS_KEY_ID=local-dev-only\n" +
                    "AWS_SECRET_ACCESS_KEY='synthetic secret'\n" +
                    "MEDIA_S3_BUCKET=family-tree-media\n",
            ),
        ) { null }
        assertEquals("local-dev-only", env.value("AWS_ACCESS_KEY_ID"))
        assertEquals("synthetic secret", env.value("AWS_SECRET_ACCESS_KEY"))
        assertEquals("family-tree-media", env.value("MEDIA_S3_BUCKET"))
        assertNull(env.value("OTHER_PATH"))
    }

    @Test
    fun `values Compose would rewrite are not used`() {
        val parsed = DotEnv.parse(
            """
            EXPANDED=a${'$'}{HOME}b
            DOLLAR_IN_DOUBLE="a${'$'}b"
            ESCAPED="a\tb"
            BACKSLASH_IN_SINGLE='a\b'
            UNQUOTED_BACKSLASH=a\b
            """.trimIndent(),
        )
        listOf("EXPANDED", "DOLLAR_IN_DOUBLE", "ESCAPED", "BACKSLASH_IN_SINGLE", "UNQUOTED_BACKSLASH").forEach {
            assertEquals(DotEnvValue.Unsupported, parsed[it], it)
        }
        val env = LocalDotEnv(parsed) { null }
        assertNull(env.value("EXPANDED"))
        assertEquals(listOf("EXPANDED", "ESCAPED"), env.unsupported(listOf("EXPANDED", "PLAIN", "ESCAPED")))
        val message = dotEnvProblem(listOf("AWS_SECRET_ACCESS_KEY"))!!
        assertTrue("AWS_SECRET_ACCESS_KEY" in message)
        assertNull(dotEnvProblem(emptyList()))
    }

    @Test
    fun `lines Compose rejects give nothing`() {
        val parsed = DotEnv.parse("JUNK='a' tail\nNO_VALUE\nBAD KEY=1\nOPEN='unterminated\n")
        assertTrue(parsed.isEmpty(), parsed.toString())
    }

    @Test
    fun `the environment wins over the file, as for Compose`() {
        val env = LocalDotEnv(DotEnv.parse("A=from-file\nB=from-file\nC=from-file\nD=\n")) {
            mapOf("A" to "from-shell", "B" to "")[it]
        }
        assertEquals("from-shell", env.value("A"))
        assertEquals("from-file", env.value("B"))
        assertEquals("from-file", env.value("C"))
        assertNull(env.value("D"))
        assertNull(env.value("MISSING"))
    }

    @Test
    fun `the parser agrees with docker compose config`() {
        assumeTrue("docker compose is not available", dockerCompose("version") != null)
        val dir = Files.createTempDirectory("ft146-dotenv")
        try {
            Files.writeString(dir.resolve(".env"), composeFile())
            Files.writeString(
                dir.resolve("compose.yaml"),
                "services:\n  probe:\n    image: busybox\n    environment:\n" +
                    composeCases.keys.joinToString("") { "      $it: \${$it:-}\n" },
            )
            val output = dockerCompose("--project-directory", dir.toString(), "config", "--format", "json")
            requireNotNull(output) { "docker compose config failed" }
            val environment = Json.parseToJsonElement(output).jsonObject["services"]!!.jsonObject["probe"]!!
                .jsonObject["environment"]!!.jsonObject
            val parsed = DotEnv.parse(composeFile())
            composeCases.keys.forEach { name ->
                // compose config writes a literal $ as $$.
                val composeValue = environment[name]!!.jsonPrimitive.content.replace("$$", "$")
                assertEquals(DotEnvValue.Read(composeValue), parsed[name], name)
            }
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a file saved with a byte order mark keeps its first variable, as in Compose`() {
        // PR #76 review: Compose reads a UTF-8 file with a BOM; the store's key on the first line must survive.
        val storage = linkedMapOf(
            "AWS_ACCESS_KEY_ID" to "synthetic-local-key",
            "AWS_SECRET_ACCESS_KEY" to "synthetic secret",
            "MEDIA_S3_BUCKET" to "synthetic-bucket",
        )
        val text = "AWS_ACCESS_KEY_ID=synthetic-local-key\nAWS_SECRET_ACCESS_KEY='synthetic secret'\nMEDIA_S3_BUCKET=synthetic-bucket\n"
        val dir = Files.createTempDirectory("ft146-bom")
        try {
            val file = dir.resolve(".env")
            Files.write(file, byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + text.toByteArray())
            // Read from the file as the server reads it, with no shell variables.
            val env = LocalDotEnv.read(file) { null }
            storage.forEach { (name, value) -> assertEquals(value, env.value(name), name) }

            assumeTrue("docker compose is not available", dockerCompose("version") != null)
            Files.writeString(
                dir.resolve("compose.yaml"),
                "services:\n  probe:\n    image: busybox\n    environment:\n" +
                    storage.keys.joinToString("") { "      $it: \${$it:-}\n" },
            )
            val output = dockerCompose("--project-directory", dir.toString(), "config", "--format", "json")
            requireNotNull(output) { "docker compose config failed" }
            val environment = Json.parseToJsonElement(output).jsonObject["services"]!!.jsonObject["probe"]!!
                .jsonObject["environment"]!!.jsonObject
            storage.keys.forEach { name -> assertEquals(environment[name]!!.jsonPrimitive.content, env.value(name), name) }
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    /** Runs `docker compose` without the tested names in its environment; its output, or null on failure. */
    private fun dockerCompose(vararg args: String): String? = runCatching {
        val process = ProcessBuilder(listOf("docker", "compose") + args)
            .apply { (composeCases.keys + escapedEntries.keys + LOCAL_STORE_VARIABLES).forEach { environment().remove(it) } }
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
        val output = process.inputStream.bufferedReader().readText()
        if (process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0) output else null
    }.getOrNull()
}
