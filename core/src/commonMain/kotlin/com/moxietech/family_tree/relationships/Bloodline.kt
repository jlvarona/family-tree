package com.moxietech.family_tree.relationships

import com.moxietech.family_tree.domain.ChildRelation

/**
 * FT-156 (decisions table, "Bloodline view"): a person's blood relatives.
 *
 * [people] is the person, their biological ancestors on every side and all biological
 * descendants of those people. [notSpecifiedLinks] counts what was left out for want of a
 * recorded relationship: each parent and child joined by a "Not specified" link that would
 * have been followed had it been Biological, once per pair, and only when following it would
 * bring in someone who isn't in [people].
 */
data class Bloodline(val people: Set<String>, val notSpecifiedLinks: Int) {

    companion object {
        /**
         * The blood relatives of [person] among [people] (one tree's), over the families of
         * [graph]. A parent and child are joined when the child's link records *that* parent
         * as [ChildRelation.BIRTH], whatever it records for the other one; adoptive, step and
         * foster links and partnerships are never followed. Links naming someone outside
         * [people] are ignored, and a [person] outside them has no relatives.
         *
         * The walk goes up from [person] first and only then down, so a half-sibling reached
         * on the way down never leads up to their other parent. Everyone is visited once per
         * walk, so repeated ancestors and loops in the data end it.
         *
         * A view only: grants, home branches and *Side* use `BranchResolution`, which follows
         * every kind of link.
         */
        fun of(person: String, people: Collection<String>, graph: RelationshipGraph): Bloodline {
            val known = people.toSet()
            if (person !in known) return Bloodline(emptySet(), 0)

            val links = graph.families.flatMap { family ->
                val parents = family.partners.filter { it in known }
                family.children.filterKeys { it in known }.flatMap { (child, link) -> parents.map { Link(it, child, link.relationTo(it)) } }
            }
            val biological = links.filter { it.relation == ChildRelation.BIRTH }
            val parentsOf = biological.groupBy({ it.child }, { it.parent })
            val childrenOf = biological.groupBy({ it.parent }, { it.child })

            val ancestors = walk(listOf(person), parentsOf)
            val blood = walk(ancestors, childrenOf)

            // Going up a link makes its parent an ancestor: that adds someone when the parent or
            // one of their ancestors is not included, also if the parent already is (a cousin,
            // say). Those are the people below someone not included, that person among them.
            val belowOthers = walk(known - blood, childrenOf)
            val leftOut = links.filter { link ->
                link.relation == null &&
                    ((link.child in ancestors && link.parent in belowOthers) || (link.parent in blood && link.child !in blood))
            }
            return Bloodline(blood, leftOut.distinctBy { it.parent to it.child }.size)
        }

        private class Link(val parent: String, val child: String, val relation: ChildRelation?)

        private fun walk(starts: Collection<String>, next: Map<String, List<String>>): Set<String> {
            val seen = LinkedHashSet(starts)
            val queue = ArrayDeque(seen)
            while (queue.isNotEmpty()) {
                for (other in next[queue.removeFirst()].orEmpty()) if (seen.add(other)) queue += other
            }
            return seen
        }
    }
}
