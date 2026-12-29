package com.moxietech.family_tree.api

import kotlinx.serialization.Serializable

/**
 * The "whole tree" bundle (FT-004): every person and every union (with its
 * children) of one tree in a single response, already shaped for the caller's
 * living-person privacy, so a client can lay out the full tree from one call.
 */
@Serializable
data class TreeGraphDto(
    val treeId: String,
    val people: List<PersonDto>,
    val unions: List<UnionDto>,
    /**
     * FT-133: the BIRTH and DEATH events of every person the caller can see (none of a hidden
     * person's), for the dates on tree cards without one request per card. Only what a card
     * needs: no places or notes.
     */
    val lifeEvents: List<LifeEventDto> = emptyList(),
)

/**
 * FT-156: a person's blood relatives (`GET …/people/{personId}/bloodline`, the rule in `:core`
 * `Bloodline`): the person among them, shaped for the caller's living-person privacy.
 */
@Serializable
data class BloodlineDto(
    val people: List<PersonDto>,
    /** How many parent and child pairs were left out because their relationship is "Not specified". */
    val notSpecifiedLinks: Int,
)

/** FT-133: one BIRTH or DEATH event in the tree bundle ([TreeGraphDto.lifeEvents]). */
@Serializable
data class LifeEventDto(
    val id: String,
    val personId: String,
    val type: String,
    val date: GedcomDateDto?,
)
