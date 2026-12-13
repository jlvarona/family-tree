package com.moxietech.family_tree.activity

import com.moxietech.family_tree.domain.AuditAction
import kotlinx.serialization.json.JsonArray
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

    @Test
    fun childLinkEntriesWithoutPerParentRelationshipsAreLegacy() {
        fun union(vararg children: JsonObject) = JsonObject(mapOf("children" to JsonArray(children.toList())))
        fun link(child: String, perParent: Boolean) = JsonObject(
            mapOf("childId" to JsonPrimitive(child)) +
                if (perParent) mapOf("parents" to JsonArray(emptyList())) else mapOf("relation" to JsonPrimitive("BIRTH")),
        )
        val current = union(link("c", perParent = true), link("other", perParent = false))
        val legacy = union(link("C", perParent = false))
        assertFalse(ActivityRules.legacyChildLink("UnionChild", "u:c", current, current), "only this child's link counts")
        assertTrue(ActivityRules.legacyChildLink("UnionChild", "u:c", null, legacy), "IDs compare ignoring case")
        assertTrue(ActivityRules.legacyChildLink("UnionChild", "u:c", legacy, current))
        assertFalse(ActivityRules.legacyChildLink("Union", "u", legacy, legacy), "only child-link entries")
        assertFalse(ActivityRules.legacyChildLink("UnionChild", "u:c", union(), null), "a snapshot without the link")
        assertTrue(ActivityRules.status("UnionChild", AuditAction.UPDATE, isLatest = true, legacyChildLink = true) == RevertStatus.UNSUPPORTED)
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
