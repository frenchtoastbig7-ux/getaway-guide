package com.sovereignedge.pocketguide.ui.home

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.sovereignedge.pocketguide.ui.map.importMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.roundToInt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.sp
import com.sovereignedge.pocketguide.data.Outline
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovereignedge.pocketguide.GuideApp
import com.sovereignedge.pocketguide.R
import com.sovereignedge.pocketguide.data.Entry
import com.sovereignedge.pocketguide.data.Kind
import com.sovereignedge.pocketguide.data.Playthrough
import com.sovereignedge.pocketguide.data.Region
import com.sovereignedge.pocketguide.data.Regions
import com.sovereignedge.pocketguide.ui.SunsetBar
import com.sovereignedge.pocketguide.ui.common.AppIcon
import com.sovereignedge.pocketguide.ui.common.AppIconButton
import com.sovereignedge.pocketguide.ui.common.Tile
import com.sovereignedge.pocketguide.ui.drawSunsetScene
import com.sovereignedge.pocketguide.ui.entries.kindIcon

private val REGION_COLORS = listOf(
    Color(0xFF8E6BFF), Color(0xFF4FB8E3), Color(0xFFFFA63D), Color(0xFF3FCF9A), Color(0xFFFF4F9A), Color(0xFFFFD166),
)
private val INK = Color(0xFF1A0B2E)

// Map colours: sea and shallows, then one land tint per region in the order of [Regions.all]
// (mountain forest, weathered coast, farmland, swamp, city, sand).
private val SEA = Color(0xFF2E7F9E)
private val SEA_DEEP = Color(0xFF225F7C)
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

private const val MAP_ASPECT = Regions.ASPECT

/**
 * The app's front page: the active playthrough and where the player is in the story, above the map of the game world
 * (the player's own picture of it once they import one, the app's sketch until then). Tapping a region asks what the player is after there (story, loot, easter eggs…) and opens that list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    app: GuideApp,
    modifier: Modifier,
    onOpenList: (Kind, String) -> Unit,
    onOpenEntry: (Long) -> Unit,
    onOpenPins: () -> Unit,
    onOpenSettings: () -> Unit,
    onAskNext: () -> Unit,
    onManagePlaythroughs: () -> Unit,
    onNewPlaythrough: () -> Unit,
    onOpenAi: () -> Unit,
) {
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val playthroughs by remember { app.repo.playthroughs() }.collectAsStateWithLifecycle(emptyList())
    val active = playthroughs.firstOrNull { it.id == settings.activePlaythrough }
    val placed by remember(settings.activePlaythrough) { app.repo.placed(settings.activePlaythrough) }.collectAsStateWithLifecycle(emptyList())
    var picked by remember { mutableStateOf<Region?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // The same picture the pins map uses. With one imported, it becomes the home map and the regions sit on it as labels.
    val image by produceState<ImageBitmap?>(null, settings.mapVersion) {
        value = withContext(Dispatchers.IO) { app.mapFile.takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path)?.asImageBitmap() } }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            if (withContext(Dispatchers.IO) { importMap(context, uri, app.mapFile) }) app.settings.bumpMapVersion()
            else app.generator.message.value = "That picture couldn't be read."
        }
    }
    val pickPicture = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    Column(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(132.dp)) {
            Canvas(Modifier.fillMaxSize()) { drawSunsetScene() }
            Row(Modifier.statusBarsPadding().fillMaxWidth().padding(start = 20.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("POCKET GUIDE", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("Unofficial companion for GTA VI", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                }
                AppIconButton(R.drawable.ic_image, "Use my own map picture", onClick = pickPicture)
                AppIconButton(R.drawable.ic_pin, "My pins", onClick = onOpenPins)
                AppIconButton(R.drawable.ic_settings, "Settings", onClick = onOpenSettings)
            }
        }

        PlaythroughCard(active, placed.filter { it.kind == Kind.MISSION }, onOpenEntry, onAskNext, onManagePlaythroughs, onNewPlaythrough)

        Box(Modifier.weight(1f).fillMaxWidth()) {
            RegionMap(
                placed, image, settings.regionAnchors,
                Modifier.fillMaxSize().padding(horizontal = 12.dp),
                onPick = { picked = it },
                onMove = { region, x, y -> app.settings.setRegionAnchor(region.name, x, y) },
            )
            // Hands a question to the player's own assistant (Claude, ChatGPT or Gemini) in its own app.
            ExtendedFloatingActionButton(
                onClick = onOpenAi,
                icon = { AppIcon(R.drawable.ic_sparkle, null, Modifier.size(20.dp)) },
                text = { Text("AI") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                // Top corner: open sea on the drawn map, so it covers no region or label.
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 24.dp, top = 12.dp),
            )
        }
        if (image == null) {
            TextButton(onClick = pickPicture, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Hand-drawn map  ·  use my own map picture")
            }
        } else {
            Text(
                "Tap a region  ·  hold a label and drag to place it on your map",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp, top = 4.dp),
            )
        }
    }

    picked?.let { region ->
        ModalBottomSheet(onDismissRequest = { picked = null }) {
            Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
                Text(region.name.uppercase(), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 24.dp))
                Text(region.tagline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp))
                Spacer(Modifier.height(12.dp))
                Kind.REGIONAL.forEach { kind ->
                    val rows = placed.filter { it.kind == kind && it.region == region.name }
                    Row(
                        Modifier.fillMaxWidth().clickable { picked = null; onOpenList(kind, region.name) }.padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(kindIcon(kind), null, Modifier.size(24.dp))
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(kind.label, style = MaterialTheme.typography.titleMedium)
                            Text(kind.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            if (rows.isEmpty()) "—" else "${rows.count { it.done }}/${rows.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AppIcon(R.drawable.ic_chevron, null, Modifier.padding(start = 8.dp).size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaythroughCard(
    active: Playthrough?,
    missions: List<Entry>,
    onOpenEntry: (Long) -> Unit,
    onAskNext: () -> Unit,
    onManage: () -> Unit,
    onNew: () -> Unit,
) {
    Tile(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        if (active == null) {
            Column(Modifier.padding(20.dp)) {
                Text("START A PLAYTHROUGH", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Say how you want to play and the build you're aiming for. The app then tracks where you are in the story for that run.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onNew) { Text("+ New Playthrough") }
            }
            return@Tile
        }
        Column(Modifier.clickable(onClick = onManage).padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(active.name.uppercase(), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val setup = listOf(active.style, active.build).filter { it.isNotBlank() }.joinToString("  ·  ")
                    if (setup.isNotBlank()) Text(setup, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AppIcon(R.drawable.ic_person, "Playthroughs", Modifier.padding(end = 8.dp).size(22.dp))
            }
            Spacer(Modifier.height(10.dp))
            val done = missions.count { it.done }
            SunsetBar(if (missions.isEmpty()) 0f else done.toFloat() / missions.size, Modifier.padding(end = 8.dp))
            Spacer(Modifier.height(6.dp))
            // Where the player is: the story list is in play order, so the first unticked mission is next.
            val next = missions.firstOrNull { !it.done }
            val last = missions.filter { it.done }.maxByOrNull { it.doneAt }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            missions.isEmpty() -> "STORY NOT LISTED YET"
                            next == null -> "STORY COMPLETE  ·  $done/${missions.size}"
                            else -> "NEXT UP  ·  STORY $done/${missions.size}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        when {
                            missions.isEmpty() -> "No missions listed yet. Add them in Story."
                            next != null -> next.title
                            else -> last?.title ?: ""
                        },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (next != null) Modifier.clickable { onOpenEntry(next.id) } else Modifier,
                    )
                    if (active.notes.isNotBlank()) Text(active.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = onAskNext) { Text("What next?") }
            }
        }
    }
}

/** The map's rectangle inside a canvas of [size]: as large as fits, centred, with width over height of [aspect]. */
private fun mapRect(size: Size, aspect: Float): Rect {
    val width = minOf(size.width, size.height * aspect)
    val height = width / aspect
    return Rect(Offset((size.width - width) / 2, (size.height - height) / 2), Size(width, height))
}

/**
 * A path through [points], rounded with Catmull-Rom curves so a few dozen hand-placed points read as a coastline
 * or a road rather than a polygon. [place] maps the drawing's fractions to canvas pixels.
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
 * The home map. Without a picture it draws the app's own sketch and a tap is tested against the region outlines.
 * With the player's picture it draws that, with one label per region: a tap picks the nearest label, and a label
 * can be held and dragged to where that region really is on their map.
 */
@Composable
private fun RegionMap(
    placed: List<Entry>,
    image: ImageBitmap?,
    saved: Map<String, Pair<Float, Float>>,
    modifier: Modifier,
    onPick: (Region) -> Unit,
    onMove: (Region, Float, Float) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.titleLarge.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize, color = INK)
    val outline = MaterialTheme.colorScheme.background
    // White capitals with a dark halo, the way place names sit on a printed map.
    val halo = Shadow(Color(0xCC0B1E2A), Offset(0f, 1f), 6f)
    val mapLabel = MaterialTheme.typography.titleLarge.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize, color = Color.White, shadow = halo)
    val mapCount = MaterialTheme.typography.labelMedium.copy(color = Color.White, shadow = halo)
    val countyLabel = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.5.sp, color = Color.White.copy(alpha = 0.72f), shadow = halo)
    val aspect = image?.let { it.width.toFloat() / it.height } ?: MAP_ASPECT
    // A label being dragged, before it is saved on release.
    var dragging by remember { mutableStateOf<Pair<Region, Offset>?>(null) }
    fun anchor(region: Region): Pair<Float, Float> =
        dragging?.takeIf { it.first == region }?.second?.let { it.x to it.y } ?: saved[region.name] ?: region.label

    val pick by rememberUpdatedState(onPick)
    val move by rememberUpdatedState(onMove)
    val aspectNow by rememberUpdatedState(aspect)
    val hasImage by rememberUpdatedState(image != null)
    // Read through state, not through a captured function: the gesture coroutines below outlive any one composition.
    val savedNow by rememberUpdatedState(saved)
    val anchorNow = { region: Region -> dragging?.takeIf { it.first == region }?.second?.let { it.x to it.y } ?: savedNow[region.name] ?: region.label }
    Canvas(
        modifier
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val rect = mapRect(Size(size.width.toFloat(), size.height.toFloat()), aspectNow)
                    val x = (tap.x - rect.left) / rect.width
                    val y = (tap.y - rect.top) / rect.height
                    val region = if (hasImage) {
                        Regions.all.takeIf { x in 0f..1f && y in 0f..1f }?.minByOrNull { r -> anchorNow(r).let { hypot(it.first - x, it.second - y) } }
                    } else {
                        Regions.at(x, y)
                    }
                    region?.let { pick(it) }
                }
            }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { start ->
                        if (hasImage) {
                            val rect = mapRect(Size(size.width.toFloat(), size.height.toFloat()), aspectNow)
                            val x = (start.x - rect.left) / rect.width
                            val y = (start.y - rect.top) / rect.height
                            Regions.all.minByOrNull { r -> anchorNow(r).let { hypot(it.first - x, it.second - y) } }
                                ?.takeIf { r -> anchorNow(r).let { hypot((it.first - x) * rect.width, (it.second - y) * rect.height) } < 56.dp.toPx() }
                                ?.let { dragging = it to Offset(x, y) }
                        }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        val rect = mapRect(Size(size.width.toFloat(), size.height.toFloat()), aspectNow)
                        dragging = dragging?.let { (region, at) ->
                            region to Offset((at.x + amount.x / rect.width).coerceIn(0f, 1f), (at.y + amount.y / rect.height).coerceIn(0f, 1f))
                        }
                    },
                    onDragEnd = { dragging?.let { (region, at) -> move(region, at.x, at.y) }; dragging = null },
                    onDragCancel = { dragging = null },
                )
            },
    ) {
        val rect = mapRect(size, aspect)
        fun at(point: Pair<Float, Float>) = Offset(rect.left + point.first * rect.width, rect.top + point.second * rect.height)

        if (image != null) {
            drawImage(image, dstOffset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt()), dstSize = IntSize(rect.width.roundToInt(), rect.height.roundToInt()))
            Regions.all.forEachIndexed { index, region ->
                val rows = placed.filter { it.region == region.name }
                val text = region.name.uppercase() + if (rows.isEmpty()) "" else "  ${rows.count { it.done }}/${rows.size}"
                val label = measurer.measure(text, labelStyle)
                val centre = at(anchor(region))
                val pad = Offset(10.dp.toPx(), 5.dp.toPx())
                val box = Size(label.size.width + pad.x * 2, label.size.height + pad.y * 2)
                val corner = Offset(
                    (centre.x - box.width / 2).coerceIn(0f, (size.width - box.width).coerceAtLeast(0f)),
                    (centre.y - box.height / 2).coerceIn(0f, (size.height - box.height).coerceAtLeast(0f)),
                )
                val lifted = dragging?.first == region
                drawRoundRect(outline, corner - Offset(2.dp.toPx(), 2.dp.toPx()), Size(box.width + 4.dp.toPx(), box.height + 4.dp.toPx()), CornerRadius(box.height))
                drawRoundRect(REGION_COLORS[index % REGION_COLORS.size].copy(alpha = if (lifted) 0.7f else 1f), corner, box, CornerRadius(box.height))
                drawText(label, topLeft = corner + pad)
            }
            return@Canvas
        }

        // The drawn map, back to front: sea, shallows around every coast, land tinted by region, relief, water,
        // built-up areas, roads, then the names.
        fun closed(shape: Outline) = smooth(shape, true, ::at)
        fun line(shape: Outline) = smooth(shape, false, ::at)
        fun straight(shape: Outline) = Path().apply {
            shape.forEachIndexed { i, point -> at(point).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
            close()
        }
        val coast = closed(Regions.coast)
        val islands = (Regions.all.flatMap { it.shapes } + Regions.islets).map(::closed)

        clipPath(Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(22.dp.toPx()))) }) {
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
                // Region boundaries, faint, so the tappable areas can be told apart.
                Regions.all.forEach { region -> if (region.area.isNotEmpty()) drawPath(straight(region.area), Color.White.copy(alpha = 0.28f), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))) }
            }
            Regions.runways.forEach { drawLine(Color.White, at(it[0]), at(it[1]), 2.dp.toPx(), StrokeCap.Round) }
            drawPath(coast, SAND, style = Stroke(1.8.dp.toPx()))

            Regions.counties.forEach { (name, where) ->
                val text = measurer.measure(name.uppercase(), countyLabel)
                val centre = at(where)
                drawText(text, topLeft = Offset(centre.x - text.size.width / 2f, centre.y - text.size.height / 2f))
            }
            Regions.all.forEach { region ->
                val rows = placed.filter { it.region == region.name }
                val name = measurer.measure(region.name.uppercase(), mapLabel)
                val centre = at(region.label)
                val left = (centre.x - name.size.width / 2f).coerceIn(4.dp.toPx(), (size.width - name.size.width - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()))
                drawText(name, topLeft = Offset(left, centre.y - name.size.height / 2f))
                if (rows.isNotEmpty()) {
                    val count = measurer.measure("${rows.count { it.done }}/${rows.size}", mapCount)
                    drawText(count, topLeft = Offset(left + (name.size.width - count.size.width) / 2f, centre.y + name.size.height / 2f - 2.dp.toPx()))
                }
            }
        }
    }
}
