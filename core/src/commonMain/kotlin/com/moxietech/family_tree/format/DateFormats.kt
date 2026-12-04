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
    private val yearFirstLanguages = setOf("zh", "ja", "ko", "hu", "lt", "mn", "sv")

    /** Locales written year-month-day although their language usually isn't (CLDR en-CA, fr-CA, en-SE). */
    private val yearFirstLocales = setOf("en-CA", "fr-CA", "en-SE")

    /** [name] as a format, or null when it isn't one (an answer from a newer server, a typo). */
    fun of(name: String?): DateFormat? = DateFormat.entries.firstOrNull { it.name == name }

    /**
     * The format dates are written in: the account's [preference], or for [DateFormat.AUTO]
     * the platform locale's usual one (FT-141, user decision: language and region).
     *
     * [platformOrder] is the order the platform itself uses for that locale, read from its
     * short date pattern (PR #53 review: `java.text` on the JVM and Android, `Intl` on the
     * web, `NSDateFormatter` on iOS; see [orderOfPattern]) and it decides whenever known. Only
     * without it does a fallback by language, then locale, apply, close to the Unicode CLDR
     * short patterns but not a copy of them:
     * - year-month-day for languages written that way (zh, ja, ko, hu, lt, mn, sv) and for
     *   en-CA, fr-CA and en-SE;
     * - month/day/year only for English and Filipino in the US, its territories and the
     *   Philippines (`es-US` stays day/month/year);
     * - day/month/year for any other locale with a region (`es-CA`, `en-GB`, `en-LT`);
     * - with no region, Spanish is day/month/year and anything else names the month, which no
     *   reader can misread.
     * Never returns [DateFormat.AUTO].
     */
    fun effective(preference: DateFormat, language: String, region: String?, platformOrder: DateFormat? = null): DateFormat {
        if (preference != DateFormat.AUTO) return preference
        platformOrder?.takeIf { it != DateFormat.AUTO }?.let { return it }
        val lang = language.trim().lowercase()
        val area = region?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        return when {
            lang in yearFirstLanguages -> DateFormat.YEAR_MONTH_DAY
            area != null && "$lang-$area" in yearFirstLocales -> DateFormat.YEAR_MONTH_DAY
            area != null && area in monthFirst && lang in monthFirstLanguages -> DateFormat.MONTH_DAY_YEAR
            area != null -> DateFormat.DAY_MONTH_YEAR
            lang == "es" -> DateFormat.DAY_MONTH_YEAR
            else -> DateFormat.MONTH_NAME
        }
    }

    /**
     * The numeric order of a platform date pattern or of formatted parts: the order in which
     * day, month and year first appear. A pattern like `d/M/yy`, `M/d/yy`, `y-MM-dd` or
     * `y. MM. dd.` (letters `d`, `M` or `L`, `y`), or parts like `dmy`. Null when it doesn't
     * show all three.
     */
    fun orderOfPattern(pattern: String): DateFormat? {
        var inQuote = false
        val order = buildList {
            for (c in pattern) {
                if (c == '\'') {
                    inQuote = !inQuote
                    continue
                }
                if (inQuote) continue
                val part = when (c) {
                    'd' -> 'd'
                    'M', 'L', 'm' -> 'm'
                    'y', 'Y' -> 'y'
                    else -> null
                } ?: continue
                if (part !in this) add(part)
            }
        }.joinToString("")
        return when (order) {
            "dmy" -> DateFormat.DAY_MONTH_YEAR
            "mdy" -> DateFormat.MONTH_DAY_YEAR
            "ymd" -> DateFormat.YEAR_MONTH_DAY
            else -> null
        }
    }
}
