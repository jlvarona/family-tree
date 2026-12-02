package com.moxietech.family_tree.cache

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.moxietech.family_tree.FakeBridge
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.auth.AuthSession
import com.moxietech.family_tree.auth.AuthState
import com.moxietech.family_tree.cache.db.OfflineDatabase
import com.moxietech.family_tree.client.ApiException
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.client.FamilyTreeApi
import com.moxietech.family_tree.state.FamilyTreeController
import com.moxietech.family_tree.state.Loadable
import com.moxietech.family_tree.state.valueOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** FT-022: the controller with the offline cache: the banner's state, "Try again" and sign-out. */
class OfflineControllerTest {
    private class Session : AuthSession {
        override val state = MutableStateFlow<AuthState>(AuthState.Starting)

        override suspend fun start() {
            state.value = AuthState.SignedIn("user-1")
        }

        override suspend fun signIn(returnRoute: String) = Unit

        override fun signOut() {
            state.value = AuthState.SignedOut()
        }
    }

    private val unusedApi = Proxy.newProxyInstance(FamilyTreeApi::class.java.classLoader, arrayOf(FamilyTreeApi::class.java)) { _, method, _ ->
        error("unexpected call: ${method.name}")
    } as FamilyTreeApi

    @Test
    fun savedDataIsShownOfflineWithItsDateAndForgottenOnSignOut() = runTest {
        var reachable = true
        val server = object : FamilyTreeApi by unusedApi {
            override suspend fun me() = if (reachable) AccountDto("a1", "dev@example.com", "Dev", "en") else throw ApiException(ApiFailure.UNAVAILABLE)

            override suspend fun trees() = if (reachable) listOf(TreeDto("t1", "Ours", "a1", 1)) else throw ApiException(ApiFailure.UNAVAILABLE)
        }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OfflineDatabase.Schema.create(driver)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val scope = CoroutineScope(dispatcher)
        val cache = OfflineCache(driver, io = dispatcher, scope = scope, now = { 42_000L })
        val session = Session()
        val controller = FamilyTreeController(session, CachingFamilyTreeApi(server, cache), FakeBridge(), scope, offline = cache)

        controller.start()
        assertEquals(listOf("t1"), controller.state.value.trees.valueOrNull?.map { it.id })
        assertNull(controller.state.value.offlineSince)

        // Offline: the same screen from the saved copy, saying when it was saved.
        reachable = false
        controller.refresh()
        assertEquals(listOf("t1"), controller.state.value.trees.valueOrNull?.map { it.id })
        assertEquals(42_000L, controller.state.value.offlineSince)

        // Back online: "Try again" reads everything from the server and the banner goes.
        reachable = true
        controller.refresh()
        assertNull(controller.state.value.offlineSince)

        // Signed out and back in while offline: nothing was kept.
        controller.signOut()
        reachable = false
        session.state.value = AuthState.SignedIn("user-1")
        assertIs<Loadable.Failed>(controller.state.value.trees)
        assertNull(controller.state.value.offlineSince)
    }
}
