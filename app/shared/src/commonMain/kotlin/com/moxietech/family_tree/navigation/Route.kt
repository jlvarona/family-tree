package com.moxietech.family_tree.navigation

import io.ktor.http.Parameters
import io.ktor.http.decodeURLPart
import io.ktor.http.encodeURLParameter
import io.ktor.http.formUrlEncode
import io.ktor.http.parseQueryString
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Which part of a tree the canvas shows. [SIDE] (FT-015) is the side anchored at the
 * root person: their ancestors, all of those ancestors' descendants and direct
 * partners. The root is always the person the user chose; the client never picks a
 * parent for them. [BLOODLINE] (FT-157) is the root's blood relatives.
 */
enum class TreeViewKind(val token: String) {
    FULL("full"),
    ANCESTORS("ancestors"),
    DESCENDANTS("descendants"),
    SIDE("side"),
    BLOODLINE("bloodline"),
    ;

    companion object {
        fun fromToken(token: String?): TreeViewKind = entries.firstOrNull { it.token == token } ?: FULL
    }
}

/**
 * The page the user is on, kept in the URL fragment so a reload, a bookmark or
 * the back button lands on the same tree, view, root person or person page:
 *
 * - `#/` — the tree list
 * - `#/trees/{treeId}?view=ancestors&root={personId}` — a tree view (`view` is
 *   `ancestors`, `descendants`, `side` or `bloodline`; absent or unknown is the whole tree).
 *   With `calendar=1` (FT-162) the family calendar shows over that view, which it returns to
 * - `#/trees/{treeId}/people/{personId}` — a person's page (FT-006)
 * - `#/trees/{treeId}/join` — accepting an invitation to the tree (FT-011). The link
 *   the invitee opens also carries `?token=…`; [InvitationLink] takes the token out
 *   of the address bar before anything else runs, so the route itself never holds it.
 *
 * IDs are opaque here; the API validates them and answers `404` for anything
 * that isn't a person or tree the caller can read.
 */
sealed interface Route {
    data object Trees : Route

    data class Tree(
        val treeId: String,
        val view: TreeViewKind = TreeViewKind.FULL,
        val rootPersonId: String? = null,
        /** FT-162: the family calendar is shown in the canvas's place; [view] and [rootPersonId] wait under it. */
        val calendar: Boolean = false,
    ) : Route

    data class Person(val treeId: String, val personId: String) : Route

    /** FT-011: the join page for an invitation to [treeId]; the token is never part of the route. */
    data class JoinTree(val treeId: String) : Route

    /** The fragment, without `#`. */
    fun toFragment(): String = when (this) {
        Trees -> "/"
        is Tree -> buildString {
            append("/trees/").append(treeId.encodeURLParameter())
            val params = Parameters.build {
                if (view != TreeViewKind.FULL) append("view", view.token)
                if (rootPersonId != null) append("root", rootPersonId)
                if (calendar) append("calendar", "1")
            }
            if (!params.isEmpty()) append('?').append(params.formUrlEncode())
        }
        is Person -> "/trees/${treeId.encodeURLParameter()}/people/${personId.encodeURLParameter()}"
        is JoinTree -> "/trees/${treeId.encodeURLParameter()}/$JOIN_SEGMENT"
    }

    companion object {
        /** Anything unrecognised (including a sign-in response) opens the tree list. */
        fun parse(fragment: String): Route {
            val text = fragment.removePrefix("#")
            if (!text.startsWith('/')) return Trees
            val path = text.substringBefore('?')
            // A malformed escape (a hand-edited URL) is just an unknown route.
            val (segments, query) = try {
                path.split('/').filter { it.isNotEmpty() }.map { it.decodeURLPart() } to
                    if ('?' in text) parseQueryString(text.substringAfter('?')) else Parameters.Empty
            } catch (e: Exception) {
                return Trees
            }
            return when {
                segments.size == 2 && segments[0] == "trees" && segments[1].isNotBlank() -> Tree(
                    treeId = canonicalId(segments[1]),
                    view = TreeViewKind.fromToken(query["view"]),
                    rootPersonId = query["root"]?.takeIf { it.isNotBlank() }?.let(::canonicalId),
                    calendar = query["calendar"] == "1",
                )
                segments.size == 4 && segments[0] == "trees" && segments[2] == "people" &&
                    segments[1].isNotBlank() && segments[3].isNotBlank() ->
                    Person(canonicalId(segments[1]), canonicalId(segments[3]))
                segments.size == 3 && segments[0] == "trees" && segments[2] == JOIN_SEGMENT && segments[1].isNotBlank() ->
                    JoinTree(canonicalId(segments[1]))
                else -> Trees
            }
        }

        internal const val JOIN_SEGMENT = "join"

        /**
         * FT-116: the marker of the browser history entry an open editor, pane or selection
         * keeps (`…?open=1`), so browser Back removes that entry and unwinds one step instead
         * of leaving the screen. [parse] ignores it: the route is the same with or without.
         */
        private const val OPEN_PARAM = "open"

        fun hasOpenMarker(fragment: String): Boolean = queryParts(fragment).any { it.isOpenParam() }

        fun withOpenMarker(fragment: String): String =
            if (hasOpenMarker(fragment)) fragment else join(fragment.substringBefore('?'), queryParts(fragment) + "$OPEN_PARAM=1")

        fun withoutOpenMarker(fragment: String): String =
            join(fragment.substringBefore('?'), queryParts(fragment).filterNot { it.isOpenParam() })

        private fun queryParts(fragment: String): List<String> =
            if ('?' in fragment) fragment.substringAfter('?').split('&').filter { it.isNotEmpty() } else emptyList()

        private fun String.isOpenParam() = this == OPEN_PARAM || startsWith("$OPEN_PARAM=")

        private fun join(path: String, query: List<String>) = if (query.isEmpty()) path else path + "?" + query.joinToString("&")

        /**
         * A valid UUID in any spelling the API accepts (dashed or hex-only, any
         * case) becomes its canonical dashed lower-case form, the one the API
         * returns; anything else stays as typed, for the API to reject.
         */
        @OptIn(ExperimentalUuidApi::class)
        fun canonicalId(raw: String): String = Uuid.parseOrNull(raw)?.toString() ?: raw

        /** Whether a returned ID is the one requested: UUID identity, else the exact text. */
        fun sameId(returned: String, requested: String): Boolean = canonicalId(returned) == canonicalId(requested)
    }
}
