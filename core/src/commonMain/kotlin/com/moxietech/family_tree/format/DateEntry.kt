package com.moxietech.family_tree.format

/**
 * FT-131: a date typed by a person, in their [DateFormat] and the app's language, read into
 * its stored ISO 8601 / EDTF form (FT-140), and a stored date written back as editable text.
 *
 * - A single date in the format's order: `12/03/1901`, `03/1901`, `1901` (day/month/year);
 *   `03/12/1901` (month/day/year); `1901-03-12` (year-month-day); `12 Mar 1901` (month by
 *   name). Separators may be `/`, `.`, `-` or spaces, and a day or month may have one digit.
 *   A year-first date with four digits (`1901-03-12`) is unambiguous and read in every format.
 * - Uncertainty with the words dates are shown with ([DateLabels]): "about 1890",
 *   "before …", "after …", "between … and …", a period "1880–1885", "from …", "until …",
 *   "from … to …" ([DateLabels.periodWords]), and BC with its label. The written forms of
 *   FT-140 ("abt 1890", "bet 1880 and 1885", English and Spanish month abbreviations) are
 *   read too.
 * - Never a guess: a day or month that doesn't exist is [Problem.IMPOSSIBLE] (03/13/1901 in
 *   day/month/year is never read as 13 March), and a range whose start is after its end is
 *   [Problem.REVERSED]. Nothing missing is filled in.
 *
 * [text] reads back to the same value: what [text] writes, [read] reads ([DateDisplay]'s words
 * with zero-padded numbers).
 */
object DateEntry {

    enum class Problem { UNREADABLE, IMPOSSIBLE, REVERSED }

    sealed interface Result {
        /** Nothing typed: no date. */
        data object Empty : Result

        data class Valid(val iso: String) : Result

        data class Invalid(val problem: Problem) : Result
    }

    /** [iso] as editable text in [format]; a value that isn't a valid date is returned as it is. */
    fun text(iso: String, labels: DateLabels, format: DateFormat): String = DateDisplay.format(iso, labels, format)

    fun read(raw: String, labels: DateLabels, format: DateFormat): Result {
        val text = raw.trim().replace(Regex("\\s+"), " ")
        if (text.isEmpty()) return Result.Empty
        IsoDates.parse(text)?.let { return Result.Valid(it.iso) }

        val reader = Reader(labels, format)
        reader.composite(text)?.let { return it }
        // The FT-140 written forms ("abt 1890", "bet 1880 and 1885", "12 ene 1901" …).
        DateText.toIso(text)?.let { return Result.Valid(it) }
        return when (val point = reader.point(text)) {
            is PointRead.Ok -> valid(point.point)
            is PointRead.Bad -> Result.Invalid(point.problem)
        }
    }

    private fun valid(date: IsoDate): Result =
        IsoDates.parse(date.iso)?.let { Result.Valid(it.iso) } ?: Result.Invalid(Problem.IMPOSSIBLE)

    private sealed interface PointRead {
        data class Ok(val point: IsoDate.Point) : PointRead

        data class Bad(val problem: Problem) : PointRead
    }

    private class Reader(private val labels: DateLabels, private val format: DateFormat) {

        /** A template such as "about %1$s" or "between %1$s and %2$s" as a regex over typed text. */
        private fun pattern(template: String): Regex? {
            if (template.isBlank() || "%1\$s" !in template) return null
            val parts = template.trim().split("%1\$s", "%2\$s")
            // Words in any case and spacing; each `%n$s` a part. Escaped character by character:
            // no `\Q…\E`, which JavaScript regexes don't support.
            val body = parts.joinToString("\\s*(.+?)\\s*") { part ->
                part.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString("\\s+") { word -> word.map(::escape).joinToString("") }
            }
            return Regex("^\\s*$body\\s*$", RegexOption.IGNORE_CASE)
        }

        /** Only syntax characters: a unicode-mode JavaScript regex refuses any other escaped one (`\-`). */
        private fun escape(c: Char): String = if (c in "^$\\.*+?()[]{}|/") "\\$c" else c.toString()

        fun composite(text: String): Result? {
            pattern(labels.between)?.matchEntire(text)?.let { m -> return range(m.groupValues[1], m.groupValues[2], period = false) }
            pattern(labels.periodWords)?.matchEntire(text)?.let { m -> return range(m.groupValues[1], m.groupValues[2], period = true) }
            Regex("^(.+?)\\s*[–—]\\s*(.+)$").matchEntire(text)?.let { m -> return range(m.groupValues[1], m.groupValues[2], period = true) }
            Regex("^(.+?)\\s+-\\s+(.+)$").matchEntire(text)?.let { m -> return range(m.groupValues[1], m.groupValues[2], period = true) }
            pattern(labels.about)?.matchEntire(text)?.let { m -> return single(m.groupValues[1]) { valid(it.copy(approximate = true)) } }
            pattern(labels.before)?.matchEntire(text)?.let { m -> return single(m.groupValues[1]) { valid(IsoDate.Before(it)) } }
            pattern(labels.after)?.matchEntire(text)?.let { m -> return single(m.groupValues[1]) { valid(IsoDate.After(it)) } }
            pattern(labels.periodFrom)?.matchEntire(text)?.let { m -> return single(m.groupValues[1]) { valid(IsoDate.Period(it, null)) } }
            pattern(labels.periodTo)?.matchEntire(text)?.let { m -> return single(m.groupValues[1]) { valid(IsoDate.Period(null, it)) } }
            return null
        }

        private fun single(text: String, build: (IsoDate.Point) -> Result): Result = when (val p = point(text)) {
            is PointRead.Ok -> build(p.point)
            is PointRead.Bad -> Result.Invalid(p.problem)
        }

        private fun range(startText: String, endText: String, period: Boolean): Result {
            val start = when (val p = point(startText)) {
                is PointRead.Ok -> p.point
                is PointRead.Bad -> return Result.Invalid(p.problem)
            }
            val end = when (val p = point(endText)) {
                is PointRead.Ok -> p.point
                is PointRead.Bad -> return Result.Invalid(p.problem)
            }
            val date: IsoDate? = if (period) IsoDate.Period(start, end) else IsoDates.between(start, end)
            val valid = date?.let { IsoDates.parse(it.iso) }
            return when {
                valid != null -> Result.Valid(valid.iso)
                // Both ends are possible dates (checked above), so what's left is their order.
                else -> Result.Invalid(Problem.REVERSED)
            }
        }

        /**
         * One date, possibly BC ([DateLabels.bc]) or with a signed ISO year (`-0044-2-5`), in the
         * format's order. The era and sign are applied to the year before the date is checked
         * (PR #54 review): 29 February 45 BC is ISO year -44, a leap year, while AD 45 isn't, and
         * a leading minus is never dropped as if it were a separator.
         */
        fun point(raw: String): PointRead {
            val text = raw.trim()
            pattern(labels.bc)?.matchEntire(text)?.let { m -> return point(m.groupValues[1], Era.BC) }
            if (text.startsWith("-")) return point(text.drop(1), Era.SIGNED)
            return point(text, Era.AD)
        }

        /** How the year written is turned into an ISO year: as it is, 1 - year for BC, negative for a signed year. */
        private enum class Era { AD, BC, SIGNED }

        private fun point(raw: String, era: Era): PointRead {
            val text = raw.trim()
            // A sign or an era applies once: "--44" or "-44 BC" isn't a date.
            if (text.startsWith("-") || text.isEmpty()) return PointRead.Bad(Problem.UNREADABLE)
            val tokens = text.split(Regex("[/.\\-\\s,]+")).filter { it.isNotEmpty() }
            if (tokens.isEmpty() || tokens.size > 3) return PointRead.Bad(Problem.UNREADABLE)
            val named = tokens.indexOfFirst { month(it) != null && it.toIntOrNull() == null }
            if (named >= 0) return named(tokens, named, era)
            if (tokens.any { it.toIntOrNull() == null }) return PointRead.Bad(Problem.UNREADABLE)
            val numbers = tokens.map { it.toInt() }
            // A signed year is an ISO year, so written first; a four-digit year first is
            // year-month-day in every format (an ISO-like date).
            val yearFirst = era == Era.SIGNED || format == DateFormat.YEAR_MONTH_DAY ||
                (tokens.size > 1 && tokens[0].length == 4 && tokens.drop(1).all { it.length <= 2 })
            val (year, month, day) = when (numbers.size) {
                1 -> Triple(numbers[0], null, null)
                2 -> if (yearFirst) Triple(numbers[0], numbers[1], null) else Triple(numbers[1], numbers[0], null)
                else -> when {
                    yearFirst -> Triple(numbers[0], numbers[1], numbers[2])
                    format == DateFormat.MONTH_DAY_YEAR -> Triple(numbers[2], numbers[0], numbers[1])
                    else -> Triple(numbers[2], numbers[1], numbers[0])
                }
            }
            return build(isoYear(year, era) ?: return PointRead.Bad(Problem.UNREADABLE), month, day)
        }

        /** The ISO year for [written] in [era]; null for a BC year that isn't positive (there is no year 0 BC). */
        private fun isoYear(written: Int, era: Era): Int? = when (era) {
            Era.AD -> written
            Era.BC -> if (written > 0) 1 - written else null
            Era.SIGNED -> -written
        }

        /** A date with the month by name, in any order of day and year around it ("12 Mar 1901", "Mar 12 1901", "Mar 1901"). */
        private fun named(tokens: List<String>, at: Int, era: Era): PointRead {
            val month = month(tokens[at]) ?: return PointRead.Bad(Problem.UNREADABLE)
            val others = tokens.filterIndexed { i, _ -> i != at }
            if (others.any { it.toIntOrNull() == null }) return PointRead.Bad(Problem.UNREADABLE)
            return when (others.size) {
                1 -> build(isoYear(others[0].toInt(), era) ?: return PointRead.Bad(Problem.UNREADABLE), month, null)
                2 -> {
                    // The year is the last number written (or the one with more than two digits).
                    val yearIndex = others.indexOfFirst { it.length > 2 }.takeIf { it >= 0 } ?: 1
                    val year = isoYear(others[yearIndex].toInt(), era) ?: return PointRead.Bad(Problem.UNREADABLE)
                    build(year, month, others[1 - yearIndex].toInt())
                }
                else -> PointRead.Bad(Problem.UNREADABLE)
            }
        }

        private fun build(year: Int, month: Int?, day: Int?): PointRead {
            if (year < -9999 || year > 9999) return PointRead.Bad(Problem.IMPOSSIBLE)
            if (month != null && month !in 1..12) return PointRead.Bad(Problem.IMPOSSIBLE)
            if (day != null && (month == null || day !in 1..IsoDates.daysInMonth(year, month))) return PointRead.Bad(Problem.IMPOSSIBLE)
            return PointRead.Ok(IsoDate.Point(year, month, day)).checked()
        }

        /** Still inside the storable range. */
        private fun PointRead.Ok.checked(): PointRead = if (IsoDates.parse(point.iso) != null) this else PointRead.Bad(Problem.IMPOSSIBLE)

        /** A month name from the labels or the written forms' abbreviations (English and Spanish). */
        private fun month(token: String): Int? {
            val key = token.lowercase().trimEnd('.')
            if (key.length < 3) return null
            labels.months.forEachIndexed { i, name ->
                val n = name.lowercase().trimEnd('.')
                if (n.isNotEmpty() && (key.startsWith(n) || n.startsWith(key))) return i + 1
            }
            return DateText.toIso("$key 1901")?.let { (IsoDates.parse(it) as? IsoDate.Point)?.month }
        }
    }
}
