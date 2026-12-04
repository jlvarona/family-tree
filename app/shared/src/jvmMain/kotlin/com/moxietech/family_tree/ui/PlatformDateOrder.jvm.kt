package com.moxietech.family_tree.ui

import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.format.DateFormats
import java.text.SimpleDateFormat
import java.util.Locale

/** The JVM's short date pattern for the locale (CLDR data since JDK 9), e.g. `d/M/yy` for es-CA. */
internal actual fun platformDateOrder(languageTag: String): DateFormat? = runCatching {
    val format = java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT, Locale.forLanguageTag(languageTag))
    (format as? SimpleDateFormat)?.toPattern()?.let(DateFormats::orderOfPattern)
}.getOrNull()
