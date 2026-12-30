package com.moxietech.family_tree.state

import com.moxietech.family_tree.person
import com.moxietech.family_tree.placeholder
import kotlin.test.Test
import kotlin.test.assertEquals

class PersonSearchTest {

    private val people = listOf(
        person("ana", given = "Ana María", paternal = "Muñoz").copy(surnameMaternal = "Ibáñez"),
        person("jose1", given = "José", paternal = "Gómez"),
        person("jose2", given = "Jose", paternal = "Gomez"),
        person("luis", given = "Luis", paternal = "Ibáñez"),
        placeholder("secret"),
        // Even if a server ever sent a name with the flag, it is not found by it.
        person("leak", given = "Josefa", paternal = "Muñoz").copy(redacted = true),
    )

    private fun find(query: String) = PersonSearch(people).find(query).map { it.id }

    @Test
    fun anyPartOfTheNameInAnyOrderWithoutAccentsOrCase() {
        assertEquals(listOf("ana"), find("munoz"))
        assertEquals(listOf("ana"), find("  IBANEZ   aria "), "both surnames, a part of a word, another order")
        assertEquals(listOf("ana", "luis"), find("ibáñ"), "either surname")
        assertEquals(listOf("ana"), find("mun\u0303oz"), "an accent typed as a separate mark")
        assertEquals(emptyList(), find("ana gomez"), "every word must match")
    }

    /** PR #102 review: "ΚΩΣ" found nobody while "ΚΩ" and "ΚΩΣΤ" did, as Σ ends a word as ς. */
    @Test
    fun aGreekNameIsFoundAtEveryLetterTypedInEitherCase() {
        val search = PersonSearch(listOf(person("kostas", given = "Κώστας", paternal = "Παππάς"), person("ana", given = "Ana")))
        for (name in listOf("ΚΩΣΤΑΣ", "κωστας", "Κώστας", "ΠΑΠΠΑΣ")) {
            for (end in 1..name.length) {
                val typed = name.take(end)
                assertEquals(listOf("kostas"), search.find(typed).map { it.id }, typed)
            }
        }
        assertEquals(emptyList(), search.find("ΚΩΣΑ"))
    }

    @Test
    fun namesakesAreAllFoundInTheTreesOrder() {
        assertEquals(listOf("jose1", "jose2"), find("josé gómez"))
        assertEquals(listOf("jose1", "jose2"), find("jose gomez"))
    }

    @Test
    fun hiddenPeopleAreNeverFound() {
        assertEquals(listOf("ana", "jose1", "jose2", "luis"), find(""))
        assertEquals(emptyList(), find("private"))
        assertEquals(emptyList(), find("josefa"))
    }
}
