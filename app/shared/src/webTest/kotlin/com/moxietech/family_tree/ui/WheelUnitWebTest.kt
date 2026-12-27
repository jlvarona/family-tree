package com.moxietech.family_tree.ui

import org.w3c.dom.events.WheelEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** FT-150: a notch zooms about as much whether the browser counts pixels, lines or pages. */
class WheelUnitWebTest {

    @Test
    fun aNotchInLinesIsAboutANotchInPixels() {
        assertEquals(1f, wheelUnit(WheelEvent.DOM_DELTA_PIXEL))
        assertTrue(3 * wheelUnit(WheelEvent.DOM_DELTA_LINE) in 90f..120f)
        assertTrue(wheelUnit(WheelEvent.DOM_DELTA_PAGE) > wheelUnit(WheelEvent.DOM_DELTA_LINE))
    }
}
