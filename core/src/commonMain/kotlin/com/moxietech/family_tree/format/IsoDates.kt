package com.moxietech.family_tree.format

import com.moxietech.family_tree.domain.GedcomDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

/**
 * FT-140: a date as stored and exchanged, ISO 8601 with the ISO 8601-2 (EDTF) forms
 * genealogy needs (decisions table, "Dates: storage, validation and format"):
 *
 * | Meaning | Text |
 * | --- | --- |
 * | exact, month, year | `1901-03-12`, `1901-03`, `1901` |
 * | about (any precision) | `1890~`, `1901-03~` |
 * | before | `[..1901-03-12]` |
 * | after | `[1890..]` |
 * | between: one date in the range | `[1880..1885]` |
 * | period: something that lasted | `1880/1885`, `1880/..`, `../1885` |
 *
 * Years are four digits, negative for years before 1 AD (`-0044`; ISO year 0 is 1 BC).
 * Only these exact spellings are accepted: there is one way to write each date, so a
 * stored value is always its own canonical form.
 */
sealed interface IsoDate {
    val iso: String
    val earliest: LocalDate?
    val latest: LocalDate?

    /** A single date at year, month or day precision; [approximate] is EDTF `~`. */
    data class Point(val year: Int, val month: Int? = null, val day: Int? = null, val approximate: Boolean = false) : IsoDate {
        init {
            require(day == null || month != null) { "a day needs a month" }
        }

        override val iso: String get() = plain + if (approximate) "~" else ""

        /** The point without the approximate mark, as written inside ranges and periods. */
        val plain: String
            get() = buildString {
                append(IsoDates.year(year))
                month?.let { append('-').append(it.toString().padStart(2, '0')) }
                day?.let { append('-').append(it.toString().padStart(2, '0')) }
            }

        override val earliest: LocalDate? get() = IsoDates.bounds(this)?.first
        override val latest: LocalDate? get() = IsoDates.bounds(this)?.second
    }

    /** On or before [point]: EDTF `[..point]`. */
    data class Before(val point: Point) : IsoDate {
        override val iso: String get() = "[..${point.plain}]"
        override val earliest: LocalDate? get() = null
        override val latest: LocalDate? get() = point.latest
    }

    /** On or after [point]: EDTF `[point..]`. */
    data class After(val point: Point) : IsoDate {
        override val iso: String get() = "[${point.plain}..]"
        override val earliest: LocalDate? get() = point.earliest
        override val latest: LocalDate? get() = null
    }

    /** One date somewhere from [start] to [end]: EDTF `[start..end]`. */
    data class Between(val start: Point, val end: Point) : IsoDate {
        override val iso: String get() = "[${start.plain}..${end.plain}]"
        override val earliest: LocalDate? get() = start.earliest
        override val latest: LocalDate? get() = end.latest
    }

    /** Something that lasted from [start] to [end] (either open): an EDTF interval. */
    data class Period(val start: Point?, val end: Point?) : IsoDate {
        init {
            require(start != null || end != null) { "a period needs at least one end" }
        }

        override val iso: String get() = "${start?.plain ?: ".."}/${end?.plain ?: ".."}"
        override val earliest: LocalDate? get() = start?.earliest
        override val latest: LocalDate? get() = end?.latest
    }
}

object IsoDates {

    /** Years of uncertainty added on each side of an approximate (`~`) date. */
    const val APPROXIMATE_YEARS = 2

    /**
     * Inclusive range of the PostgreSQL `date` columns that store the bounds: 4714-11-24 BC
     * (proleptic ISO -4713-11-24) to 5874897-12-31 AD. A date whose bounds fall outside it
     * is not valid.
     */
    private val MIN_STORABLE_DATE = LocalDate(-4713, 11, 24)
    private val MAX_STORABLE_DATE = LocalDate(5_874_897, 12, 31)

    private const val POINT = "(-?\\d{4})(?:-(\\d{2})(?:-(\\d{2}))?)?"
    // Every `]` escaped: JavaScript regexes with the unicode flag refuse a bare one.
    private val point = Regex("^$POINT$")
    private val approximate = Regex("^$POINT~$")
    private val before = Regex("^\\[\\.\\.$POINT\\]$")
    private val after = Regex("^\\[$POINT\\.\\.\\]$")
    private val between = Regex("^\\[$POINT\\.\\.$POINT\\]$")
    private val period = Regex("^(?:$POINT|\\.\\.)/(?:$POINT|\\.\\.)$")

    /** [text] as a valid stored date, or null (wrong form, impossible day, reversed range, out of range). */
    fun parse(text: String): IsoDate? {
        val date = shape(text) ?: return null
        return date.takeIf(::isValid)
    }

    fun isValid(text: String): Boolean = parse(text) != null

    /** The stored date and its sortable bounds, or null when [text] isn't a valid date. */
    fun toGedcomDate(text: String): GedcomDate? = parse(text)?.let { GedcomDate(value = it.iso, earliest = it.earliest, latest = it.latest) }

    private fun shape(text: String): IsoDate? {
        point.matchEntire(text)?.let { return pointOf(it.groupValues, 1) }
        approximate.matchEntire(text)?.let { return pointOf(it.groupValues, 1)?.copy(approximate = true) }
        before.matchEntire(text)?.let { m -> return pointOf(m.groupValues, 1)?.let(IsoDate::Before) }
        after.matchEntire(text)?.let { m -> return pointOf(m.groupValues, 1)?.let(IsoDate::After) }
        between.matchEntire(text)?.let { m ->
            val start = pointOf(m.groupValues, 1) ?: return null
            val end = pointOf(m.groupValues, 4) ?: return null
            return IsoDate.Between(start, end)
        }
        period.matchEntire(text)?.let { m ->
            val start = pointOf(m.groupValues, 1)
            val end = pointOf(m.groupValues, 4)
            if (start == null && end == null) return null
            // An end that was written but isn't a point (impossible here: the regex only allows a point or "..").
            return IsoDate.Period(start, end)
        }
        return null
    }

    /** A point from three regex groups starting at [first]: year, optional month, optional day. */
    private fun pointOf(groups: List<String>, first: Int): IsoDate.Point? {
        val yearText = groups.getOrNull(first)?.takeIf { it.isNotEmpty() } ?: return null
        val year = yearText.toInt()
        val month = groups.getOrNull(first + 1)?.takeIf { it.isNotEmpty() }?.toInt()
        val day = groups.getOrNull(first + 2)?.takeIf { it.isNotEmpty() }?.toInt()
        if (month != null && month !in 1..12) return null
        if (day != null && (month == null || day !in 1..daysInMonth(year, month))) return null
        return IsoDate.Point(year, month, day)
    }

    private fun isValid(date: IsoDate): Boolean = when (date) {
        is IsoDate.Point -> bounds(date) != null
        is IsoDate.Before -> bounds(date.point) != null
        is IsoDate.After -> bounds(date.point) != null
        is IsoDate.Between -> inOrder(date.start, date.end)
        is IsoDate.Period -> {
            val start = date.start
            val end = date.end
            when {
                start != null && end != null -> inOrder(start, end)
                else -> (start ?: end)?.let { bounds(it) != null } == true
            }
        }
    }

    /** Both points valid and [start] not after [end] at either bound. */
    private fun inOrder(start: IsoDate.Point, end: IsoDate.Point): Boolean {
        val a = bounds(start) ?: return false
        val b = bounds(end) ?: return false
        return a.first <= b.first && a.second <= b.second
    }

    /** A point's earliest and latest day, widened for an approximate point; null when not storable. */
    internal fun bounds(point: IsoDate.Point): Pair<LocalDate, LocalDate>? {
        val (startYear, endYear) = if (point.approximate) {
            (point.year - APPROXIMATE_YEARS) to (point.year + APPROXIMATE_YEARS)
        } else {
            point.year to point.year
        }
        val start = when {
            point.approximate -> date(startYear, 1, 1)
            else -> date(startYear, point.month ?: 1, point.day ?: 1)
        } ?: return null
        val end = when {
            point.approximate -> date(endYear, 12, 31)
            point.day != null -> date(endYear, point.month!!, point.day)
            point.month != null -> date(endYear, point.month, daysInMonth(endYear, point.month))
            else -> date(endYear, 12, 31)
        } ?: return null
        return start to end
    }

    private fun date(year: Int, month: Int, day: Int): LocalDate? {
        val date = runCatching { LocalDate(year, Month(month), day) }.getOrNull() ?: return null
        return date.takeIf { it >= MIN_STORABLE_DATE && it <= MAX_STORABLE_DATE }
    }

    internal fun daysInMonth(year: Int, month: Int): Int {
        val leap = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
        return when (month) {
            2 -> if (leap) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
    }

    /** A year as ISO 8601 writes it: four digits, `-` before years before 1 AD. */
    internal fun year(year: Int): String = if (year < 0) "-" + (-year).toString().padStart(4, '0') else year.toString().padStart(4, '0')
}
