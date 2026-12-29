package com.moxietech.family_tree.format

import kotlin.test.Test
import kotlin.test.assertEquals

class SearchTextTest {
    @Test
    fun accentsAndCaseDoNotCountHoweverTheyAreWritten() {
        assertEquals("munoz", SearchText.fold("MUÑOZ"))
        // The same name with the accents as separate marks, as macOS writes it.
        assertEquals("jose munoz", SearchText.fold("Jose\u0301 Mun\u0303oz"))
        assertEquals("lukasz strauss", SearchText.fold("Łukasz Strauß"))
        // Both ways a keyboard writes the same Vietnamese surname (PR #102 review).
        assertEquals("nguyen", SearchText.fold("Nguyễn"))
        assertEquals("nguyen", SearchText.fold("Nguye\u0302\u0303n"))
        // Σ at the end of a word becomes ς, which is σ once more is typed (PR #102 review).
        assertEquals("κωστασ", SearchText.fold("Κώστας"))
        assertEquals(SearchText.fold("Κώστας"), SearchText.fold("ΚΏΣΤΑΣ"))
        assertEquals("κωσ", SearchText.fold("ΚΩΣ"))
        assertEquals("ibrahim", SearchText.fold("İbrahim"))
        assertEquals("o'brien", SearchText.fold("O’Brien"))
    }
}
