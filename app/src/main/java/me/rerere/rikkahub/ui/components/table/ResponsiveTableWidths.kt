package me.rerere.rikkahub.ui.components.table

/**
 * Keep ordinary key/value tables within the measured message width. Larger tables
 * retain readable columns and are horizontally scrollable instead of being crushed.
 * The caller measures each cell against this cap before choosing shared column widths.
 */
internal fun responsiveTableColumnCap(
    viewportPx: Int,
    columnCount: Int,
    minWidthPx: Int,
    requestedMaxPx: Int,
): Int {
    val floor = minWidthPx.coerceAtLeast(1)
    val max = requestedMaxPx.coerceAtLeast(floor)
    val hasFiniteViewport = viewportPx > 0 && viewportPx != Int.MAX_VALUE
    if (!hasFiniteViewport || columnCount !in 1..2) return max
    return (viewportPx / columnCount).coerceIn(floor, max)
}
