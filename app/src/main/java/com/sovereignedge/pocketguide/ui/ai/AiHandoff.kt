package com.sovereignedge.pocketguide.ui.ai

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sovereignedge.pocketguide.GuideApp
import com.sovereignedge.pocketguide.R
import com.sovereignedge.pocketguide.ai.Prompts
import com.sovereignedge.pocketguide.data.Entry
import com.sovereignedge.pocketguide.data.Kind
import com.sovereignedge.pocketguide.ui.common.AppIcon
import com.sovereignedge.pocketguide.ui.common.Monogram
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * An assistant the player may already pay for. The app never signs in to it or sees the answer: it hands the
 * question to the provider's own app (or website), where the player is signed in to their own subscription.
 * [prefill] is the provider's link that opens a new chat with the text already typed, where one exists.
 */
enum class AiProvider(
    val label: String,
    val maker: String,
    val appPackage: String,
    val site: String,
    val prefill: String?,
    /**
     * Whether the provider's site can be used in the in-app panel. Google refuses sign-in from browsers embedded in
     * other apps, so Gemini opens in its own app or the phone's browser instead.
     */
    val inApp: Boolean,
) {
    CLAUDE("Claude", "Anthropic", "com.anthropic.claude", "https://claude.ai/new", "https://claude.ai/new?q=", true),
    CHATGPT("ChatGPT", "OpenAI", "com.openai.chatgpt", "https://chatgpt.com/", "https://chatgpt.com/?q=", true),
    GEMINI("Gemini", "Google", "com.google.android.apps.bard", "https://gemini.google.com/app", null, false),
}

/** Links longer than this are unreliable, so longer questions go by clipboard instead. */
internal const val MAX_LINK_TEXT = 1800

/**
 * Sends [prompt] to [provider]: shared straight into its app when installed, otherwise its website is opened, with
 * the text pre-typed where the provider supports that. The text is always put on the clipboard as well, so the
 * player can paste it if the hand-off lands on an empty chat.
 */
fun handOff(context: Context, provider: AiProvider, prompt: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Question for ${provider.label}", prompt))
    val share = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, prompt).setPackage(provider.appPackage)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(share)
        return
    } catch (_: ActivityNotFoundException) {
        // Not installed (or it doesn't take shared text): fall through to the website.
    }
    val link = provider.prefill?.takeIf { prompt.length <= MAX_LINK_TEXT }?.let { it + Uri.encode(prompt) } ?: provider.site
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        Toast.makeText(context, "Question copied. Paste it if the chat opens empty.", Toast.LENGTH_LONG).show()
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No browser to open ${provider.label}. The question is on your clipboard.", Toast.LENGTH_LONG).show()
    }
}

/**
 * The sheet behind the "AI" button: the player's question, then a choice of assistant. [entryId] is the page the
 * button was pressed on, if any, so the question can be about that mission or item.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSheet(app: GuideApp, entryId: Long?, onDismiss: () -> Unit, onOpenPanel: (AiProvider, String) -> Unit, onOpenChat: () -> Unit) {
    val context = LocalContext.current
    val entry by produceState<Entry?>(null, entryId) {
        value = entryId?.let { withContext(Dispatchers.IO) { app.repo.entryNow(it) } }
    }
    // What the assistant is told about the player, worked out once when the sheet opens.
    val brief by produceState<String?>(null) {
        value = withContext(Dispatchers.IO) {
            app.repo.playthroughNow(app.settings.current.activePlaythrough)?.let {
                Prompts.playthroughBrief(it, app.repo.entriesNow(Kind.MISSION, it.id), app.repo.entriesNow(Kind.COLLECTIBLE, it.id))
            }
        }
    }
    var question by remember(entry) {
        mutableStateOf(entry?.let { "Help me with \"${it.title}\"." } ?: "What should I do next?")
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text("ASK YOUR OWN AI", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 24.dp))
            Text(
                "Opens the assistant you already pay for, here inside the guide, with your question and your playthrough filled in. " +
                    "You sign in on its own page with your own account; the guide never sees your login or the chat.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Your question") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            )
            AiProvider.entries.forEach { provider ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable(enabled = question.isNotBlank()) {
                            val prompt = Prompts.handOff(question.trim(), brief, entry, app.settings.current.spoilerFree)
                            onDismiss()
                            if (provider.inApp) onOpenPanel(provider, prompt) else handOff(context, provider, prompt)
                        }
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Monogram(provider.label)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(provider.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (provider.inApp) provider.maker else "${provider.maker}  ·  opens outside the guide (Google blocks sign-in inside other apps)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AppIcon(R.drawable.ic_chevron, null, Modifier.size(20.dp))
                }
            }
            // Only for players who chose to add an API key: the chat built into the app.
            if (app.settings.current.hasApiKey) {
                Row(
                    Modifier.fillMaxWidth().clickable { onDismiss(); onOpenChat() }.padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Monogram("K")
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Built-in chat", style = MaterialTheme.typography.titleMedium)
                        Text("Uses your Claude API key", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AppIcon(R.drawable.ic_chevron, null, Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Tip: sign in with your email, not \"Continue with Google\", which Google blocks inside other apps. " +
                    "Getaway Guide is not affiliated with any of these services.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}
