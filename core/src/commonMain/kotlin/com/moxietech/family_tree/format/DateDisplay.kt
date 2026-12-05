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
    /** FT-131: a period in words, also read when typed ("from %1$s to %2$s", "de %1$s a %2$s"); blank for none. */
    val periodWords: String = "",
) {
    init {
        require(months.size == 12) { "twelve month names" }
    }
}

/**
 * FT-140: a stored date as people read it: "12 Mar 1901", "about 1890", "between 1880 and
 * 1885", "1880–1885". Never the raw ISO text, never a part that wasn't recorded, never less
 * uncertain than stored. FT-141: each date is written in the person's [DateFormat]
 * (12/03/1901, 03/12/1901, 1901-03-12 or 12 Mar 1901; a month alone 03/1901, 1901-03 or
 * Mar 1901); the qualifiers stay words in every format.
 */
object DateDisplay {

    /** [value] for display; a value from before FT-140 is read through [DateText], and an unreadable one is shown as it is. */
    fun format(value: String, labels: DateLabels, format: DateFormat = DateFormat.MONTH_NAME): String {
        val date = IsoDates.parse(value) ?: DateText.toIso(value)?.let(IsoDates::parse) ?: return value
        return when (date) {
            is IsoDate.Point -> if (date.approximate) fill(labels.about, point(date, labels, format)) else point(date, labels, format)
            is IsoDate.Before -> fill(labels.before, point(date.point, labels, format))
            is IsoDate.After -> fill(labels.after, point(date.point, labels, format))
            is IsoDate.Between -> fill(labels.between, point(date.start, labels, format), point(date.end, labels, format))
            is IsoDate.Period -> {
                val start = date.start
                val end = date.end
                when {
                    start != null && end != null -> fill(labels.period, point(start, labels, format), point(end, labels, format))
                    start != null -> fill(labels.periodFrom, point(start, labels, format))
                    else -> fill(labels.periodTo, point(end!!, labels, format))
                }
            }
        }
    }

    /**
     * FT-133: [value] shortened to years where that stays true, for narrow places (tree cards).
     * A date becomes its year ("12 Mar 1901" → "1901"), keeping "about"; a range or period keeps
     * its words with years ("between 1880 and 1885"; one year when both ends fall in it). "Before"
     * and "after" a day or month stay as written, since "before 1901" would wrongly exclude the
     * start of 1901. Never more certain than [format] would show.
     */
    fun formatYears(value: String, labels: DateLabels, format: DateFormat = DateFormat.MONTH_NAME): String {
        val date = IsoDates.parse(value) ?: DateText.toIso(value)?.let(IsoDates::parse) ?: return value
        fun year(p: IsoDate.Point) = IsoDate.Point(p.year, approximate = p.approximate)
        val shortened = when (date) {
            is IsoDate.Point -> year(date)
            is IsoDate.Before -> if (date.point.month == null) date else return format(value, labels, format)
            is IsoDate.After -> if (date.point.month == null) date else return format(value, labels, format)
            is IsoDate.Between -> if (date.start.year == date.end.year) IsoDate.Point(date.start.year) else IsoDate.Between(year(date.start), year(date.end))
            is IsoDate.Period -> IsoDate.Period(date.start?.let(::year), date.end?.let(::year))
        }
        return format(shortened.iso, labels, format)
    }

    private fun point(p: IsoDate.Point, labels: DateLabels, format: DateFormat): String {
        // ISO year 0 is 1 BC, -1 is 2 BC, and so on: written with its BC number and the BC label.
        val bc = p.year <= 0
        val year = (if (bc) 1 - p.year else p.year).toString()
        val day = p.day?.toString()?.padStart(2, '0')
        val month = p.month?.toString()?.padStart(2, '0')
        val body = when (format) {
            DateFormat.DAY_MONTH_YEAR -> listOfNotNull(day, month, year).joinToString("/")
            DateFormat.MONTH_DAY_YEAR -> listOfNotNull(month, day, year).joinToString("/")
            DateFormat.YEAR_MONTH_DAY -> listOfNotNull(year.padStart(4, '0'), month, day).joinToString("-")
            DateFormat.MONTH_NAME, DateFormat.AUTO -> listOfNotNull(p.day?.toString(), p.month?.let { labels.months[it - 1] }, year).joinToString(" ")
        }
        return if (bc) fill(labels.bc, body) else body
    }

    private fun fill(template: String, first: String, second: String = ""): String =
        template.replace("%1\$s", first).replace("%2\$s", second)
}
