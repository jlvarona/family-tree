package com.moxietech.family_tree.navigation

/**
 * FT-020: the URL and history of an app (Android), which has no address bar. It presents
 * the same `{base}#{route}` URLs the browser does, so the controller and the sign-in code
 * stay unchanged; [base] is the app's OAuth redirect URI, which the sign-in sends as
 * `redirect_uri` (it takes the URL before `#`).
 *
 * - [push] adds an entry (a `location.hash` change); [replace] rewrites the current one
 *   (`history.replaceState`); [back] removes the current one (the system Back button) and
 *   says whether there was one to go back to.
 * - [deliverRedirect] presents an OAuth redirect (`{base}#state=…&code=…`) as the current
 *   URL until the sign-in replaces it, which removes the code and state at once; it never
 *   enters the history.
 */
class AppHistory(private val base: String) {
    private val entries = ArrayDeque(listOf("/"))
    private var redirect: String? = null

    fun currentUrl(): String = redirect ?: "$base#${entries.last()}"

    fun push(fragment: String) {
        redirect = null
        entries.addLast(fragment)
    }

    fun replace(url: String) {
        redirect = null
        entries[entries.lastIndex] = url.substringAfter('#', "/")
    }

    fun back(): Boolean {
        redirect = null
        if (entries.size <= 1) return false
        entries.removeLast()
        return true
    }

    fun deliverRedirect(url: String) {
        redirect = url
    }

    /** The routes in order, oldest first. */
    val routes: List<String> get() = entries.toList()
}
