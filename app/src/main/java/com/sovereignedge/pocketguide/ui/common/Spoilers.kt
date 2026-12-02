package com.sovereignedge.pocketguide.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovereignedge.pocketguide.GuideApp
import com.sovereignedge.pocketguide.R
import com.sovereignedge.pocketguide.data.Entry
import com.sovereignedge.pocketguide.data.Kind

/**
 * Spoiler cover for "hide the story ahead". A story mission past the next one keeps its name and write-up covered
 * until the player taps it; once revealed it stays revealed everywhere (list, map, page) until the app is closed.
 */
object Spoilers {
    private val revealed = mutableStateListOf<Long>()

    fun reveal(id: Long) { if (id !in revealed) revealed += id }

    fun isRevealed(id: Long) = id in revealed
}

/**
 * Whether an entry is story still ahead of the player that the active playthrough asks to hide. Story missions are
 * in play order, so anything past the first unticked one is ahead. Until the playthrough and its progress have loaded,
 * [loaded] is false and every unfinished mission counts as ahead, so nothing can flash uncovered.
 */
class StoryAhead(val loaded: Boolean, private val test: (Entry) -> Boolean) {
    operator fun invoke(entry: Entry): Boolean =
        if (loaded) test(entry) else entry.kind == Kind.MISSION && !entry.done && !Spoilers.isRevealed(entry.id)
}

@Composable
fun rememberStoryAhead(app: GuideApp): StoryAhead {
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val playthrough = settings.activePlaythrough
    val playthroughs by remember { app.repo.playthroughs() }.collectAsStateWithLifecycle(null)
    // Keyed on the playthrough, so a switch starts from "not loaded" rather than the last one's progress.
    val missions by remember(playthrough) { app.repo.entries(Kind.MISSION, playthrough) }.collectAsStateWithLifecycle(null)
    val all = playthroughs
    val list = missions
    if (all == null || list == null) return StoryAhead(false) { false }
    val hide = all.firstOrNull { it.id == playthrough }?.setup?.hideAhead == true
    val next = list.firstOrNull { !it.done }?.sort
    return StoryAhead(true) { entry ->
        hide && next != null && entry.kind == Kind.MISSION && !entry.done && entry.sort > next && !Spoilers.isRevealed(entry.id)
    }
}

/** The covered row: says a spoiler is there and reveals it on a tap. */
@Composable
fun SpoilerRow(modifier: Modifier = Modifier, onReveal: () -> Unit) {
    Row(
        modifier.fillMaxWidth().bouncyClickable(onClickLabel = "Reveal spoiler", onClick = onReveal).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AppIcon(R.drawable.ic_flag, null, Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text("Story ahead", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Tap to reveal spoilers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
