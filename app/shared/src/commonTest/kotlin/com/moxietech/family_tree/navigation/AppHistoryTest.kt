package com.moxietech.family_tree.navigation

import com.moxietech.family_tree.auth.SessionManager
import com.moxietech.family_tree.auth.UrlParts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AppHistoryTest {
    private val base = "com.moxietech.familytree:/oauth/callback"

    @Test
    fun startsAtTheTreeListWithTheRedirectUriAsBase() {
        val history = AppHistory(base)
        assertEquals("$base#/", history.currentUrl())
        // The sign-in sends the URL before '#' as its redirect_uri.
        assertEquals(base, UrlParts(history.currentUrl()).base)
    }

    @Test
    fun pushReplaceAndBackWalkTheRoutesLikeABrowser() {
        val history = AppHistory(base)
        history.push("/trees/t1")
        history.push("/trees/t1/people/p1")
        assertEquals("$base#/trees/t1/people/p1", history.currentUrl())

        history.replace("$base#/trees/t1/people/p2")
        assertEquals(listOf("/", "/trees/t1", "/trees/t1/people/p2"), history.routes)

        assertTrue(history.back())
        assertEquals("$base#/trees/t1", history.currentUrl())
        assertTrue(history.back())
        // Nothing before the first route: Back leaves the app.
        assertFalse(history.back())
        assertEquals("$base#/", history.currentUrl())
    }

    @Test
    fun aRedirectIsTheCurrentUrlUntilTheSignInReplacesItAndNeverEntersTheHistory() {
        val history = AppHistory(base)
        history.push("/trees/t1")
        history.deliverRedirect("$base#state=s&code=c")

        val callback = assertNotNull(SessionManager.callbackOf(UrlParts(history.currentUrl())))
        assertEquals("c", callback.parameters["code"])
        // The sign-in replaces the URL with the route to return to: the code is gone.
        history.replace("$base#/trees/t1")
        assertEquals("$base#/trees/t1", history.currentUrl())
        assertEquals(listOf("/", "/trees/t1"), history.routes)
        assertFalse(history.routes.any { "code" in it })
    }
}
