package com.moxietech.family_tree.server.config

import java.nio.file.Files
import java.nio.file.Path

/**
 * FT-146: the git-ignored `.env` that Docker Compose reads for the local photo store, read the
 * same way so the server signs with the store's own key pair and uses its bucket. `:server:run`
 * names the file in the `family_tree.dotEnv` system property; nothing else sets it, so a
 * deployed server never reads one.
 *
 * A non-empty variable in the process environment wins, as it does for Compose. A value Compose
 * would change (variable expansion with `$` outside single quotes, or a `\` escape) is
 * [DotEnvValue.Unsupported] rather than read differently from the store: the server then warns
 * and uses nothing from it.
 */
class LocalDotEnv(
    private val values: Map<String, DotEnvValue>,
    private val environment: (String) -> String? = System::getenv,
) {
    /** The environment's non-empty value, otherwise the file's, otherwise null. */
    fun value(name: String): String? =
        environment(name)?.takeIf { it.isNotEmpty() }
            ?: (values[name] as? DotEnvValue.Read)?.text?.takeIf { it.isNotEmpty() }

    /** Of [names], those the environment doesn't set and the file gives in a form the server can't read like Compose. */
    fun unsupported(names: Collection<String>): List<String> =
        names.filter { environment(it).isNullOrEmpty() && values[it] == DotEnvValue.Unsupported }

    companion object {
        const val PROPERTY = "family_tree.dotEnv"

        /** The file `:server:run` names, or an empty one when no file is named or it doesn't exist. */
        fun fromRunTask(): LocalDotEnv = read(System.getProperty(PROPERTY)?.takeIf { it.isNotBlank() }?.let(Path::of))

        /** [path] read as UTF-8, or nothing when it is null or not a file. */
        fun read(path: Path?, environment: (String) -> String? = System::getenv): LocalDotEnv {
            val text = path?.takeIf(Files::isRegularFile)?.let(Files::readString).orEmpty()
            return LocalDotEnv(DotEnv.parse(text), environment)
        }
    }
}

sealed interface DotEnvValue {
    data class Read(val text: String) : DotEnvValue

    /** Written in a form whose value Compose computes (expansion or escapes); not used. */
    data object Unsupported : DotEnvValue
}

/**
 * The subset of Docker Compose's `.env` syntax a local key pair needs, with Compose's results:
 * `#` comment lines, an optional `export`, `KEY=value` or `KEY: value` with spaces around either,
 * unquoted values ending at the line's end or at ` #` (a space, then `#`) with trailing
 * whitespace dropped, and values in single or double quotes, which may span lines and may be
 * followed by a comment (a quote after an odd number of backslashes doesn't end them). A later
 * line wins. Lines Compose would reject are skipped; an entry with an unsupported value is
 * skipped without affecting the lines after it.
 */
object DotEnv {
    private const val KEY_SYMBOLS = "_.-[]"

    fun parse(text: String): Map<String, DotEnvValue> {
        // Compose also reads a file saved with a UTF-8 byte order mark, which would otherwise hide the first key.
        val s = text.removePrefix("﻿").replace("\r\n", "\n")
        val result = linkedMapOf<String, DotEnvValue>()
        var i = 0
        while (i < s.length) {
            while (i < s.length && s[i].isWhitespace()) i++
            if (i >= s.length) break
            val lineEnd = s.indexOf('\n', i).let { if (it < 0) s.length else it }
            if (s[i] == '#') {
                i = lineEnd + 1
                continue
            }
            var start = i
            if (s.startsWith("export", start) && start + 6 < lineEnd && s[start + 6].isInlineSpace()) {
                start += 6
                while (start < lineEnd && s[start].isInlineSpace()) start++
            }
            val separator = (start until lineEnd).firstOrNull { s[it] == '=' || s[it] == ':' }
            val key = separator?.let { s.substring(start, it).trim() }
            if (separator == null || key.isNullOrEmpty() || !key.all { it.isLetterOrDigit() || it in KEY_SYMBOLS }) {
                i = lineEnd + 1
                continue
            }
            var v = separator + 1
            while (v < lineEnd && s[v].isInlineSpace()) v++
            if (v < s.length && (s[v] == '\'' || s[v] == '"')) {
                val quote = s[v]
                val close = closingQuote(s, v + 1, quote)
                // Compose rejects the whole file then, so the store doesn't start either.
                if (close < 0) break
                val raw = s.substring(v + 1, close)
                val end = s.indexOf('\n', close).let { if (it < 0) s.length else it }
                val rest = s.substring(close + 1, end).trim()
                if (rest.isEmpty() || rest.startsWith("#")) {
                    result[key] = if ('\\' in raw || (quote == '"' && '$' in raw)) DotEnvValue.Unsupported else DotEnvValue.Read(raw)
                }
                i = end + 1
            } else {
                val raw = s.substring(v, lineEnd).substringBefore(" #").trimEnd()
                result[key] = if ('\\' in raw || '$' in raw) DotEnvValue.Unsupported else DotEnvValue.Read(raw)
                i = lineEnd + 1
            }
        }
        return result
    }

    /**
     * The index of the quote that ends a value whose text starts at [from], or -1. As in Compose,
     * in either kind of quotes a quote after an odd number of backslashes is escaped, and one after
     * an even number (a Windows path ending in an escaped backslash) ends the value.
     */
    private fun closingQuote(s: String, from: Int, quote: Char): Int {
        var backslashes = 0
        for (k in from until s.length) {
            when {
                s[k] == '\\' -> backslashes++
                s[k] == quote && backslashes % 2 == 0 -> return k
                else -> backslashes = 0
            }
        }
        return -1
    }

    private fun Char.isInlineSpace() = this != '\n' && isWhitespace()
}
