package com.moxietech.family_tree.state

import com.moxietech.family_tree.api.EventDto
import com.moxietech.family_tree.api.TreeGraphDto

/**
 * FT-133: the life dates tree cards show, from the bundle's [TreeGraphDto.lifeEvents] (one
 * request for the whole tree). Built with the person page's own rules ([PersonProfile.timeline]
 * and [PersonProfile.lifeFacts]): nothing for a person hidden from the viewer, whatever was
 * received, and no date picked from conflicting records (the `…Differ` flags say so instead).
 */
object CardDates {

    /** Each visible person with at least one fact to show, by ID. */
    fun of(graph: TreeGraphDto, viewer: Viewer): Map<String, LifeFacts> {
        if (graph.lifeEvents.isEmpty()) return emptyMap()
        val byPerson = graph.lifeEvents.groupBy { it.personId }
        return buildMap {
            for (person in graph.people) {
                val recorded = byPerson[person.id] ?: continue
                if (!viewer.canSeeDetails(person)) continue
                val events = recorded.map { EventDto(it.id, graph.treeId, it.personId, null, it.type, it.date, null, null, 0) }
                val facts = PersonProfile.lifeFacts(PersonProfile.timeline(person, events, viewer)).copy(birthplace = null)
                if (facts.born != null || facts.died != null || facts.birthsDiffer || facts.deathsDiffer) put(person.id, facts)
            }
        }
    }
}
