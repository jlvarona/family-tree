package com.moxietech.family_tree.server.graph

import com.moxietech.family_tree.api.ApiErrorCodes
import com.moxietech.family_tree.domain.GedcomDate
import com.moxietech.family_tree.format.IsoDates
import com.moxietech.family_tree.server.errors.ValidationException

/**
 * FT-140: every date a request carries (union start and end, event date, source date) is an
 * ISO 8601 / EDTF date ([IsoDates]); anything else is a `400` with
 * [ApiErrorCodes.INVALID_DATE] naming the field, before anything is written. Null or blank
 * is no date, as before.
 */
internal object DateFields {
    fun parse(field: String, raw: String?): GedcomDate? {
        val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return IsoDates.toGedcomDate(text)
            ?: throw ValidationException(listOf("$field must be an ISO 8601 date, for example 1901-03-12, 1890~ or [1880..1885]"), ApiErrorCodes.INVALID_DATE)
    }
}
