package com.moxietech.family_tree.format

/**
 * FT-140: the words a date is shown with, supplied by the client from its localized
 * resources (so `:core` holds no user-facing text). Templates use `%1$s` and `%2$s`.
 */
data class DateLabels(
    /** Twelve short month names, January first. */
    val months: List<String>,
    val about: String,
    val before: String,
    val after: String,
    val between: String,
    val period: String,
    val periodFrom: String,
    val periodTo: String,
    /** A year before 1 AD, given its BC number ("45 BC"). */
    val bc: String,
) {
    init {
        require(months.size == 12) { "twelve month names" }
    }
}

/**
 * FT-140: a stored date as people read it: "12 Mar 1901", "about 1890", "between 1880 and
 * 1885", "1880–1885". Never the raw ISO text, never a part that wasn't recorded, never less
 * uncertain than stored. FT-141 adds the user's preferred order; until then a day is shown
 * as day, month name, year in both languages.
 */
object DateDisplay {

    /** [value] for display; a value from before FT-140 is read through [DateText], and an unreadable one is shown as it is. */
    fun format(value: String, labels: DateLabels): String {
        val date = IsoDates.parse(value) ?: DateText.toIso(value)?.let(IsoDates::parse) ?: return value
        return when (date) {
            is IsoDate.Point -> if (date.approximate) fill(labels.about, point(date, labels)) else point(date, labels)
            is IsoDate.Before -> fill(labels.before, point(date.point, labels))
            is IsoDate.After -> fill(labels.after, point(date.point, labels))
            is IsoDate.Between -> fill(labels.between, point(date.start, labels), point(date.end, labels))
            is IsoDate.Period -> {
                val start = date.start
                val end = date.end
                when {
                    start != null && end != null -> fill(labels.period, point(start, labels), point(end, labels))
                    start != null -> fill(labels.periodFrom, point(start, labels))
                    else -> fill(labels.periodTo, point(end!!, labels))
                }
            }
        }
    }

    private fun point(p: IsoDate.Point, labels: DateLabels): String {
        // ISO year 0 is 1 BC, -1 is 2 BC, and so on.
        val year = if (p.year <= 0) fill(labels.bc, (1 - p.year).toString()) else p.year.toString()
        return buildString {
            p.day?.let { append(it).append(' ') }
            p.month?.let { append(labels.months[it - 1]).append(' ') }
            append(year)
        }
    }

    private fun fill(template: String, first: String, second: String = ""): String =
        template.replace("%1\$s", first).replace("%2\$s", second)
}
