package com.moxietech.family_tree.web

import kotlinx.browser.document
import org.w3c.dom.HTMLElement
import org.w3c.dom.OPEN
import org.w3c.dom.ShadowRootInit
import org.w3c.dom.ShadowRootMode
import org.w3c.dom.events.KeyboardEvent
import org.w3c.dom.events.KeyboardEventInit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** FT-153: keys go on working once the text field that had the browser's focus is gone. */
class KeysToCanvasWebTest {

    private fun key(name: String) = KeyboardEvent("keydown", KeyboardEventInit(key = name, code = name, bubbles = true, cancelable = true, composed = true))

    @Test
    fun aKeyOnTheBarePageReachesTheCanvasOnceAndOneInAFieldIsLeftAlone() {
        val body = document.body!!
        val host = document.createElement("div")
        body.appendChild(host)
        val shadow = host.attachShadow(ShadowRootInit(ShadowRootMode.OPEN))
        val canvas = document.createElement("canvas") as HTMLElement
        canvas.tabIndex = 0
        shadow.appendChild(canvas)
        val field = document.createElement("input")
        body.appendChild(field)
        val heard = mutableListOf<String>()
        canvas.addEventListener("keydown", { event ->
            heard += (event as KeyboardEvent).key
            if (event.key == "ArrowDown") event.preventDefault()
        })
        windowSendKeysToCanvas()
        windowSendKeysToCanvas()

        assertFalse(body.dispatchEvent(key("ArrowDown")), "handled, so the page doesn't scroll")
        assertTrue(body.dispatchEvent(key("F5")), "the browser's own keys keep working")
        field.dispatchEvent(key("a"))
        canvas.dispatchEvent(key("Enter"))
        assertEquals(listOf("ArrowDown", "F5", "Enter"), heard)
        assertEquals(host, document.activeElement, "the canvas has the browser's focus")

        body.removeChild(host)
        body.removeChild(field)
    }
}
