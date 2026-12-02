package com.sovereignedge.pocketguide.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.sovereignedge.pocketguide.data.Kind
import com.sovereignedge.pocketguide.data.Outline
import com.sovereignedge.pocketguide.data.Regions
import com.sovereignedge.pocketguide.ui.SunsetOrange
import com.sovereignedge.pocketguide.ui.SunsetPink
import com.sovereignedge.pocketguide.ui.SunsetTeal

// Map colours: sea and shallows, then one land tint per region in the order of [Regions.all]
// (mountain forest, weathered coast, farmland, swamp, city, sand).
internal val SEA = Color(0xFF2E7F9E)
internal val SEA_DEEP = Color(0xFF225F7C)
private val SHALLOWS = Color(0x5562B4C6)
private val SHALLOWS_NEAR = Color(0x9989CFD6)
private val SAND = Color(0xFFE9DCAE)
private val LAND_COLORS = listOf(
    Color(0xFF5C8C60), Color(0xFF8FA07E), Color(0xFF8DB276), Color(0xFF6BA286), Color(0xFF9DB58A), Color(0xFFDDD0A0),
)
private val HIGHLAND = Color(0xAA3C6B4A)
private val RIDGE = Color(0x5522452F)
private val URBAN = Color(0xE6CFC9DA)
private val CITY = Color(0xFFCFC9DA)
private val APRON = Color(0xFFE4E1EA)
private val ROAD = Color(0xD9FFFFFF)

/** What each kind of entry looks like as a pin. */
internal fun kindColor(kind: Kind): Color = when (kind) {
    Kind.MISSION -> SunsetPink
    Kind.PERSONAL -> Color(0xFFE8E0FF)
    Kind.ROBBERY -> SunsetOrange
    Kind.ACTIVITY -> Color(0xFFD6F26A)
    Kind.COLLECTIBLE -> SunsetTeal
    Kind.CARDS -> Color(0xFF9BE8F0)
    Kind.VEHICLE -> Color(0xFF7AB8FF)
    Kind.WEAPON -> Color(0xFFFF8A7A)
    Kind.STYLE -> Color(0xFFFFB3E6)
    Kind.FOOD -> Color(0xFFFFD166)
    Kind.LOCAL -> Color(0xFFB98BFF)
    Kind.REFERENCE -> Color.White
}

/** The map's rectangle inside a canvas of [size]: as large as fits, centred, with width over height of [aspect]. */
internal fun mapRect(size: Size, aspect: Float): Rect {
    val width = minOf(size.width, size.height * aspect)
    val height = width / aspect
    return Rect(Offset((size.width - width) / 2, (size.height - height) / 2), Size(width, height))
}

/**
 * Where the drawn map sits on the canvas. At [zoom] 1 with the focus at the centre, the whole map fits; opening a
 * region raises the zoom and moves the focus to that region. Because every shape is placed through [at], line widths
 * and text stay the same size while the geometry grows.
 */
/** How far the map can be pinched in. */
internal const val MAX_ZOOM = 7f

/** How far it can be pinched out: a little past the whole map, so Leonida sits in some open sea. */
internal const val MIN_ZOOM = 0.8f

/** From this zoom on, the whole-map view names places and shows pins, as an open region does. */
internal const val DETAIL_ZOOM = 1.6f

internal data class MapCamera(val canvas: Size, val zoom: Float, val focusX: Float, val focusY: Float) {
    private val rect = mapRect(canvas, Regions.ASPECT)
    private val centre get() = Offset(canvas.width / 2f, canvas.height / 2f)

    fun at(point: Pair<Float, Float>) = centre + Offset((point.first - focusX) * rect.width * zoom, (point.second - focusY) * rect.height * zoom)

    /**
     * The camera after a pinch or drag: zoomed by [factor] about [centroid] (so the spot under the fingers stays put)
     * and moved by [pan]. Zoom is kept between [MIN_ZOOM] and [MAX_ZOOM].
     */
    fun moved(centroid: Offset, pan: Offset, factor: Float, elastic: Boolean = false): MapCamera {
        val raw = zoom * factor
        // Elastic, a pinch past either limit still gives a little, with growing resistance; [settled] springs it back.
        val next = when {
            !elastic -> raw.coerceIn(MIN_ZOOM, MAX_ZOOM)
            raw < MIN_ZOOM && factor < 1f -> (zoom * (1f - (1f - factor) * 0.3f)).coerceAtLeast(MIN_ZOOM * 0.85f)
            raw > MAX_ZOOM && factor > 1f -> (zoom * (1f + (factor - 1f) * 0.3f)).coerceAtMost(MAX_ZOOM * 1.15f)
            else -> raw
        }
        // At or past the whole map there is nowhere to pan to, so the map stays centred.
        if (next <= 1f) return copy(zoom = next, focusX = 0.5f, focusY = 0.5f)
        val (mx, my) = toMap(centroid)
        val anchor = centroid + pan - centre
        // The focus may move only as far as keeps the drawing covering the middle of the screen: not at all when the
        // whole map is showing, further the more it is zoomed in.
        val reach = 0.5f / next
        return copy(
            zoom = next,
            focusX = (mx - anchor.x / (rect.width * next)).coerceIn(reach, 1f - reach),
            focusY = (my - anchor.y / (rect.height * next)).coerceIn(reach, 1f - reach),
        )
    }

    /** The nearest camera inside the limits: where a stretched pinch springs back to. */
    fun settled(): MapCamera {
        val z = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        if (z <= 1f) return copy(zoom = z, focusX = 0.5f, focusY = 0.5f)
        val reach = 0.5f / z
        return copy(zoom = z, focusX = focusX.coerceIn(reach, 1f - reach), focusY = focusY.coerceIn(reach, 1f - reach))
    }

    /** How far the focus may travel each way at this zoom, as (low, high); null when the whole map is showing. */
    fun focusRange(): ClosedFloatingPointRange<Float>? = if (zoom <= 1f) null else (0.5f / zoom)..(1f - 0.5f / zoom)

    /** A screen velocity in pixels per second as a focus velocity in fractions of the drawing. */
    fun focusVelocity(pixels: Offset): Pair<Float, Float> = -pixels.x / (rect.width * zoom) to -pixels.y / (rect.height * zoom)

    /** A canvas point as fractions of the drawing. */
    fun toMap(point: Offset): Pair<Float, Float> {
        val local = point - centre
        return (local.x / (rect.width * zoom) + focusX) to (local.y / (rect.height * zoom) + focusY)
    }
}

/**
 * A path through [points], rounded with Catmull-Rom curves so a few dozen hand-placed points read as a coastline
 * or a road rather than a polygon.
 */
private fun smooth(points: Outline, closed: Boolean, place: (Pair<Float, Float>) -> Offset): Path {
    val p = points.map(place)
    val n = p.size
    fun get(i: Int) = if (closed) p[Math.floorMod(i, n)] else p[i.coerceIn(0, n - 1)]
    return Path().apply {
        moveTo(p[0].x, p[0].y)
        for (i in 0 until if (closed) n else n - 1) {
            val a = get(i - 1); val b = get(i); val c = get(i + 1); val d = get(i + 2)
            val c1 = b + (c - a) / 6f
            val c2 = c - (d - b) / 6f
            cubicTo(c1.x, c1.y, c2.x, c2.y, c.x, c.y)
        }
        if (closed) close()
    }
}

/**
 * Paints the hand-drawn map of Leonida, back to front: sea, shallows around every coast, land tinted by region,
 * relief, water, built-up areas, roads. [highlight] is the open region: the others are dimmed so it stands out.
 */
internal fun DrawScope.drawLeonida(camera: MapCamera, highlight: String?) {
    val at = camera::at
    fun closed(shape: Outline) = smooth(shape, true, at)
    fun line(shape: Outline) = smooth(shape, false, at)
    fun straight(shape: Outline) = Path().apply {
        shape.forEachIndexed { i, point -> at(point).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
        close()
    }
    val coast = closed(Regions.coast)
    val islands = (Regions.all.flatMap { it.shapes } + Regions.islets).map(::closed)
    val dim = Color(0x73081A26)

    drawRect(Brush.verticalGradient(listOf(SEA, SEA_DEEP)))
    (islands + coast).forEach { drawPath(it, SHALLOWS, style = Stroke(26.dp.toPx())) }
    (islands + coast).forEach { drawPath(it, SHALLOWS_NEAR, style = Stroke(10.dp.toPx())) }

    // Bridges and the Keys causeway run under the islands they join.
    Regions.bridges.forEach { drawPath(line(it), ROAD, style = Stroke(1.6.dp.toPx())) }
    Regions.islets.forEach { drawPath(closed(it), LAND_COLORS[0]); drawPath(closed(it), SAND, style = Stroke(1.5.dp.toPx())) }
    Regions.all.forEachIndexed { index, region ->
        region.shapes.forEach {
            // Vice City's beach and bay islands are built up, so they take the city colour rather than the land's.
            drawPath(closed(it), if (region.name == "Vice City") CITY else LAND_COLORS[index])
            drawPath(closed(it), SAND, style = Stroke(1.5.dp.toPx()))
            if (highlight != null && highlight != region.name) drawPath(closed(it), dim)
        }
    }

    clipPath(coast) {
        Regions.all.forEachIndexed { index, region -> if (region.area.isNotEmpty()) drawPath(straight(region.area), LAND_COLORS[index]) }
        Regions.highlands.forEach { drawPath(closed(it), HIGHLAND) }
        Regions.ridges.forEach { drawPath(line(it), RIDGE, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)) }
        Regions.urban.forEach { drawPath(closed(it), URBAN) }
        Regions.water.forEach { drawPath(closed(it), SEA); drawPath(closed(it), SHALLOWS_NEAR, style = Stroke(1.2.dp.toPx())) }
        Regions.airfields.forEach { drawPath(closed(it), APRON) }
        Regions.roads.forEach { drawPath(line(it), ROAD, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round)) }
        Regions.all.forEach { region ->
            if (region.area.isEmpty()) return@forEach
            // Region boundaries, faint, so the tappable areas can be told apart; other regions fade when one is open.
            drawPath(straight(region.area), Color.White.copy(alpha = 0.28f), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
            if (highlight != null && highlight != region.name) drawPath(straight(region.area), dim)
        }
    }
    Regions.runways.forEach { drawLine(Color.White, at(it[0]), at(it[1]), 2.dp.toPx(), StrokeCap.Round) }
    drawPath(coast, SAND, style = Stroke(1.8.dp.toPx()))
}
