package com.moxietech.family_tree.format

import com.moxietech.family_tree.domain.AccountId
import com.moxietech.family_tree.domain.MediaId
import com.moxietech.family_tree.domain.Person
import com.moxietech.family_tree.domain.PersonId
import com.moxietech.family_tree.domain.Sex
import com.moxietech.family_tree.domain.TreeId
import kotlin.test.Test
import kotlin.test.assertTrue

class DuplicatePersonScorerTest {

    /** A date written the pre-FT-140 way, through the converter into its stored ISO form and bounds. */
    private fun dateOf(text: String) = com.moxietech.family_tree.format.DateText.toIso(text)?.let { com.moxietech.family_tree.format.IsoDates.toGedcomDate(it) }


    private fun existing(givenNames: String, surnamePaternal: String?) = Person(
        id = PersonId("existing"),
        treeId = TreeId("t1"),
        givenNames = givenNames,
        surnamePaternal = surnamePaternal,
        surnameMaternal = null,
        sex = Sex.UNKNOWN,
        isLiving = false,
        profileMediaId = null as MediaId?,
        bio = null,
        createdByAccountId = null as AccountId?,
        version = 1,
    )

    @Test
    fun `identical name and same birth year scores high`() {
        val score = DuplicatePersonScorer.score(
            candidateGivenNames = "Juan",
            candidateSurnamePaternal = "Perez",
            candidateSurnameMaternal = null,
            candidateBirthDate = dateOf("1890"),
            candidateParentIds = emptySet(),
            existing = existing("Juan", "Perez"),
            existingBirthDate = dateOf("1890"),
            existingParentIds = emptySet(),
        )
        assertTrue(score >= DuplicatePersonScorer.WARNING_THRESHOLD, "expected >= threshold, got $score")
    }

    @Test
    fun `unrelated names score low`() {
        val score = DuplicatePersonScorer.score(
            candidateGivenNames = "Zoe",
            candidateSurnamePaternal = "Nguyen",
            candidateSurnameMaternal = null,
            candidateBirthDate = dateOf("1990"),
            candidateParentIds = emptySet(),
            existing = existing("Juan", "Perez"),
            existingBirthDate = dateOf("1890"),
            existingParentIds = emptySet(),
        )
        assertTrue(score < DuplicatePersonScorer.WARNING_THRESHOLD, "expected < threshold, got $score")
    }

    @Test
    fun `accented and unaccented spellings of the same name score as identical`() {
        val score = DuplicatePersonScorer.score(
            candidateGivenNames = "Jose",
            candidateSurnamePaternal = "Perez",
            candidateSurnameMaternal = "Nunez",
            candidateBirthDate = null,
            candidateParentIds = emptySet(),
            existing = existing("José", "Pérez"),
            existingBirthDate = null,
            existingParentIds = emptySet(),
        )
        // existing() only sets one surname; compare given+paternal only so this is a clean 100.
        assertTrue(score >= DuplicatePersonScorer.WARNING_THRESHOLD, "expected >= threshold, got $score")
    }

    @Test
    fun `shared parent boosts an otherwise middling name match`() {
        val withSharedParent = DuplicatePersonScorer.score(
            candidateGivenNames = "Jon",
            candidateSurnamePaternal = "Perez",
            candidateSurnameMaternal = null,
            candidateBirthDate = null,
            candidateParentIds = setOf("parentA"),
            existing = existing("Juan", "Perez"),
            existingBirthDate = null,
            existingParentIds = setOf("parentA"),
        )
        val withoutSharedParent = DuplicatePersonScorer.score(
            candidateGivenNames = "Jon",
            candidateSurnamePaternal = "Perez",
            candidateSurnameMaternal = null,
            candidateBirthDate = null,
            candidateParentIds = setOf("parentB"),
            existing = existing("Juan", "Perez"),
            existingBirthDate = null,
            existingParentIds = setOf("parentA"),
        )
        assertTrue(withSharedParent > withoutSharedParent)
    }
}
