package com.moxietech.family_tree.tree

import com.moxietech.family_tree.relationships.ChildLink
import com.moxietech.family_tree.relationships.ParentRelations

/** Card and spacing sizes in dp; the canvas draws at these coordinates. */
data class LayoutConfig(
    val cardWidth: Float = 208f,
    val cardHeight: Float = 72f,
    /** Between two partners, wide enough to show the drop to their children. */
    val partnerGap: Float = 32f,
    /** Between unrelated neighbours on the same generation. */
    val siblingGap: Float = 48f,
    val levelGap: Float = 96f,
    val margin: Float = 32f,
)

/** Top-left corner of a person's card. */
data class PlacedPerson(val personId: String, val x: Float, val y: Float, val generation: Int)

data class Segment(val x1: Float, val y1: Float, val x2: Float, val y2: Float)

/**
 * FT-115: one family (union) as drawn, so a line can be traced back to its record. The
 * [junction] is the couple's dot: the middle of the partner line, or below a single
 * parent's card; the children's line starts there. [lines] are the family's own segments
 * (partner line, the drop and the children's bar), each also in [TreeLayout.segments]. FT-157:
 * a child of only one partner of a couple hangs from that partner's card, on a bar of its own.
 */
data class PlacedFamily(
    val unionId: String,
    val partnerIds: List<String>,
    val junctionX: Float,
    val junctionY: Float,
    val lines: List<Segment>,
    val children: List<PlacedChildLink>,
    /**
     * FT-147: the line between the two partners (also in [lines]), the only one drawn in the
     * partnership's status; null for a family with one partner in the view.
     */
    val partnerLine: Segment? = null,
)

/** FT-115: the line from a family's bar down to one child, with the child's relation to that family. */
data class PlacedChildLink(
    val unionId: String,
    val childId: String,
    /** The child's relationship to each partner of the family (FT-112; a partner left out is "Not specified"). */
    val link: ChildLink,
    val line: Segment,
    /** Every partner of the family, in recorded order, also those outside the view. */
    val parents: List<String> = link.parents.keys.toList(),
    /**
     * The relationships the line stands for, which decide its dashes and label: all of [link],
     * or in *Bloodline* (FT-157) only the biological ones to the parents it starts from.
     */
    val drawn: ChildLink = link,
)

data class TreeLayout(
    val width: Float,
    val height: Float,
    val people: List<PlacedPerson>,
    val segments: List<Segment>,
    /**
     * Child links not drawn because they would make someone their own ancestor
     * (a loop in the data) or list a partner as their own child.
     */
    val skippedLinks: Int,
    /** FT-115: every family with a partner in the view, in the slice's union order. */
    val families: List<PlacedFamily> = emptyList(),
) {
    companion object {
        val EMPTY = TreeLayout(0f, 0f, emptyList(), emptyList(), 0)
    }
}

/**
 * Positions people and union connectors for any [GraphSlice], top generation
 * first, in the style of the tree mockup: partners side by side joined by a
 * line, children hanging from the middle of that line on a shared bar.
 *
 * Steps (a small layered-graph layout):
 * 1. **Loops.** A depth-first walk over parent → child links marks every link
 *    that closes a cycle; those links are skipped, so bad data still renders.
 * 2. **Generations.** Children sit below all their parents (a child in two
 *    unions, e.g. birth and adoptive, goes below the lower one). Partners share
 *    a generation, and people without parents sit just above their highest
 *    child. When those rules can't all hold (a partner who is also an
 *    ancestor), plain parent/child generations are used.
 * 3. **Order.** Partners on the same generation form blocks. Blocks are
 *    ordered and placed by the average position of their parents, then again
 *    bottom-up by their children, so parents end up centred over children.
 * 4. **Connectors** are straight segments in the same coordinates.
 *
 * Pure and deterministic: the same slice gives the same layout.
 */
object TreeLayoutEngine {

    private const val MAX_LEVEL_ROUNDS = 100

    /** FT-115: a single parent's couple's dot sits this far below their card (half a 24 dp target). */
    const val SINGLE_PARENT_DOT_GAP = 12f

    /**
     * FT-147: the distance between the partner lines of one couple's repeated partnerships
     * (more than the 8 dp couple's dot, less than a 24 dp target, so a tap still asks which one).
     */
    const val REPEATED_PARTNER_GAP = 10f

    /** FT-157: how far the bar of one partner's own children is from the couple's bar. */
    private const val ONE_PARENT_BAR_GAP = 16f

    fun layout(slice: GraphSlice, config: LayoutConfig = LayoutConfig()): TreeLayout {
        val ids = slice.personIds.distinct()
        if (ids.isEmpty()) return TreeLayout.EMPTY
        val n = ids.size
        val index = HashMap<String, Int>(n * 2).apply { ids.forEachIndexed { i, id -> put(id, i) } }

        var skipped = 0
        val unions = slice.unions.mapNotNull { union ->
            val partners = union.partners().mapNotNull { index[it] }.distinct()
            if (partners.isEmpty()) return@mapNotNull null
            val links = union.children.mapNotNull { link ->
                val child = index[link.childId] ?: return@mapNotNull null
                val from = if (slice.biologicalLines) {
                    biologicalParents(link, union.partners()).mapNotNull { index[it] }.distinct().ifEmpty { return@mapNotNull null }
                } else {
                    partners
                }
                LayoutChild(child, from, ParentRelations.linkOf(link))
            }.distinctBy { it.child }
            val kept = links.filter { it.child !in partners }
            skipped += links.size - kept.size
            LayoutUnion(union.id, partners.toIntArray(), kept, union.partners())
        }

        val broken = findLoopLinks(n, unions)
        skipped += broken.size

        val parentsOf = Array(n) { LinkedHashSet<Int>() }
        val childrenOf = Array(n) { LinkedHashSet<Int>() }
        unions.forEachIndexed { u, union ->
            for ((c, from) in union.children) {
                if (linkKey(u, c) in broken) continue
                for (p in from) {
                    parentsOf[c] += p
                    childrenOf[p] += c
                }
            }
        }

        val level = generations(n, unions, parentsOf, childrenOf)
        val x = order(n, unions, level, parentsOf, childrenOf, config)

        val minX = x.min() - config.cardWidth / 2
        val shift = config.margin - minX
        val levelHeight = config.cardHeight + config.levelGap
        val placed = List(n) { i ->
            PlacedPerson(ids[i], x[i] + shift - config.cardWidth / 2, config.margin + level[i] * levelHeight, level[i])
        }
        val families = connectors(unions, broken, placed, ids, config, slice.biologicalLines)
        val segments = families.flatMap { family -> family.lines + family.children.map { it.line } }
        val width = placed.maxOf { it.x } + config.cardWidth + config.margin
        val height = placed.maxOf { it.y } + config.cardHeight + config.margin
        return TreeLayout(width, height, placed, segments, skipped, families)
    }

    /** [from]: the partners the child's line starts from, all of them unless only biological lines are drawn. */
    private data class LayoutChild(val child: Int, val from: List<Int>, val link: ChildLink)

    private class LayoutUnion(val id: String, val partners: IntArray, val children: List<LayoutChild>, val allPartners: List<String>)

    private fun linkKey(union: Int, child: Int): Long = (union.toLong() shl 32) or child.toLong()

    /** Depth-first walk from people without parents first; links reaching an open node close a loop. */
    private fun findLoopLinks(n: Int, unions: List<LayoutUnion>): Set<Long> {
        val unionsOf = Array(n) { ArrayList<Int>() }
        val hasParent = BooleanArray(n)
        unions.forEachIndexed { u, union ->
            union.partners.forEach { unionsOf[it] += u }
            union.children.forEach { hasParent[it.child] = true }
        }
        val broken = HashSet<Long>()
        val color = IntArray(n) // 0 unvisited, 1 on the current path, 2 done
        val starts = (0 until n).filter { !hasParent[it] } + (0 until n).filter { hasParent[it] }
        for (start in starts) {
            if (color[start] != 0) continue
            val stack = ArrayDeque<IntArray>() // [node, union position, child position]
            stack.addLast(intArrayOf(start, 0, 0))
            color[start] = 1
            while (stack.isNotEmpty()) {
                val frame = stack.last()
                val own = unionsOf[frame[0]]
                if (frame[1] >= own.size) {
                    color[frame[0]] = 2
                    stack.removeLast()
                    continue
                }
                val u = own[frame[1]]
                val children = unions[u].children
                if (frame[2] >= children.size) {
                    frame[1]++
                    frame[2] = 0
                    continue
                }
                val (child, from) = children[frame[2]++]
                if (frame[0] !in from) continue
                val key = linkKey(u, child)
                if (key in broken) continue
                when (color[child]) {
                    0 -> {
                        color[child] = 1
                        stack.addLast(intArrayOf(child, 0, 0))
                    }
                    1 -> broken += key
                }
            }
        }
        return broken
    }

    private fun generations(
        n: Int,
        unions: List<LayoutUnion>,
        parentsOf: Array<LinkedHashSet<Int>>,
        childrenOf: Array<LinkedHashSet<Int>>,
    ): IntArray {
        // Topological order of the loop-free parent → child links.
        val indegree = IntArray(n) { parentsOf[it].size }
        val queue = ArrayDeque((0 until n).filter { indegree[it] == 0 })
        val topo = ArrayList<Int>(n)
        while (queue.isNotEmpty()) {
            val v = queue.removeFirst()
            topo += v
            for (c in childrenOf[v]) if (--indegree[c] == 0) queue.addLast(c)
        }
        if (topo.size < n) (0 until n).filterTo(topo) { it !in topo }

        fun pushChildrenDown(level: IntArray): Boolean {
            var changed = false
            for (v in topo) for (c in childrenOf[v]) {
                if (level[c] < level[v] + 1) {
                    level[c] = level[v] + 1
                    changed = true
                }
            }
            return changed
        }

        val base = IntArray(n)
        pushChildrenDown(base)
        val level = base.copyOf()
        var settled = false
        for (attempt in 1..MAX_LEVEL_ROUNDS) {
            var changed = false
            for (union in unions) {
                if (union.partners.size < 2) continue
                val top = union.partners.maxOf { level[it] }
                for (p in union.partners) if (level[p] < top) {
                    level[p] = top
                    changed = true
                }
            }
            for (v in 0 until n) {
                if (parentsOf[v].isNotEmpty() || childrenOf[v].isEmpty()) continue
                val target = childrenOf[v].minOf { level[it] } - 1
                if (level[v] < target) {
                    level[v] = target
                    changed = true
                }
            }
            if (pushChildrenDown(level)) changed = true
            if (!changed) {
                settled = true
                break
            }
        }
        val result = if (settled) level else base
        val lowest = result.min()
        return IntArray(n) { result[it] - lowest }
    }

    /** Returns each person's card centre x (before shifting into the margin). */
    private fun order(
        n: Int,
        unions: List<LayoutUnion>,
        level: IntArray,
        parentsOf: Array<LinkedHashSet<Int>>,
        childrenOf: Array<LinkedHashSet<Int>>,
        config: LayoutConfig,
    ): FloatArray {
        val maxLevel = level.max()
        val partnersOf = Array(n) { LinkedHashSet<Int>() }
        for (union in unions) {
            for (a in union.partners) for (b in union.partners) {
                if (a != b && level[a] == level[b]) partnersOf[a] += b
            }
        }

        // Blocks: people joined by partnerships on the same generation, as a chain.
        val blocksByLevel = Array(maxLevel + 1) { ArrayList<IntArray>() }
        val seen = BooleanArray(n)
        for (v in 0 until n) {
            if (seen[v]) continue
            val component = ArrayList<Int>()
            val pending = ArrayDeque(listOf(v))
            seen[v] = true
            while (pending.isNotEmpty()) {
                val w = pending.removeFirst()
                component += w
                for (p in partnersOf[w]) if (!seen[p]) {
                    seen[p] = true
                    pending.addLast(p)
                }
            }
            blocksByLevel[level[v]] += chain(component, partnersOf)
        }

        val center = FloatArray(n)
        val card = config.cardWidth
        fun blockWidth(block: IntArray) = block.size * card + (block.size - 1) * config.partnerGap

        fun place(blocks: List<IntArray>, desiredLeft: (IntArray) -> Float?) {
            val keyed = blocks.map { it to desiredLeft(it) }
            val sorted = keyed.withIndex().sortedWith(
                compareBy<IndexedValue<Pair<IntArray, Float?>>> { it.value.second == null }
                    .thenBy { it.value.second ?: 0f }
                    .thenBy { it.index },
            )
            var right = Float.NEGATIVE_INFINITY
            for ((_, entry) in sorted) {
                val (block, desired) = entry
                val left = if (right == Float.NEGATIVE_INFINITY) {
                    desired ?: 0f
                } else {
                    maxOf(desired ?: Float.NEGATIVE_INFINITY, right + config.siblingGap)
                }
                block.forEachIndexed { i, person -> center[person] = left + i * (card + config.partnerGap) + card / 2 }
                right = left + blockWidth(block)
            }
        }

        fun parentsAnchor(block: IntArray): Float? {
            val anchors = block.flatMap { person -> parentsOf[person].map { center[it] } }
            return if (anchors.isEmpty()) null else anchors.average().toFloat() - blockWidth(block) / 2
        }

        fun childrenAnchor(block: IntArray): Float? {
            val anchors = block.flatMap { person -> childrenOf[person].map { center[it] } }
            return if (anchors.isEmpty()) null else anchors.average().toFloat() - blockWidth(block) / 2
        }

        // Top-down: the first generation in input order, then under the parents.
        place(blocksByLevel[0]) { null }
        for (l in 1..maxLevel) place(blocksByLevel[l], ::parentsAnchor)
        // Bottom-up: centre parents over their children; others keep their place.
        for (l in maxLevel - 1 downTo 0) {
            place(blocksByLevel[l]) { block -> childrenAnchor(block) ?: (center[block[0]] - card / 2) }
        }
        return center
    }

    /** Orders a partner component so each partnership is between neighbours where possible. */
    private fun chain(component: List<Int>, partnersOf: Array<LinkedHashSet<Int>>): IntArray {
        if (component.size == 1) return intArrayOf(component[0])
        val members = component.toSet()
        val start = component.firstOrNull { p -> partnersOf[p].count { it in members } <= 1 } ?: component[0]
        val result = ArrayList<Int>(component.size)
        val visited = HashSet<Int>()
        fun visit(p: Int) {
            if (!visited.add(p)) return
            result += p
            partnersOf[p].filter { it in members }.forEach(::visit)
        }
        visit(start)
        component.filterNot { it in visited }.forEach { result += it }
        return result.toIntArray()
    }

    private fun connectors(
        unions: List<LayoutUnion>,
        broken: Set<Long>,
        placed: List<PlacedPerson>,
        ids: List<String>,
        config: LayoutConfig,
        biologicalLines: Boolean,
    ): List<PlacedFamily> {
        val w = config.cardWidth
        val h = config.cardHeight
        // FT-147 (PR #80 review): repeated partnerships of the same couple each get their own
        // partner line, REPEATED_PARTNER_GAP apart around the cards' middle, so an ended one's
        // dots are never painted over by another; cards stay where they are.
        val repeatOffset = FloatArray(unions.size)
        unions.indices.filter { unions[it].partners.size >= 2 }
            .groupBy { unions[it].partners.take(2).sorted() }
            .values.forEach { same ->
                same.forEachIndexed { k, u -> repeatOffset[u] = (k - (same.size - 1) / 2f) * REPEATED_PARTNER_GAP }
            }
        return unions.mapIndexed { u, union ->
            val lines = ArrayList<Segment>()
            var partnerLine: Segment? = null
            val partners = union.partners.map { placed[it] }.sortedBy { it.x }
            val anchorX: Float
            val anchorY: Float
            val junctionY: Float
            if (partners.size >= 2) {
                val left = partners[0]
                val right = partners[1]
                val x1 = left.x + w
                val y1 = left.y + h / 2 + repeatOffset[u]
                val x2 = right.x
                val y2 = right.y + h / 2 + repeatOffset[u]
                partnerLine = Segment(x1, y1, x2, y2).also { lines += it }
                anchorX = (x1 + x2) / 2
                anchorY = (y1 + y2) / 2
                junctionY = anchorY
            } else {
                anchorX = partners[0].x + w / 2
                anchorY = partners[0].y + h
                // The dot sits just below the card (on the drop), so it never covers the card's own tap area.
                junctionY = anchorY + SINGLE_PARENT_DOT_GAP
            }
            val childLinks = ArrayList<PlacedChildLink>()
            // Small per-union offset so two families' bars on one generation don't merge.
            val barOffset = config.levelGap / 2 + ((u % 3) - 1) * 6f
            fun hang(children: List<LayoutChild>, fromX: Float, fromY: Float, barY: Float) {
                if (children.isEmpty()) return
                lines += Segment(fromX, fromY, fromX, barY)
                val centres = children.map { placed[it.child].x + w / 2 }
                val minX = minOf(fromX, centres.min())
                val maxX = maxOf(fromX, centres.max())
                if (maxX > minX) lines += Segment(minX, barY, maxX, barY)
                children.forEach { (c, from, link) ->
                    val child = placed[c]
                    val drawn = if (biologicalLines) ChildLink(link.parents.filterKeys { parent -> from.any { ids[it] == parent } }) else link
                    childLinks += PlacedChildLink(union.id, child.personId, link, Segment(child.x + w / 2, barY, child.x + w / 2, child.y), union.allPartners, drawn)
                }
            }
            val kept = union.children.filter { linkKey(u, it.child) !in broken }
            hang(kept.filter { it.from.size == union.partners.size }, anchorX, anchorY, partners.maxOf { it.y } + h + barOffset)
            // FT-157: a child of one partner of the couple, on a bar apart from the couple's and the other partner's.
            partners.forEachIndexed { side, partner ->
                val alone = kept.filter { it.from.size < union.partners.size && placed[it.from.single()] == partner }
                hang(alone, partner.x + w / 2, partner.y + h, partner.y + h + barOffset + if (side == 0) -ONE_PARENT_BAR_GAP else ONE_PARENT_BAR_GAP)
            }
            PlacedFamily(union.id, union.partners.map { ids[it] }, anchorX, junctionY, lines, childLinks, partnerLine)
        }
    }
}
