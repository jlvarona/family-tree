package com.moxietech.family_tree.state

import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.domain.EventType
import com.moxietech.family_tree.domain.UnionType
import com.moxietech.family_tree.format.IsoDate
import com.moxietech.family_tree.format.IsoDates
import com.moxietech.family_tree.relationships.UnionKinds
import com.moxietech.family_tree.tree.PartnershipStatus
import com.moxietech.family_tree.tree.PartnershipStatuses

enum class Occasion { BIRTHDAY, WEDDING, DEATH }

/** One occasion that comes back every year on [date]'s month and day. [personIds]: the person, or both spouses. */
data class Anniversary(val occasion: Occasion, val personIds: List<String>, val date: IsoDate.Point) {
    /** Whether a common year shows it on March 1, having no February 29. */
    val onLeapDay: Boolean get() = date.month == 2 && date.day == 29
}

/**
 * FT-162: the family's anniversaries, worked out from the whole-tree bundle, so they follow every
 * reload of it and work offline. Rules (decisions table, "Family anniversary calendar (FT-162)"):
 *
 * - Births and deaths of everyone the viewer sees; weddings of marriages that are ongoing
 *   ([PartnershipStatuses]) and whose spouses the viewer both sees.
 * - Only exact dates. Records of one occasion count once; if they can't all be true the
 *   occasion is left out. A less exact record that allows the exact date doesn't contradict it.
 */
class Anniversaries private constructor(all: List<Anniversary>) {
    private val byMonthDay = all.groupBy { key(it.date.month!!, it.date.day!!) }

    /** What is shown on [day] (days since 1970-01-01), from the year each occasion happened. */
    fun on(day: Long): List<Anniversary> {
        val date = IsoDates.dayAt(day)
        val onDate = byMonthDay[key(date.month!!, date.day!!)].orEmpty()
        val moved = if (date.month == 3 && date.day == 1 && IsoDates.epochDay(date.year, 2, 29) == null) byMonthDay[key(2, 29)].orEmpty() else emptyList()
        return (moved + onDate).filter { it.date.year <= date.year }
    }

    companion object {
        private fun key(month: Int, day: Int) = month * 100 + day

        fun of(graph: TreeGraphDto, viewer: Viewer): Anniversaries {
            val people = graph.people.associateBy { it.id }
            val visible = graph.people.filter(viewer::canSeeDetails)
            val events = graph.lifeEvents.groupBy { it.personId to it.type }
            fun recorded(personId: String, type: EventType) = exactDate(events[personId to type.name].orEmpty().map { it.date?.value })
            val lives = visible.flatMap { person ->
                listOfNotNull(
                    recorded(person.id, EventType.BIRTH)?.let { Anniversary(Occasion.BIRTHDAY, listOf(person.id), it) },
                    recorded(person.id, EventType.DEATH)?.let { Anniversary(Occasion.DEATH, listOf(person.id), it) },
                )
            }
            val weddings = graph.unions
                .filter { it.partner2Id != null && UnionKinds.read(it.type, it.endReason)?.type == UnionType.MARRIED }
                .groupBy { setOf(it.partner1Id, it.partner2Id) }
                .values.mapNotNull { records ->
                    val byStatus = records.groupBy { PartnershipStatuses.of(it, people) }
                    val current = byStatus[PartnershipStatus.CURRENT] ?: return@mapNotNull null
                    val date = exactDate(current.map { it.startDate?.value }) ?: return@mapNotNull null
                    // The same wedding recorded again as ended: the marriage isn't ongoing.
                    if (byStatus[PartnershipStatus.ENDED].orEmpty().any { it.startDate?.value == date.iso }) return@mapNotNull null
                    Anniversary(Occasion.WEDDING, listOfNotNull(current.first().partner1Id, current.first().partner2Id), date)
                }
            val names = visible.associate { it.id to Viewer.sortKey(it) }
            return Anniversaries((lives + weddings).sortedWith(compareBy({ it.occasion }, { names[it.personIds.first()] })))
        }

        /** The one exact day every one of [records] allows, or null. */
        private fun exactDate(records: List<String?>): IsoDate.Point? {
            val dates = records.mapNotNull { text -> text?.let { IsoDates.parse(it.trim()) } }
            val exact = dates.filterIsInstance<IsoDate.Point>().filter { it.day != null && !it.approximate }.distinct().singleOrNull() ?: return null
            return exact.takeIf { dates.all { date -> IsoDates.allows(date, exact) } }
        }
    }
}
