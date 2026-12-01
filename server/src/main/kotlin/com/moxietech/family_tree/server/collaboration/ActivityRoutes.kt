package com.moxietech.family_tree.server.collaboration

import com.moxietech.family_tree.server.config.OIDC_AUTH_NAME
import com.moxietech.family_tree.server.graph.requirePathParam
import com.moxietech.family_tree.server.graph.requireTreeId
import com.moxietech.family_tree.server.identity.currentAccount
import io.ktor.server.application.call
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

/**
 * FT-016 activity routes, for the tree owner and whole-tree admins:
 * - `GET  …/activity?before={entryId}&limit=N`: one page of the tree's audit entries,
 *   newest first ([com.moxietech.family_tree.api.ActivityPageDto]).
 * - `POST …/activity/{entryId}/revert`: reverts that entry and answers the new entry that
 *   records the revert ([com.moxietech.family_tree.api.ActivityEntryDto]).
 * Not behind the sharing gate: the owner reads and reverts their own tree's history alone.
 */
fun Route.activityRoutes() {
    authenticate(OIDC_AUTH_NAME) {
        route("/api/v1/trees/{treeId}/activity") {
            get {
                val account = call.currentAccount()
                val query = call.request.queryParameters
                call.respond(ActivityService.page(call.requireTreeId(), account.id, query.getAll("before"), query.getAll("limit")))
            }
            post("/{entryId}/revert") {
                val account = call.currentAccount()
                call.respond(ActivityService.revert(call.requireTreeId(), call.requirePathParam("entryId"), account.id))
            }
        }
    }
}
