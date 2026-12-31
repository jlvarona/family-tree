package com.moxietech.family_tree.ui

import com.moxietech.family_tree.FakeBridge
import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.CreatePersonRequest
import com.moxietech.family_tree.api.CreatePersonResponse
import com.moxietech.family_tree.api.TreeCapabilitiesDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.auth.AuthSession
import com.moxietech.family_tree.auth.AuthState
import com.moxietech.family_tree.auth.AccountAction
import com.moxietech.family_tree.auth.AccountActionOutcome
import com.moxietech.family_tree.auth.AccountActionResult
import com.moxietech.family_tree.cache.CacheOrigin
import com.moxietech.family_tree.client.ApiException
import com.moxietech.family_tree.client.ApiFailure
import com.moxietech.family_tree.client.FamilyTreeApi
import com.moxietech.family_tree.person as testPerson
import com.moxietech.family_tree.state.FamilyTreeController
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

/**
 * FT-117: the real controller for rendered app tests, signed in as the tree's owner on the
 * tree route. The API answers only the reads a tree screen makes (a reflection proxy: a suspend
 * call that returns a value at once is a completed call); anything else is "unavailable". The
 * controller runs on an unconfined scope, so each action has finished when it returns.
 */
/** FT-132: [extra] answers more reads by method name (a person page's `person` and `events`). */
internal class AppHarness(graph: TreeGraphDto, extra: Map<String, Any> = emptyMap(), prepare: AppHarness.() -> Unit = {}) {
    /** FT-158: the account the server holds, and what makes reading it or saving its date format fail or wait. */
    var account = AccountDto("owner", "owner@example.com", "Owner", "en", matchesSignIn = true)
    var accountFailure: ApiFailure? = null
    var accountGate: CompletableDeferred<Unit>? = null

    /** FT-158: the account is answered from the offline copy saved then. */
    var accountSavedAt: Long? = null
    var graphGate: CompletableDeferred<Unit>? = null
    var dateFormatFailure: ApiFailure? = null
    var dateFormatGate: CompletableDeferred<Unit>? = null
    /** FT-158: the people asked to be created, as sent. */
    val peopleCreated = mutableListOf<CreatePersonRequest>()
    private val tree = TreeDto(TREE_ID, "Romero", "owner", 0)
    private val answers: Map<String, Any> = mapOf(
        "trees" to listOf(tree),
        "tree" to tree,
        "graph" to graph,
        "capabilities" to TreeCapabilitiesDto(TREE_ID, isOwner = true, canEdit = true, canWriteTreeWide = true, canReview = true, proposals = false),
    ) + extra

    /** FT-160: whether Keycloak's password change can open, how often it did, and how it ended. */
    var passwordStarts = true
    var passwordChanges = 0
    val accountAction = MutableStateFlow<AccountActionResult?>(null)

    /** FT-161: the account actions opened, and whether a new access token can be had. */
    val actionsOpened = mutableListOf<AccountAction>()
    var renews = true

    fun ended(action: AccountAction, outcome: AccountActionOutcome) {
        accountAction.value = AccountActionResult(action, outcome)
    }

    /** FT-160: signed in, or straight on to another account's session. */
    fun signIn(subject: String) {
        session.state.value = AuthState.SignedIn(subject)
    }

    private val session = object : AuthSession {
        override val accountAction get() = this@AppHarness.accountAction
        override suspend fun renew() = renews
        override fun accountActionShown() {
            accountAction.value = null
        }
        override suspend fun openAccountAction(action: AccountAction, returnRoute: String, wanted: () -> Boolean): Boolean {
            if (passwordStarts) passwordChanges++
            if (passwordStarts) actionsOpened += action
            return passwordStarts
        }
        override val state = MutableStateFlow<AuthState>(AuthState.Starting)
        override suspend fun start() = Unit
        override suspend fun signIn(returnRoute: String) = Unit
        override fun signOut() {
            state.value = AuthState.SignedOut()
        }
    }

    private val answering = Proxy.newProxyInstance(FamilyTreeApi::class.java.classLoader, arrayOf(FamilyTreeApi::class.java), InvocationHandler { proxy, method, args ->
        when (method.name) {
            "toString" -> "AppHarness.api"
            "hashCode" -> System.identityHashCode(proxy)
            "equals" -> proxy === args?.firstOrNull()
            // FT-141: the account as the server stores it after the change.
            "updateDateFormat" -> account.copy(dateFormat = args!![0] as String).also { account = it }
            else -> answers[method.name] ?: throw ApiException(ApiFailure.UNAVAILABLE)
        }
    }) as FamilyTreeApi

    /** FT-149: an [ApiFailure] as the answer refuses the read. Thrown here, as the proxy wraps what it throws. */
    private val api = object : FamilyTreeApi by answering {
        private fun refused(read: String) {
            (answers[read] as? ApiFailure)?.let { throw ApiException(it) }
        }

        override suspend fun me(): AccountDto {
            accountGate?.await()
            accountFailure?.let { throw ApiException(it) }
            accountSavedAt?.let { currentCoroutineContext()[CacheOrigin]?.servedFrom(it) }
            return answers["me"] as? AccountDto ?: account
        }

        override suspend fun updateDateFormat(dateFormat: String): AccountDto {
            dateFormatGate?.await()
            dateFormatFailure?.let { throw ApiException(it) }
            return answering.updateDateFormat(dateFormat)
        }

        override suspend fun createPerson(treeId: String, request: CreatePersonRequest): CreatePersonResponse {
            peopleCreated += request
            return CreatePersonResponse(testPerson("new${peopleCreated.size}", request.givenNames))
        }

        override suspend fun tree(treeId: String): TreeDto {
            refused("tree")
            return answering.tree(treeId)
        }

        override suspend fun graph(treeId: String): TreeGraphDto {
            graphGate?.await()
            refused("graph")
            return answering.graph(treeId)
        }
    }

    val bridge = FakeBridge("http://localhost:3000/#/trees/$TREE_ID")

    val controller = FamilyTreeController(session, api, bridge, CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)).also {
        prepare()
        it.start()
        signIn("owner")
    }
}
