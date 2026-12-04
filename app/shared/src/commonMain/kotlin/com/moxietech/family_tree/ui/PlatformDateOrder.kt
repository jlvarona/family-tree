package com.moxietech.family_tree.ui

import com.moxietech.family_tree.format.DateFormat

/**
 * FT-141 (PR #53 review): the numeric date order the platform itself uses for [languageTag]
 * (a BCP 47 tag such as `es-CA`), read from its short date pattern; null when it can't tell.
 * Automatic follows it, and `DateFormats.effective` falls back to its own mapping only
 * without it.
 */
internal expect fun platformDateOrder(languageTag: String): DateFormat?
