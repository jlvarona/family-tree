package com.moxietech.family_tree.ui

/** The browser's local date as YYYYMMDD. */
private fun jsToday(): Int = js("(function(){var d=new Date();return d.getFullYear()*10000+(d.getMonth()+1)*100+d.getDate();})()")

internal actual fun platformToday(): Long = jsToday().let { epochDay(it / 10000, it / 100 % 100, it % 100) }

/** The week's first day for the locale, 1 (Monday) to 7, or 0 in a browser without week data (Firefox). */
private fun jsFirstWeekday(tag: String): Int = js(
    "(function(t){try{var l=new Intl.Locale(t);var w=l.getWeekInfo?l.getWeekInfo():l.weekInfo;return w&&w.firstDay?w.firstDay:0;}catch(e){return 0;}})(tag)",
)

/** The locale's region, or the likely one for a language alone; empty if unknown. */
private fun jsRegion(tag: String): String = js(
    "(function(t){try{var l=new Intl.Locale(t);return l.region||l.maximize().region||'';}catch(e){return '';}})(tag)",
)

internal actual fun platformFirstWeekday(languageTag: String): Int =
    jsFirstWeekday(languageTag).takeIf { it in 1..7 } ?: firstWeekdayOf(jsRegion(languageTag))

private val SUNDAY_FIRST = (
    "AG AS BD BR BS BT BW BZ CA CO DM DO ET GT GU HK HN ID IL IN JM JP KE KH KR LA MH MM MO MT MX MZ NI NP PA PE PH PK " +
        "PR PT PY SA SG SV TH TT TW UM US VE VI WS YE ZA ZW"
    ).split(' ').toSet()
private val SATURDAY_FIRST = "AF BH DJ DZ EG IQ IR JO KW LY OM QA SD SY".split(' ').toSet()

/** Unicode CLDR's first day of the week by region; Monday elsewhere, except Friday in the Maldives. */
internal fun firstWeekdayOf(region: String): Int = when (region.uppercase()) {
    in SUNDAY_FIRST -> 7
    in SATURDAY_FIRST -> 6
    "MV" -> 5
    else -> 1
}
