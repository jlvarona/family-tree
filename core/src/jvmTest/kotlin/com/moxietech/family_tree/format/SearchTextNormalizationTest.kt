package com.moxietech.family_tree.format

import java.text.Normalizer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PR #102 review: a letter and the same letter written with separate marks are always the same name. */
class SearchTextNormalizationTest {
    @Test
    fun everyAccentedLetterMatchesItsDecomposedSpelling() {
        val accented = ('\u00C0'..'\u1FFF').filter { c ->
            val parts = Normalizer.normalize(c.toString(), Normalizer.Form.NFD)
            parts.length > 1 && parts[0].isLetter() && parts.drop(1).all { it in '\u0300'..'\u036F' }
        }
        assertTrue(accented.size > 700, "the Latin, Greek and Cyrillic ones: ${accented.size}")
        val differ = accented.filter { SearchText.fold(it.toString()) != SearchText.fold(Normalizer.normalize(it.toString(), Normalizer.Form.NFD)) }
        assertEquals(emptyList(), differ)
    }

    /** PR #102 review: whatever its case, a letter is the same one, also where one case has two forms (σ, ς). */
    @Test
    fun everyLetterMatchesItsCapital() {
        // Without the typographic symbols (ϐ, ϑ; early Cyrillic forms), which names don't use.
        val letters = ('\u00C0'..'\u03CE') + ('\u0400'..'\u052F') + ('\u1E00'..'\u1FFF')
        val cased = letters.filter { it.isLetter() && it.isLowerCase() && it.uppercase().length == 1 && it.uppercase() != it.toString() }
        assertTrue(cased.size > 500, "with a capital: ${cased.size}")
        assertEquals(emptyList(), cased.filter { SearchText.fold(it.toString()) != SearchText.fold(it.uppercase()) })
    }
}
