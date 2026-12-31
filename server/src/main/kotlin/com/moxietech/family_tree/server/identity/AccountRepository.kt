package com.moxietech.family_tree.server.identity

import com.moxietech.family_tree.domain.Account
import com.moxietech.family_tree.domain.AccountId
import com.moxietech.family_tree.domain.Locale
import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.format.DateFormats
import com.moxietech.family_tree.server.config.AppDatabase
import java.sql.Connection
import java.sql.ResultSet
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

object AccountRepository {

    private const val INSERT_IF_ABSENT = """
        insert into account (oidc_issuer, oidc_subject, email, display_name, locale, profile_as_of)
        values (?, ?, ?, ?, ?, ?)
        on conflict (oidc_issuer, oidc_subject) do nothing
    """

    private const val SELECT_BY_IDENTITY = """
        select id, email, display_name, locale, date_format, profile_as_of from account
        where oidc_issuer = ? and oidc_subject = ?
    """

    private const val AUDIT = "insert into account_audit (account_id, field, before_value, after_value) values (?, ?, ?, ?)"

    /**
     * Returns the account bound to [identity], creating it on first login.
     *
     * One READ COMMITTED transaction. Parallel first logins race on
     * `account_oidc_identity_key`: the losing insert waits for the winner, then
     * does nothing, and the select sees the winner's row, so every caller gets
     * the same account. [displayName] and [locale] apply only to a new account.
     * Email never selects an account, and legacy accounts without an identity
     * are never matched (V3, README "Resolving legacy accounts").
     *
     * FT-161: [email] and [name] (the token's own `name`, null when it has none, which
     * changes nothing) become the account's when the token was [issuedAt] later than the
     * one they were last taken from, so a session still using an older token can't bring
     * former details back. Issue times are whole seconds: of two tokens from the same one the
     * first stays, as nothing says which is newer (`AccountDto.matchesSignIn` tells the other's
     * caller, who can renew it). What changed is audited. Ordinary requests only read: a token
     * writes once, the first time it is seen.
     */
    fun getOrCreateByIdentity(
        identity: OidcIdentity,
        email: String,
        displayName: String,
        locale: Locale,
        name: String? = null,
        issuedAt: Instant? = null,
    ): Account =
        AppDatabase.dataSource.connection.use { connection ->
            connection.transactionIsolation = Connection.TRANSACTION_READ_COMMITTED
            connection.autoCommit = false
            try {
                val stored = connection.byIdentity(identity, lock = false) ?: run {
                    connection.prepareStatement(INSERT_IF_ABSENT).use { st ->
                        st.setString(1, identity.issuer)
                        st.setString(2, identity.subject)
                        st.setString(3, email)
                        st.setString(4, displayName)
                        st.setString(5, locale.name.lowercase())
                        st.setObject(6, issuedAt?.atOffset(ZoneOffset.UTC))
                        st.executeUpdate()
                    }
                    connection.byIdentity(identity, lock = false)
                        ?: error("Account for an OIDC identity was just ensured but cannot be read back")
                }
                val account = if (issuedAt != null && stored.isOlderThan(issuedAt)) connection.takeProfile(identity, email, name, issuedAt) else stored.account
                connection.commit()
                account
            } catch (e: Throwable) {
                connection.rollback()
                throw e
            }
        }

    /** An account with when the token its details come from was issued. */
    private class Stored(val account: Account, val profileAsOf: Instant?) {
        fun isOlderThan(issuedAt: Instant) = profileAsOf == null || profileAsOf < issuedAt
    }

    private fun Connection.byIdentity(identity: OidcIdentity, lock: Boolean): Stored? =
        prepareStatement(SELECT_BY_IDENTITY + if (lock) " for no key update" else "").use { st ->
            st.setString(1, identity.issuer)
            st.setString(2, identity.subject)
            st.executeQuery().use { rs ->
                if (rs.next()) Stored(rs.toAccount(), rs.getObject("profile_as_of", OffsetDateTime::class.java)?.toInstant()) else null
            }
        }

    /** FT-161: with the row locked, as a newer token may have been taken since it was read. */
    private fun Connection.takeProfile(identity: OidcIdentity, email: String, name: String?, issuedAt: Instant): Account {
        val stored = byIdentity(identity, lock = true) ?: error("An account's OIDC identity never changes")
        val before = stored.account
        if (!stored.isOlderThan(issuedAt)) return before
        val after = before.copy(email = email, displayName = name ?: before.displayName)
        val id = java.util.UUID.fromString(before.id.value)
        prepareStatement("update account set email = ?, display_name = ?, profile_as_of = ? where id = ?").use { st ->
            st.setString(1, after.email)
            st.setString(2, after.displayName)
            st.setObject(3, issuedAt.atOffset(ZoneOffset.UTC))
            st.setObject(4, id)
            st.executeUpdate()
        }
        audit(id, "email", before.email, after.email)
        audit(id, "displayName", before.displayName, after.displayName)
        return after
    }

    private fun Connection.audit(account: java.util.UUID, field: String, before: String, after: String) {
        if (before == after) return
        prepareStatement(AUDIT).use { st ->
            st.setObject(1, account)
            st.setString(2, field)
            st.setString(3, before)
            st.setString(4, after)
            st.executeUpdate()
        }
    }

    /**
     * FT-141: sets [account]'s own date format and audits the change in `account_audit`, in one
     * transaction, the row locked so concurrent changes audit one after the other. Setting the
     * format it already has writes nothing. Returns the account as now stored.
     */
    fun updateDateFormat(account: AccountId, format: DateFormat): Account =
        AppDatabase.dataSource.connection.use { connection ->
            connection.transactionIsolation = Connection.TRANSACTION_READ_COMMITTED
            connection.autoCommit = false
            try {
                val id = java.util.UUID.fromString(account.value)
                val before = connection.prepareStatement("select id, email, display_name, locale, date_format from account where id = ? for update").use { st ->
                    st.setObject(1, id)
                    st.executeQuery().use { rs -> if (rs.next()) rs.toAccount() else null }
                } ?: error("The signed-in account ${account.value} is missing")
                if (before.dateFormat == format) {
                    connection.commit()
                    return@use before
                }
                connection.prepareStatement("update account set date_format = ? where id = ?").use { st ->
                    st.setString(1, format.name)
                    st.setObject(2, id)
                    st.executeUpdate()
                }
                connection.audit(id, "dateFormat", before.dateFormat.name, format.name)
                connection.commit()
                before.copy(dateFormat = format)
            } catch (e: Throwable) {
                connection.rollback()
                throw e
            }
        }

    private fun ResultSet.toAccount() = Account(
        id = AccountId(getObject("id").toString()),
        email = getString("email"),
        displayName = getString("display_name"),
        locale = Locale.valueOf(getString("locale").uppercase()),
        dateFormat = DateFormats.of(getString("date_format")) ?: DateFormat.AUTO,
    )
}
