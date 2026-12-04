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

    /** Regions where month/day/year is usual, for the languages in [monthFirstLanguages] only. */
    private val monthFirst = setOf("US", "PH", "FM", "MH", "PW", "AS", "GU", "MP", "PR", "UM", "VI")

    /** Languages written month/day/year in those regions (en-US, fil-PH); others there keep their own order (es-US is d/M/y). */
    private val monthFirstLanguages = setOf("en", "fil", "tl")

    /** Languages written year-month-day wherever they are used. */
    private val yearFirstLanguages = setOf("zh", "ja", "ko", "hu", "lt", "mn")

    /** Regions whose usual order is year-month-day whatever the language (en-CA and fr-CA, sv-SE). */
    private val yearFirst = setOf("CN", "JP", "KR", "KP", "TW", "HU", "LT", "MN", "SE", "CA")

    /** [name] as a format, or null when it isn't one (an answer from a newer server, a typo). */
    fun of(name: String?): DateFormat? = DateFormat.entries.firstOrNull { it.name == name }

    /**
     * The format dates are written in: the account's [preference], or for [DateFormat.AUTO]
     * the platform locale's usual one, from its language and region together (FT-141, user
     * decision; PR #53 review). A mapping that follows the Unicode CLDR short date patterns
     * of the locales people use, since common code can't read the platform's own:
     * - year-month-day for languages written that way anywhere (zh, ja, ko, hu, lt, mn) and in
     *   regions where every language is (CN, JP, KR, KP, TW, HU, LT, MN, SE, CA);
     * - month/day/year only for English and Filipino in the US, its territories and the
     *   Philippines; other languages there keep their own order (`es-US` is day/month/year);
     * - day/month/year in any other region, the most common order (`en-GB`, `es-MX`, an
     *   unknown region);
     * - with no region, Spanish is day/month/year and anything else names the month, which no
     *   reader can misread.
     * Never returns [DateFormat.AUTO].
     */
    fun effective(preference: DateFormat, language: String, region: String?): DateFormat {
        if (preference != DateFormat.AUTO) return preference
        val lang = language.trim().lowercase()
        val area = region?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        return when {
            lang in yearFirstLanguages -> DateFormat.YEAR_MONTH_DAY
            area != null && area in yearFirst -> DateFormat.YEAR_MONTH_DAY
            area != null && area in monthFirst && lang in monthFirstLanguages -> DateFormat.MONTH_DAY_YEAR
            area != null -> DateFormat.DAY_MONTH_YEAR
            lang == "es" -> DateFormat.DAY_MONTH_YEAR
            else -> DateFormat.MONTH_NAME
        }
    }
}
