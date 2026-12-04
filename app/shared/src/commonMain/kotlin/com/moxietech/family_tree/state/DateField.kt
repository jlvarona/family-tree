package com.moxietech.family_tree.state

import com.moxietech.family_tree.format.DateEntry
import com.moxietech.family_tree.format.DateText

/**
 * FT-131: a date field's state, as the date input reports it: what was typed ([text], null
 * when untouched or tidied, so the field shows [iso] in the person's format), the stored ISO /
 * EDTF value it reads as ([iso]), and why it can't be read ([problem]). The state code keeps
 * only this; reading typed text needs the person's format and words, which the UI has.
 */
data class DateFieldValue(
    val text: String? = null,
    val iso: String? = null,
    val problem: DateEntry.Problem? = null,
) {
    val invalid: Boolean get() = problem != null

    companion object {
        /** A stored value, shown in the person's format. */
        fun stored(iso: String?): DateFieldValue = DateFieldValue(iso = iso?.takeIf { it.isNotBlank() })

        /** Text written the FT-140 way ("abt 1890", "12 Mar 1998"), for callers without the person's format (tests, imports). */
        fun written(text: String): DateFieldValue {
            if (text.isBlank()) return DateFieldValue(text = text)
            val iso = DateText.toIso(text)
            return DateFieldValue(text = text, iso = iso, problem = if (iso == null) DateEntry.Problem.UNREADABLE else null)
        }
    }
}
