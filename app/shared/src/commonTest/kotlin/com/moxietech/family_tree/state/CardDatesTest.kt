package com.moxietech.family_tree.state

import com.moxietech.family_tree.TREE_ID
import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.GedcomDateDto
import com.moxietech.family_tree.api.LifeEventDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.person
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FT-133: tree cards' dates come from the bundle with the person page's rules. */
class CardDatesTest {

    private val viewer = Viewer(TreeDto(TREE_ID, "Romero", "owner", 0), AccountDto("member", "m@example.com", "Member", "en"))

    private fun life(id: String, person: String, type: String, date: String?) =
        LifeEventDto(id, person, type, date?.let { GedcomDateDto(it, null, null) })

    private fun graph(vararg events: LifeEventDto) = TreeGraphDto(
        TREE_ID,
        listOf(person("ana"), person("luis"), person("hidden", living = true).copy(redacted = true), person("eva")),
        emptyList(),
        events.toList(),
    )

    @Test
    fun recordedDatesAreShownAndNothingIsInvented() {
        val dates = CardDates.of(graph(life("1", "ana", "BIRTH", "1901-03-12"), life("2", "ana", "DEATH", "1980"), life("3", "luis", "DEATH", "1970~")), viewer)
        assertEquals(LifeFacts("1901-03-12", "1980", null), dates["ana"])
        assertEquals(LifeFacts(null, "1970~", null), dates["luis"])
        // Nothing recorded, or only an event without a date: no entry at all.
        assertNull(CardDates.of(graph(life("4", "eva", "BIRTH", null)), viewer)["eva"])
        assertFalse("eva" in dates)
    }

    @Test
    fun conflictingRecordsAreNeverResolvedSilently() {
        val dates = CardDates.of(graph(life("1", "ana", "BIRTH", "1901"), life("2", "ana", "BIRTH", "1902"), life("3", "ana", "DEATH", "1980")), viewer)
        val ana = dates.getValue("ana")
        assertNull(ana.born)
        assertTrue(ana.birthsDiffer)
        assertEquals("1980", ana.died)
        // The same date recorded twice is not a conflict.
        assertEquals("1901", CardDates.of(graph(life("1", "ana", "BIRTH", "1901"), life("2", "ana", "BIRTH", "1901")), viewer)["ana"]?.born)
    }

    @Test
    fun aHiddenPersonGetsNoDatesWhateverWasReceived() {
        val dates = CardDates.of(graph(life("1", "hidden", "BIRTH", "1990"), life("2", "ana", "BIRTH", "1901")), viewer)
        assertFalse("hidden" in dates)
        assertEquals(setOf("ana"), dates.keys)
    }
}
