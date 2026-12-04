package com.moxietech.family_tree.server.identity

import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.domain.Account
import com.moxietech.family_tree.server.config.OIDC_AUTH_NAME
import io.ktor.server.application.call
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.put
import io.ktor.server.request.receive
import com.moxietech.family_tree.api.UpdateDateFormatRequest
import com.moxietech.family_tree.format.DateFormats
import com.moxietech.family_tree.server.errors.ValidationException
import kotlinx.coroutines.withContext
import com.moxietech.family_tree.server.config.DatabaseDispatcher

fun Route.accountRoutes() {
    authenticate(OIDC_AUTH_NAME) {
        get("/api/v1/me") {
            call.respond(call.currentAccount().toDto())
        }
        // FT-141: the caller's own date format; there is no account ID to name, so no one else's.
        put("/api/v1/me/date-format") {
            val account = call.currentAccount()
            val request = call.receive<UpdateDateFormatRequest>()
            val format = DateFormats.of(request.dateFormat)
                ?: throw ValidationException(listOf("Unknown date format '${request.dateFormat}'"))
            val updated = withContext(DatabaseDispatcher) { AccountRepository.updateDateFormat(account.id, format) }
            call.respond(updated.toDto())
        }
    }
}

fun Account.toDto() = AccountDto(
    id = id.value,
    email = email,
    displayName = displayName,
    locale = locale.name.lowercase(),
    dateFormat = dateFormat.name,
)
