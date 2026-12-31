package com.moxietech.family_tree.server.identity

import com.moxietech.family_tree.domain.Account
import com.moxietech.family_tree.domain.Locale
import com.moxietech.family_tree.server.config.DatabaseDispatcher
import kotlinx.coroutines.withContext
import java.time.Instant

object AccountService {

    /**
     * Resolves the account bound to the verified [identity], provisioning it on
     * first login (FT-003). [email] and [name] are the token's current details, stored as
     * profile data unless a token [issuedAt] later was already seen (FT-161); they never
     * select, link or transfer an account.
     */
    suspend fun getOrCreateForLogin(identity: OidcIdentity, email: String, displayName: String, name: String?, issuedAt: Instant?): Account =
        withContext(DatabaseDispatcher) {
            AccountRepository.getOrCreateByIdentity(identity, email, displayName, Locale.EN, name, issuedAt)
        }
}
