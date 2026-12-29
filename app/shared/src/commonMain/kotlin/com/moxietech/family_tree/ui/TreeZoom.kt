package com.moxietech.family_tree.ui

import kotlin.math.ceil

/** The zoom buttons' steps; the first is the smallest zoom of a tree that fits at it. */
internal val ZOOM_STEPS = listOf(0.5f, 0.67f, 0.8f, 1f, 1.25f, 1.5f)

/** FT-152: below the first step, each one shows half as much again. */
private const val OVERVIEW_STEP = 1.5f

/** Closer to a step than this share of it, the zoom counts as that step. */
private const val ZOOM_TOLERANCE = 0.005f

/**
 * The zoom after a pinch or the wheel by [factor], within the limits. FT-152: [smallest] may be
 * larger than [zoom] (the canvas grew after *Fit*): then it can't get smaller, but doesn't jump.
 */
internal fun limitedZoom(zoom: Float, factor: Float, smallest: Float): Float =
    (zoom * factor).coerceIn(minOf(smallest, zoom), maxOf(ZOOM_STEPS.last(), zoom))

/** The zoom the *+* button goes to, or null at the largest. */
internal fun nextLarger(zoom: Float): Float? {
    var step = ZOOM_STEPS.first()
    while (step / OVERVIEW_STEP > zoom * (1 + ZOOM_TOLERANCE)) step /= OVERVIEW_STEP
    return (listOf(step) + ZOOM_STEPS).firstOrNull { it > zoom * (1 + ZOOM_TOLERANCE) }
}

/** The zoom the *−* button goes to: the next step, or [smallest] when that comes first; null when already there. */
internal fun nextSmaller(zoom: Float, smallest: Float): Float? {
    val below = zoom * (1 - ZOOM_TOLERANCE)
    if (smallest >= below) return null
    var step = ZOOM_STEPS.lastOrNull { it < below } ?: ZOOM_STEPS.first()
    while (step >= below) step /= OVERVIEW_STEP
    return maxOf(step, smallest)
}

/**
 * FT-152 (user decision): what a card shows at a zoom. From 50% up everything; below, only the
 * name, in letters that stay about as large on screen; below 25% nothing but the card itself.
 * Screen readers hear the same at every zoom.
 */
internal enum class CardDetail {
    FULL,
    NAME,
    PLAIN,
    ;

    companion object {
        fun at(zoom: Float): CardDetail = when {
            zoom >= ZOOM_STEPS.first() * (1 - ZOOM_TOLERANCE) -> FULL
            zoom >= 0.25f * (1 - ZOOM_TOLERANCE) -> NAME
            else -> PLAIN
        }
    }
}

/** FT-152: the letters of [CardDetail.NAME], before zoom: about 10 on screen, in steps so cards aren't laid out on every wheel event. */
internal fun nameSize(zoom: Float): Float = (ceil(10f / zoom / 4f - 0.01f) * 4f).coerceIn(20f, 40f)

/** FT-152: how much thicker lines and borders are drawn below 50%, so on screen they stay as thin as at 50%, not thinner. */
internal fun lineBoost(zoom: Float): Float = maxOf(1f, ceil(ZOOM_STEPS.first() / zoom * 2f - 0.01f) / 2f)

/** FT-152: how the zoom controls are laid out: equal cells, and the space around them (px). */
internal data class ControlsArrangement(val columns: Int, val rows: Int, val cellWidth: Int, val cellHeight: Int, val margin: Int)

/**
 * FT-152: the zoom controls' [count] buttons in a canvas of [width] × [height] (px): a column,
 * else a row (a phone on its side), as long as either leaves the tree a strip [reserve] wide
 * beside them or high above them. In a smaller canvas (a short window beside the open side
 * panel) they keep only [tightMargin] and are a row or two by two, whichever keeps the
 * buttons taller, which then move closer together to leave that strip.
 */
internal fun arrangeControls(
    width: Int,
    height: Int,
    count: Int,
    buttonWidth: Int,
    buttonHeight: Int,
    margin: Int,
    tightMargin: Int,
    reserve: Int,
): ControlsArrangement {
    for (columns in listOf(1, count)) {
        val rows = count / columns
        val beside = width - columns * buttonWidth - 2 * margin
        val above = height - rows * buttonHeight - 2 * margin
        if (beside >= 0 && above >= 0 && maxOf(beside, above) >= reserve) return ControlsArrangement(columns, rows, buttonWidth, buttonHeight, margin)
    }
    val high = height - 2 * tightMargin
    return listOf(count, 2).mapNotNull { columns ->
        val rows = (count + columns - 1) / columns
        val beside = width - columns * buttonWidth - 2 * tightMargin
        if (beside < 0 && columns > 2) return@mapNotNull null
        val cellWidth = minOf(buttonWidth, (width - 2 * tightMargin) / columns)
        val cellHeight = (if (beside >= reserve) high else high - reserve) / rows
        // In a canvas with no room for both, half a button's height is as low as they go.
        ControlsArrangement(columns, rows, maxOf(0, cellWidth), cellHeight.coerceIn(minOf(buttonHeight / 2, maxOf(0, high / rows)), buttonHeight), tightMargin)
    }.maxBy { it.cellHeight }
}
