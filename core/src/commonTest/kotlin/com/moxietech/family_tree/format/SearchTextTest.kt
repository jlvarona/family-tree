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
        assertEquals("ibrahim", SearchText.fold("İbrahim"))
        assertEquals("o'brien", SearchText.fold("O’Brien"))
    }
}
