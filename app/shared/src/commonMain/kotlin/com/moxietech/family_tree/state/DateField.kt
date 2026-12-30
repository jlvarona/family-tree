package com.moxietech.family_tree.state

import com.moxietech.family_tree.format.DateEntry
import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.format.DateText

/**
 * FT-131: a date field's state, as the date input reports it: what was typed ([text], null
 * when untouched or tidied, so the field shows [iso] in the person's format), the stored ISO /
 * EDTF value it reads as ([iso]), and why it can't be read ([problem]). The state code keeps
 * only this; reading typed text needs the person's format and words, which the UI has.
 *
 * FT-158: [readIn] is the format [text] was read in. It is kept here, not in the drawn field, as a
 * field can be off the screen while the person chooses another format.
 */
data class DateFieldValue(
    val text: String? = null,
    val iso: String? = null,
    val problem: DateEntry.Problem? = null,
    val readIn: DateFormat? = null,
) {
    val invalid: Boolean get() = problem != null

    /** The typed text as it can still be shown in [format]; null for a date typed in another one, which is written the new way so it never looks like another day. */
    fun textIn(format: DateFormat): String? = text.takeIf { iso == null || readIn == null || readIn == format }

    /** The date without its typed text, so the field writes it in the person's format. */
    fun tidied(): DateFieldValue = copy(text = null, readIn = null)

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
