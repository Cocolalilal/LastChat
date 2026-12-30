package com.ramagro.ai.ui.screens

import kotlin.math.floor

/** XYZ tiles for the actual displayed viewport. No GPS, farm polygon, or search text input. */
internal data class PublicMapTile(val zoom: Int, val x: Int, val y: Int) {
    val url: String get() = "https://tile.openstreetmap.org/$zoom/$x/$y.png"
}

/** Strict bounds keep accidental huge viewports and invalid coordinates off the tile service. */
internal object PublicMapViewport {
    const val MIN_ZOOM = 5
    const val MAX_ZOOM = 15
    const val TILE_SIZE = 256
    const val MAX_VISIBLE_TILES = 36

    fun allowed(optedIn: Boolean, hasTown: Boolean, measure: Boolean, localAnchor: Boolean, hasBoundary: Boolean) =
        optedIn && hasTown && !measure && !localAnchor && !hasBoundary

    fun visible(zoom: Int, left: Double, top: Double, width: Int, height: Int): List<PublicMapTile> {
        if (zoom !in MIN_ZOOM..MAX_ZOOM || !left.isFinite() || !top.isFinite() ||
            width <= 1 || height <= 1 || width > 8192 || height > 8192) return emptyList()
        val n = 1 shl zoom
        val x0 = floor(left / TILE_SIZE).toInt().coerceAtLeast(0)
        val y0 = floor(top / TILE_SIZE).toInt().coerceAtLeast(0)
        val x1 = floor((left + width - 1) / TILE_SIZE).toInt().coerceAtMost(n - 1)
        val y1 = floor((top + height - 1) / TILE_SIZE).toInt().coerceAtMost(n - 1)
        if (x0 > x1 || y0 > y1) return emptyList()
        val midX = (left + width / 2.0) / TILE_SIZE
        val midY = (top + height / 2.0) / TILE_SIZE
        return (x0..x1).flatMap { x -> (y0..y1).map { y -> PublicMapTile(zoom, x, y) } }
            .sortedBy { (it.x + 0.5 - midX).let { dx -> dx * dx } + (it.y + 0.5 - midY).let { dy -> dy * dy } }
            .take(MAX_VISIBLE_TILES)
    }
}
