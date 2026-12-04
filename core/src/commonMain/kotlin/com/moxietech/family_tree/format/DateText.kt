package com.moxietech.family_tree.format

/**
 * FT-140: the written date forms used before ISO storage ("12 Mar 1901", "abt 1890",
 * "bef 1901", "bet 1880 and 1885"; English or Spanish month abbreviations), read into
 * the stored ISO / EDTF form ([IsoDates]) and written back.
 *
 * Two uses, one grammar:
 * - **Compatibility:** dates written before FT-140 live on in audit snapshots (FT-016
 *   revert) and pending proposals (FT-014). [toIso] converts them, and the migration
 *   converts stored rows the same way. A valid ISO value passes through unchanged.
 * - **Interim entry:** until FT-131's date input, the relationship editor shows a stored
 *   date with [entryText] and reads what is typed back with [toIso]. Periods are written
 *   "from 1880 to 1885", "from 1880", "to 1885".
 *
 * Never guesses: a text it can't read is null, and nothing is invented (no missing day or
 * month filled in, no uncertainty dropped).
 */
object DateText {

    private val months: Map<String, Int> = buildMap {
        put("jan", 1); put("ene", 1)
        put("feb", 2)
        put("mar", 3)
        put("apr", 4); put("abr", 4)
        put("may", 5); put("mai", 5)
        put("jun", 6)
        put("jul", 7)
        put("aug", 8); put("ago", 8)
        put("sep", 9); put("set", 9)
        put("oct", 10)
        put("nov", 11)
        put("dec", 12); put("dic", 12)
    }

    private val entryMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /** [text] as a stored ISO / EDTF date, or null when it can't be read. Blank is null too. */
    fun toIso(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        IsoDates.parse(trimmed)?.let { return it.iso }
        val candidate = legacy(trimmed) ?: return null
        return IsoDates.parse(candidate)?.iso
    }

    /** [iso] in the written form [toIso] reads back; a value that isn't a valid date is returned as it is. */
    fun entryText(iso: String): String = when (val date = IsoDates.parse(iso)) {
        null -> iso
        is IsoDate.Point -> (if (date.approximate) "abt " else "") + point(date)
        is IsoDate.Before -> "bef " + point(date.point)
        is IsoDate.After -> "aft " + point(date.point)
        is IsoDate.Between -> "bet ${point(date.start)} and ${point(date.end)}"
        is IsoDate.Period -> {
            val start = date.start
            val end = date.end
            when {
                start != null && end != null -> "from ${point(start)} to ${point(end)}"
                start != null -> "from ${point(start)}"
                else -> "to ${point(end!!)}"
            }
        }
    }

    private fun point(p: IsoDate.Point): String = buildString {
        p.day?.let { append(it).append(' ') }
        p.month?.let { append(entryMonths[it - 1]).append(' ') }
        append(p.year)
    }

    /** The old written forms as an ISO candidate (still to be validated), or null. */
    private fun legacy(text: String): String? {
        val lower = text.lowercase()
        fun rest(): String = text.substringAfter(' ', "").trim()
        return when {
            lower.startsWith("bet ") || lower.startsWith("between ") -> {
                // An option, not an inline (?i): JavaScript regexes don't support inline flags.
                val parts = Regex("\\s+and\\s+", RegexOption.IGNORE_CASE).split(rest(), limit = 2)
                if (parts.size != 2) return null
                // Ends written at different precision become a conforming set range with the same window.
                val start = plain(parts[0])?.let(IsoDates::parse) as? IsoDate.Point ?: return null
                val end = plain(parts[1])?.let(IsoDates::parse) as? IsoDate.Point ?: return null
                IsoDates.between(start, end)?.iso ?: return null
            }
            lower.startsWith("from ") -> {
                val parts = Regex("\\s+to\\s+", RegexOption.IGNORE_CASE).split(rest(), limit = 2)
                val start = plain(parts[0]) ?: return null
                val end = if (parts.size == 2) plain(parts[1]) ?: return null else ".."
                "$start/$end"
            }
            lower.startsWith("to ") -> "../${plain(rest()) ?: return null}"
            lower.startsWith("abt ") || lower.startsWith("about ") || lower.startsWith("circa ") -> "${plain(rest()) ?: return null}~"
            lower.startsWith("c.") -> "${plain(text.drop(2)) ?: return null}~"
            lower.startsWith("bef ") || lower.startsWith("before ") -> "[..${plain(rest()) ?: return null}]"
            lower.startsWith("aft ") || lower.startsWith("after ") -> "[${plain(rest()) ?: return null}..]"
            else -> plain(text)
        }
    }

    /** One written point ("12 Mar 1901", "Mar 1901", "1901", "1901-03-12") as plain ISO, or null. */
    private fun plain(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        IsoDates.parse(text)?.let { return (it as? IsoDate.Point)?.takeIf { p -> !p.approximate }?.plain }
        val fields = text.split(Regex("\\s+"))
        return when (fields.size) {
            1 -> year(fields[0])?.let(IsoDates::year)
            2 -> {
                val month = month(fields[0]) ?: return null
                val year = year(fields[1]) ?: return null
                "${IsoDates.year(year)}-${pad(month)}"
            }
            3 -> {
                val day = fields[0].toIntOrNull() ?: return null
                val month = month(fields[1]) ?: return null
                val year = year(fields[2]) ?: return null
                "${IsoDates.year(year)}-${pad(month)}-${pad(day)}"
            }
            else -> null
        }
    }

    private fun year(text: String): Int? = text.toIntOrNull()?.takeIf { it in -9999..9999 }

    private fun month(text: String): Int? = if (text.length >= 3) months[text.lowercase().take(3)] else null

    private fun pad(n: Int): String = n.toString().padStart(2, '0')
}
