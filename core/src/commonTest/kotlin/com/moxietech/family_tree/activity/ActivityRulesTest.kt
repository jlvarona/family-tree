package com.moxietech.family_tree.activity

import com.moxietech.family_tree.domain.AuditAction
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ActivityRulesTest {

    @Test
    fun graphRecordsAreRevertibleAndEverythingElseIsNot() {
        for (type in listOf("Person", "Union", "UnionChild", "Event", "Place", "Source")) {
            for (action in AuditAction.entries) assertTrue(ActivityRules.isRevertibleKind(type, action), "$type $action")
        }
        assertTrue(ActivityRules.isRevertibleKind("Citation", AuditAction.CREATE))
        assertFalse(ActivityRules.isRevertibleKind("Citation", AuditAction.UPDATE))
        assertTrue(ActivityRules.isRevertibleKind("Citation", AuditAction.DELETE))
        for (type in listOf("Grant", "Invitation", "Membership", "Media", "Tree", "ChangeProposal", "PersonMerge")) {
            for (action in AuditAction.entries) assertFalse(ActivityRules.isRevertibleKind(type, action), "$type $action")
        }
    }

    @Test
    fun statusPutsUnsupportedBeforeSupersededAndOtherwiseAvailable() {
        assertEquals(RevertStatus.AVAILABLE, ActivityRules.status("Person", AuditAction.UPDATE, isLatest = true))
        assertEquals(RevertStatus.SUPERSEDED, ActivityRules.status("Person", AuditAction.UPDATE, isLatest = false))
        assertEquals(RevertStatus.UNSUPPORTED, ActivityRules.status("Grant", AuditAction.CREATE, isLatest = true))
        assertEquals(RevertStatus.UNSUPPORTED, ActivityRules.status("Grant", AuditAction.CREATE, isLatest = false))
        assertEquals(RevertStatus.UNSUPPORTED, ActivityRules.status("Person", AuditAction.UPDATE, isLatest = true, photoChanged = true))
        assertEquals(RevertStatus.UNSUPPORTED, ActivityRules.status("Person", AuditAction.DELETE, isLatest = true, mergedAway = true))
    }

    @Test
    fun changedFieldsSkipBookkeepingAndListDifferencesInOrder() {
        val before = obj("id" to "p", "version" to 1, "fullName" to "Ana", "givenNames" to "Ana", "bio" to null, "sex" to "FEMALE")
        val after = obj("id" to "p", "version" to 2, "fullName" to "Ana María", "givenNames" to "Ana María", "bio" to "Hi", "sex" to "FEMALE")
        assertEquals(listOf("givenNames", "bio"), ActivityRules.changedFields(before, after))
        assertEquals(emptyList(), ActivityRules.changedFields(null, after))
        assertEquals(emptyList(), ActivityRules.changedFields(before, null))
    }

    @Test
    fun photoChangedComparesOnlyTheProfilePhoto() {
        assertTrue(ActivityRules.photoChanged(obj("profileMediaId" to null), obj("profileMediaId" to "m")))
        assertFalse(ActivityRules.photoChanged(obj("profileMediaId" to "m", "bio" to "a"), obj("profileMediaId" to "m", "bio" to "b")))
        assertFalse(ActivityRules.photoChanged(null, obj("profileMediaId" to "m")))
    }

    private fun obj(vararg pairs: Pair<String, Any?>) = JsonObject(
        pairs.associate { (k, v) ->
            k to when (v) {
                null -> JsonNull
                is Number -> JsonPrimitive(v)
                else -> JsonPrimitive(v.toString())
            }
        },
    )
}
