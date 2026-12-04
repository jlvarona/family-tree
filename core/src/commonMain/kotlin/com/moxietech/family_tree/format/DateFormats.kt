package com.moxietech.family_tree.format

/**
 * FT-141: how dates are written for a person: the order of day, month and year, or the month
 * by name (decisions table, "Dates: storage, validation and format"). It decides display and
 * keyboard entry only; stored dates stay ISO 8601 (FT-140). [AUTO] is the account's default:
 * the platform's locale decides ([DateFormats.effective]).
 */
enum class DateFormat {
    AUTO,

    /** 12/03/1901 */
    DAY_MONTH_YEAR,

    /** 03/12/1901 */
    MONTH_DAY_YEAR,

    /** 1901-03-12 */
    YEAR_MONTH_DAY,

    /** 12 Mar 1901 */
    MONTH_NAME,
}

object DateFormats {

    /** Regions whose usual numeric order is month/day/year. */
    private val monthFirst = setOf("US", "PH", "FM", "MH", "PW", "AS", "GU", "MP", "PR", "UM", "VI")

    /** Regions whose usual numeric order is year-month-day. */
    private val yearFirst = setOf("CN", "JP", "KR", "KP", "TW", "HU", "LT", "MN", "SE", "CA")

    /** [name] as a format, or null when it isn't one (an answer from a newer server, a typo). */
    fun of(name: String?): DateFormat? = DateFormat.entries.firstOrNull { it.name == name }

    /**
     * The format dates are written in: the account's [preference], or for [DateFormat.AUTO]
     * the platform locale's usual one (FT-141, user decision: language and region). A known
     * region decides its order (`US` month/day/year, `GB` day/month/year, `JP` year-month-day,
     * every other region day/month/year, the most common order). With no region, Spanish is
     * day/month/year and anything else is written with the month by name, which no reader can
     * misread. Never returns [DateFormat.AUTO].
     */
    fun effective(preference: DateFormat, language: String, region: String?): DateFormat {
        if (preference != DateFormat.AUTO) return preference
        val area = region?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        return when {
            area != null && area in monthFirst -> DateFormat.MONTH_DAY_YEAR
            area != null && area in yearFirst -> DateFormat.YEAR_MONTH_DAY
            area != null -> DateFormat.DAY_MONTH_YEAR
            language.trim().lowercase() == "es" -> DateFormat.DAY_MONTH_YEAR
            else -> DateFormat.MONTH_NAME
        }
    }
}
