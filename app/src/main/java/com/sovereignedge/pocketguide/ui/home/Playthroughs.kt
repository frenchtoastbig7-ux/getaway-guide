package com.sovereignedge.pocketguide.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovereignedge.pocketguide.GuideApp
import com.sovereignedge.pocketguide.R
import com.sovereignedge.pocketguide.data.Playthrough
import com.sovereignedge.pocketguide.ui.common.AppIconButton

/** Starting points for "how do you want to play"; the player can pick one, edit it or write their own. */
private val STYLES = listOf("Story first", "100% completion", "Free roam and chaos", "Stealth and planning", "Money and business")

/** Switch between playthroughs, edit one or start another. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaythroughSheet(app: GuideApp, onDismiss: () -> Unit, onEdit: (Playthrough) -> Unit, onNew: () -> Unit) {
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val playthroughs by remember { app.repo.playthroughs() }.collectAsStateWithLifecycle(emptyList())
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text("PLAYTHROUGHS", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 24.dp))
            Text(
                "Progress is kept separately for each one. Guide pages and pins are shared.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(8.dp))
            playthroughs.forEach { playthrough ->
                Row(
                    Modifier.fillMaxWidth().clickable { app.settings.setActivePlaythrough(playthrough.id) }.padding(start = 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = playthrough.id == settings.activePlaythrough, onClick = { app.settings.setActivePlaythrough(playthrough.id) })
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(playthrough.name, style = MaterialTheme.typography.titleMedium)
                        val setup = listOf(playthrough.style, playthrough.build).filter { it.isNotBlank() }.joinToString("  ·  ")
                        if (setup.isNotBlank()) Text(setup, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                    AppIconButton(R.drawable.ic_edit, "Edit ${playthrough.name}") { onEdit(playthrough) }
                }
            }
            Button(onClick = onNew, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) { Text("+ New Playthrough") }
        }
    }
}

/** Create or edit a playthrough: its name, how the player wants to play and the build they intend. */
@Composable
fun PlaythroughDialog(initial: Playthrough, onDismiss: () -> Unit, onSave: (Playthrough) -> Unit, onDelete: () -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var style by remember { mutableStateOf(initial.style) }
    var build by remember { mutableStateOf(initial.build) }
    var notes by remember { mutableStateOf(initial.notes) }
    val isNew = initial.id == 0L
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "NEW PLAYTHROUGH" else "EDIT PLAYTHROUGH") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("How do you want to play?", style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    STYLES.forEach { preset -> FilterChip(selected = style == preset, onClick = { style = preset }, label = { Text(preset) }) }
                }
                OutlinedTextField(style, { style = it }, label = { Text("Play style") }, placeholder = { Text("Pick one above or describe it") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    build, { build = it },
                    label = { Text("Character build") },
                    placeholder = { Text("What you want to be good at: skills, weapons, vehicles") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!isNew) OutlinedTextField(
                    notes, { notes = it },
                    label = { Text("Where you are right now") },
                    placeholder = { Text("Optional note, e.g. what you're in the middle of") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "This is yours to keep track of the run. If you use the AI button, it is passed along with your question.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(initial.copy(name = name, style = style, build = build, notes = notes)) }) {
                Text(if (isNew) "Start" else "Save")
            }
        },
        dismissButton = {
            Row {
                if (!isNew) TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
