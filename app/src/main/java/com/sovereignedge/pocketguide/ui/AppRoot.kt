package com.sovereignedge.pocketguide.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sovereignedge.pocketguide.GuideApp
import com.sovereignedge.pocketguide.R
import com.sovereignedge.pocketguide.data.Kind
import com.sovereignedge.pocketguide.data.Playthrough
import com.sovereignedge.pocketguide.ui.ai.AiPanel
import com.sovereignedge.pocketguide.ui.ai.AiProvider
import com.sovereignedge.pocketguide.ui.ai.AiSheet
import com.sovereignedge.pocketguide.ui.ask.AskScreen
import com.sovereignedge.pocketguide.ui.entries.EntryDetailScreen
import com.sovereignedge.pocketguide.ui.entries.EntryListScreen
import com.sovereignedge.pocketguide.ui.home.HomeScreen
import com.sovereignedge.pocketguide.ui.home.PlaythroughDialog
import com.sovereignedge.pocketguide.ui.home.PlaythroughSheet
import com.sovereignedge.pocketguide.ui.map.MapScreen
import com.sovereignedge.pocketguide.ui.settings.SettingsScreen
import kotlinx.coroutines.launch

/** Called when something needs a playthrough (ticking a mission off) and none exists yet: opens the setup dialog. */
val LocalNeedPlaythrough = compositionLocalOf<() -> Unit> { {} }

enum class Tab(val label: String, val icon: Int) {
    Map("Map", R.drawable.ic_map),
    Story("Story", R.drawable.ic_flag),
    Explore("Explore", R.drawable.ic_explore),
    Reference("Reference", R.drawable.ic_book),
    Ask("AI", R.drawable.ic_sparkle),
}

/** Screens that open on top of the tabs. [key] identifies one for saved state and encodes it for the saved stack. */
private sealed interface Route {
    val key: String

    data object Settings : Route { override val key = "settings" }
    data object Pins : Route { override val key = "pins" }
    data class Page(val entryId: Long) : Route { override val key = "page:$entryId" }
    data class RegionList(val kind: Kind, val region: String) : Route { override val key = "list:${kind.name}:$region" }

    /** The in-app assistant panel. The question is not saved: after a restart the panel reopens on the provider's site. */
    data class Ai(val provider: AiProvider, val prompt: String) : Route { override val key = "ai:${provider.name}" }

    companion object {
        fun parse(key: String): Route? {
            val parts = key.split(':', limit = 3)
            return when (parts[0]) {
                "settings" -> Settings
                "pins" -> Pins
                "page" -> parts.getOrNull(1)?.toLongOrNull()?.let(::Page)
                "list" -> Kind.entries.firstOrNull { it.name == parts.getOrNull(1) }?.let { RegionList(it, parts.getOrElse(2) { "" }) }
                "ai" -> AiProvider.entries.firstOrNull { it.name == parts.getOrNull(1) }?.let { Ai(it, "") }
                else -> null
            }
        }
    }
}

/** Saves the open screens as their keys, so the stack comes back after Android recreates the activity. */
private val RouteStackSaver = listSaver<SnapshotStateList<Route>, String>(
    save = { stack -> stack.map { it.key } },
    restore = { keys -> keys.mapNotNull(Route::parse).toMutableStateList() },
)

@Composable
fun AppRoot(app: GuideApp) {
    val settings by app.settings.state.collectAsStateWithLifecycle()
    PocketGuideTheme(themeMode = settings.themeMode) {
        var tabIndex by rememberSaveable { mutableIntStateOf(0) }
        val routes = rememberSaveable(saver = RouteStackSaver) { mutableStateListOf() }
        // Keeps each screen's own saved state (a typed question, a search, the chosen section) while another is on top.
        val screens = rememberSaveableStateHolder()
        var showPlaythroughs by remember { mutableStateOf(false) }
        var editing by remember { mutableStateOf<Playthrough?>(null) }
        // The "AI" sheet: null when closed, otherwise the page it was opened from (0 for none).
        var aiFor by remember { mutableStateOf<Long?>(null) }
        val scope = rememberCoroutineScope()
        val snackbar = remember { SnackbarHostState() }
        // Collected in one long-lived effect: keying the effect on the message would cancel the snackbar the moment
        // the message is cleared.
        LaunchedEffect(Unit) {
            app.generator.message.collect { text ->
                if (text != null) {
                    app.generator.message.value = null
                    snackbar.showSnackbar(text)
                }
            }
        }
        val newPlaythrough = { editing = Playthrough(0, "", "", "", "", 0) }
        val openSettings = { routes.add(Route.Settings); Unit }
        val openPage = { id: Long -> routes.add(Route.Page(id)); Unit }
        val back = {
            // The closed screen's saved state goes with it; a page opened again later starts fresh.
            screens.removeState(routes.removeAt(routes.lastIndex).key)
        }

        CompositionLocalProvider(LocalNeedPlaythrough provides newPlaythrough) {
            // Edge-to-edge ignores adjustResize, so the keyboard inset is applied by hand.
            Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars))) {
                Box {
                    val route = routes.lastOrNull()
                    screens.SaveableStateProvider(route?.key ?: "tabs") { when (route) {
                        null -> Scaffold(
                            snackbarHost = { SnackbarHost(snackbar) },
                            bottomBar = {
                                NavigationBar {
                                    Tab.entries.forEachIndexed { index, tab ->
                                        NavigationBarItem(
                                            selected = tabIndex == index,
                                            onClick = { tabIndex = index },
                                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                                            label = { Text(tab.label) },
                                        )
                                    }
                                }
                            },
                        ) { padding ->
                            val modifier = Modifier.padding(bottom = padding.calculateBottomPadding())
                            val tab = Tab.entries[tabIndex]
                            screens.SaveableStateProvider("tab:${tab.name}") { when (tab) {
                                Tab.Map -> HomeScreen(
                                    app, modifier,
                                    onOpenList = { kind, region -> routes.add(Route.RegionList(kind, region)) },
                                    onOpenEntry = openPage,
                                    onOpenPins = { routes.add(Route.Pins) },
                                    onOpenSettings = openSettings,
                                    onAskNext = { aiFor = 0L },
                                    onManagePlaythroughs = { showPlaythroughs = true },
                                    onNewPlaythrough = newPlaythrough,
                                    onOpenAi = { aiFor = 0L },
                                )
                                Tab.Story -> EntryListScreen(app, listOf(Kind.MISSION), null, "Story", modifier, openPage, openSettings)
                                Tab.Explore -> EntryListScreen(app, Kind.REGIONAL - Kind.MISSION, null, "Explore", modifier, openPage, openSettings)
                                Tab.Reference -> EntryListScreen(app, listOf(Kind.REFERENCE), null, "Reference", modifier, openPage, openSettings)
                                Tab.Ask -> AskScreen(app, modifier, onOpenSettings = openSettings, onOpenAi = { aiFor = 0L })
                            } }
                        }
                        Route.Settings -> SettingsScreen(app, onBack = back)
                        Route.Pins -> MapScreen(app, onBack = back)
                        is Route.Page -> EntryDetailScreen(app, route.entryId, onBack = back, onOpenSettings = openSettings, onOpenAi = { aiFor = route.entryId })
                        is Route.Ai -> AiPanel(route.provider, route.prompt, onBack = back)
                        is Route.RegionList -> EntryListScreen(app, listOf(route.kind), route.region, route.region, Modifier, openPage, openSettings, onBack = back)
                    } }
                    if (routes.isNotEmpty()) {
                        // The assistant panel handles Back itself: it steps through the site's history first.
                        if (route !is Route.Ai) BackHandler(onBack = back)
                        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
                    }
                }
            }

            aiFor?.let { entryId -> AiSheet(app, entryId.takeIf { it != 0L }, onDismiss = { aiFor = null }, onOpenPanel = { provider, prompt -> routes.add(Route.Ai(provider, prompt)) }) }
            if (showPlaythroughs) PlaythroughSheet(
                app,
                onDismiss = { showPlaythroughs = false },
                onEdit = { editing = it },
                onNew = newPlaythrough,
            )
            editing?.let { playthrough ->
                PlaythroughDialog(
                    initial = playthrough,
                    onDismiss = { editing = null },
                    onSave = { saved ->
                        scope.launch {
                            val id = app.repo.savePlaythrough(saved)
                            // A new playthrough becomes the one being played.
                            if (saved.id == 0L) app.settings.setActivePlaythrough(id)
                        }
                        editing = null
                    },
                    onDelete = {
                        scope.launch {
                            app.repo.deletePlaythrough(playthrough.id)
                            if (settings.activePlaythrough == playthrough.id) app.settings.setActivePlaythrough(0)
                        }
                        editing = null
                    },
                )
            }
        }
    }
}
