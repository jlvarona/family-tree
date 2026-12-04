package com.moxietech.family_tree.ui

import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.format.DateFormats
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale

/** The system's pattern for day, month and year in the locale, e.g. `d/M/y` for es-CA. */
internal actual fun platformDateOrder(languageTag: String): DateFormat? {
    val locale = NSLocale(localeIdentifier = languageTag.replace('-', '_'))
    val pattern = NSDateFormatter.dateFormatFromTemplate("yMd", 0u, locale) ?: return null
    return DateFormats.orderOfPattern(pattern)
}
