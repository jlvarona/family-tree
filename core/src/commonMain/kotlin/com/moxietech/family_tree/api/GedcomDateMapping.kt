package com.moxietech.family_tree.api

import com.moxietech.family_tree.domain.GedcomDate

fun GedcomDate.toDto(): GedcomDateDto = GedcomDateDto(
    value = value,
    earliestIso = earliest?.toString(),
    latestIso = latest?.toString(),
)

/** The stored value, or null when empty (a value written before FT-140 may be). */
fun GedcomDateDto.valueOrNull(): String? = value.ifEmpty { null }
