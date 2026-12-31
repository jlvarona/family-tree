package com.moxietech.family_tree.state

import com.moxietech.family_tree.format.DateEntry
import com.moxietech.family_tree.format.DateFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DateFieldTest {

    /** FT-158: 4 March typed month first would read as 3 April to someone who now writes the day first. */
    @Test
    fun typedTextIsShownInAnotherFormatOnlyWhileItCouldntBeRead() {
        val read = DateFieldValue("03/04/1901", iso = "1901-03-04", readIn = DateFormat.MONTH_DAY_YEAR)
        assertEquals("03/04/1901", read.textIn(DateFormat.MONTH_DAY_YEAR))
        assertNull(read.textIn(DateFormat.DAY_MONTH_YEAR))
        assertEquals(DateFieldValue.stored("1901-03-04"), read.tidied())

        val unread = DateFieldValue("23/04/1901", problem = DateEntry.Problem.IMPOSSIBLE, readIn = DateFormat.MONTH_DAY_YEAR)
        assertEquals("23/04/1901", unread.textIn(DateFormat.DAY_MONTH_YEAR))
    }
}
