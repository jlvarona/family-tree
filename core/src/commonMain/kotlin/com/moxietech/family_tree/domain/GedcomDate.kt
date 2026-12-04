package com.moxietech.family_tree.domain

import kotlinx.datetime.LocalDate

/**
 * A genealogical date: its stored ISO 8601 / EDTF [value] (FT-140: `1901-03-12`, `1890~`,
 * `[..1901]`, `[1880..1885]`, `1880/1885` …) plus the sortable range derived from it, so
 * events and timelines can still be ordered. How it is shown is the client's
 * (`DateDisplay`), never the stored text.
 *
 * Never construct this directly from input: use
 * [com.moxietech.family_tree.format.IsoDates.toGedcomDate], which validates the value and
 * owns the rules for [earliest]/[latest].
 */
data class GedcomDate(
    val value: String,
    val earliest: LocalDate?,
    val latest: LocalDate?,
) {
    val isApproximate: Boolean get() = earliest != latest
}
