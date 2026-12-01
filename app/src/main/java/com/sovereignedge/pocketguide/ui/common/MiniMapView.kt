package com.sovereignedge.pocketguide.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.sovereignedge.pocketguide.data.MiniMap
import com.sovereignedge.pocketguide.ui.SunsetOrange
import com.sovereignedge.pocketguide.ui.SunsetPink
import com.sovereignedge.pocketguide.ui.SunsetTeal
import kotlin.math.hypot
import kotlin.math.roundToInt

private val BOARD = Color(0xFF14323C)
private val WATER = Color(0xFF237A8A)
private val GREEN = Color(0xFF2F6B4F)
private val ROAD = Color(0xFF4A5F66)
private val BUILDING = Color(0xFF39606B)
private val HAZARD = Color(0xFFE5737F)
private val INK = Color(0xFF0E2229)

/** Back to front, so that water and roads sit behind the buildings drawn over them. */
private val ORDER = listOf("water", "green", "road", "zone", "building", "hazard", "pickup")

private fun kindColor(kind: String) = when (kind) {
    "water" -> WATER
    "green" -> GREEN
    "road" -> ROAD
    "hazard" -> HAZARD
    "pickup" -> SunsetOrange
    else -> BUILDING
}

/** What a kind means in words when the map does not say; only the kinds a reader could misread get a legend line. */
private fun defaultLegend(kind: String) = when (kind) {
    "hazard" -> "danger, avoid or fight through"
    "pickup" -> "pickup or getaway"
    "water" -> "water"
    else -> null
}

/**
 * A walkthrough's sketch map: labelled places, and the route as numbered stops joined by a dotted line. Tapping a
 * number calls [onStep] with that objective; [current] highlights the stop of the objective being read.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MiniMapView(map: MiniMap, modifier: Modifier = Modifier, current: Int? = null, showNotes: Boolean = true, onStep: (Int) -> Unit) {
    val measurer = rememberTextMeasurer()
    val areaLabel = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.92f))
    val pointLabel = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.75f))
    val number = MaterialTheme.typography.labelLarge.copy(color = INK)
    val step by rememberUpdatedState(onStep)
    val points by rememberUpdatedState(map.points)

    Surface(modifier, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(12.dp)) {
            Canvas(
                Modifier.fillMaxWidth().aspectRatio(MiniMap.WIDTH / MiniMap.HEIGHT).clip(MaterialTheme.shapes.medium)
                    .pointerInput(Unit) {
                        detectTapGestures { tap ->
                            val sx = size.width / MiniMap.WIDTH
                            val sy = size.height / MiniMap.HEIGHT
                            points.map { it to hypot(it.x * sx - tap.x, it.y * sy - tap.y) }
                                .filter { it.second <= 26.dp.toPx() }.minByOrNull { it.second }?.first?.steps?.firstOrNull()?.let { step(it) }
                        }
                    },
            ) {
                val sx = size.width / MiniMap.WIDTH
                val sy = size.height / MiniMap.HEIGHT
                drawRect(BOARD)

                map.areas.sortedBy { ORDER.indexOf(it.kind).let { i -> if (i < 0) ORDER.size else i } }.forEach { area ->
                    val topLeft = Offset(area.x * sx, area.y * sy)
                    val box = Size(area.w * sx, area.h * sy)
                    val corner = CornerRadius(6.dp.toPx())
                    when (area.kind) {
                        "zone" -> {
                            drawRoundRect(Color.White.copy(alpha = 0.05f), topLeft, box, corner)
                            drawRoundRect(Color.White.copy(alpha = 0.7f), topLeft, box, corner, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
                        }
                        "water" -> {
                            drawRect(WATER, topLeft, box)
                            // A few ripples, so water reads as water without a legend.
                            for (i in 0 until (box.width / 70.dp.toPx()).roundToInt().coerceIn(1, 4)) {
                                val start = topLeft + Offset(box.width * (i + 0.5f) / 4f, box.height * (0.35f + 0.25f * (i % 2)))
                                val ripple = Path().apply {
                                    moveTo(start.x, start.y)
                                    quadraticTo(start.x + 6.dp.toPx(), start.y - 5.dp.toPx(), start.x + 12.dp.toPx(), start.y)
                                    quadraticTo(start.x + 18.dp.toPx(), start.y + 5.dp.toPx(), start.x + 24.dp.toPx(), start.y)
                                }
                                if (start.x + 24.dp.toPx() < topLeft.x + box.width) drawPath(ripple, Color.White.copy(alpha = 0.45f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                        "road" -> drawRoundRect(ROAD, topLeft, box, CornerRadius(3.dp.toPx()))
                        else -> {
                            val colour = kindColor(area.kind)
                            drawRoundRect(colour.copy(alpha = if (area.kind == "building") 1f else 0.85f), topLeft, box, corner)
                            drawRoundRect(Color.White.copy(alpha = 0.28f), topLeft, box, corner, style = Stroke(1.5.dp.toPx()))
                        }
                    }
                    if (area.label.isNotBlank()) {
                        val text = measurer.measure(
                            area.label, areaLabel, overflow = TextOverflow.Ellipsis, maxLines = 2,
                            constraints = Constraints(maxWidth = (box.width - 6.dp.toPx()).roundToInt().coerceAtLeast(40)),
                        )
                        // The name goes along the top of the shape; if a numbered stop sits there, along the bottom; and
                        // if the shape is too small to keep both apart, just above or below it.
                        val left = (topLeft.x + (box.width - text.size.width) / 2f).coerceIn(2f, (size.width - text.size.width - 2f).coerceAtLeast(2f))
                        val gap = 3.dp.toPx()
                        val spots = listOf(
                            topLeft.y + gap,
                            topLeft.y + box.height - text.size.height - gap,
                            topLeft.y - text.size.height - gap,
                            topLeft.y + box.height + gap,
                        ).filter { it >= 0f && it + text.size.height <= size.height }
                        fun covered(top: Float) = map.points.any { p ->
                            val at = Offset(p.x * sx, p.y * sy)
                            at.x in (left - 14.dp.toPx())..(left + text.size.width + 14.dp.toPx()) && at.y in (top - 14.dp.toPx())..(top + text.size.height + 14.dp.toPx())
                        }
                        drawText(text, topLeft = Offset(left, spots.firstOrNull { !covered(it) } ?: spots.first()))
                    }
                }

                // The route: a dotted line through the stops, in order.
                val stops = map.points.map { Offset(it.x * sx, it.y * sy) }
                if (stops.size > 1) {
                    val route = Path().apply {
                        moveTo(stops[0].x, stops[0].y)
                        stops.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(route, SunsetTeal, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 14f))))
                }
                map.points.forEachIndexed { i, point ->
                    val at = stops[i]
                    val here = current != null && current in point.steps
                    val radius = if (here) 14.dp.toPx() else 11.dp.toPx()
                    drawCircle(Color.White, radius + 2.dp.toPx(), at)
                    drawCircle(if (here) SunsetPink else SunsetTeal, radius, at)
                    val label = if (point.steps.size > 1) "${point.steps.first()}-${point.steps.last()}" else point.steps.first().toString()
                    val text = measurer.measure(label, if (point.steps.size > 1) number.copy(fontSize = number.fontSize * 0.8f) else number)
                    drawText(text, topLeft = Offset(at.x - text.size.width / 2f, at.y - text.size.height / 2f))
                    if (point.label.isNotBlank()) {
                        val caption = measurer.measure(point.label, pointLabel)
                        val left = (at.x - caption.size.width / 2f).coerceIn(2f, (size.width - caption.size.width - 2f).coerceAtLeast(2f))
                        drawText(caption, topLeft = Offset(left, (at.y + radius + 3.dp.toPx()).coerceAtMost(size.height - caption.size.height)))
                    }
                }
            }

            if (showNotes) {
                // The legend: the route, then any kind on this map that needs saying in words.
                val kinds = map.areas.map { it.kind }.distinct()
                val lines = listOf(SunsetTeal to "your route") + kinds.mapNotNull { kind ->
                    (map.legend.firstOrNull { it.first == kind }?.second ?: defaultLegend(kind))?.let { kindColor(kind) to it }
                }
                FlowRow(Modifier.padding(top = 10.dp)) {
                    lines.forEach { (colour, text) ->
                        Row(Modifier.padding(end = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).background(colour, CircleShape))
                            Spacer(Modifier.width(6.dp))
                            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Text(
                    listOf(map.note, "Not to scale. Pieced together from written guides, so it may not line up exactly with your game.").filter { it.isNotBlank() }.joinToString(" "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}
