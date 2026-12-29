package com.moxietech.family_tree.state

import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.format.SearchText

/**
 * Finding people of a loaded tree by name (*Find person*, FT-153, and the relationship editor's
 * choosers): every word typed must be part of the full name, whatever its accents, case and
 * order. People hidden from the viewer are never among the results, whatever is typed. It asks
 * the server for nothing.
 */
class PersonSearch(people: List<PersonDto>) {

    private val names: List<Pair<PersonDto, String>> = people.filter { !it.redacted }.map { it to SearchText.fold(Viewer.fullName(it)) }

    /** The matches, in the order given (the bundle's is by name); everyone for an empty [query]. */
    fun find(query: String): List<PersonDto> {
        val words = SearchText.fold(query).split(WHITESPACE).filter { it.isNotEmpty() }
        return names.filter { (_, name) -> words.all { it in name } }.map { it.first }
    }

    private companion object {
        val WHITESPACE = Regex("\\s+")
    }
}
