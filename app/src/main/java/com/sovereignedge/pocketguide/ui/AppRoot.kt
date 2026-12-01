package com.sovereignedge.pocketguide.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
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
import com.sovereignedge.pocketguide.ui.ai.AiPanel
import com.sovereignedge.pocketguide.ui.ai.AiProvider
import com.sovereignedge.pocketguide.ui.ai.AiSheet
import com.sovereignedge.pocketguide.ui.ask.AskScreen
import com.sovereignedge.pocketguide.ui.entries.EntryDetailScreen
import com.sovereignedge.pocketguide.ui.entries.EntryListScreen
import com.sovereignedge.pocketguide.ui.home.HomeScreen
import com.sovereignedge.pocketguide.ui.home.SetupScreen
import com.sovereignedge.pocketguide.ui.home.PlaythroughSheet
import com.sovereignedge.pocketguide.ui.map.MapScreen
import com.sovereignedge.pocketguide.ui.now.JournalScreen
import com.sovereignedge.pocketguide.ui.now.NowScreen
import com.sovereignedge.pocketguide.ui.now.PlayScreen
import com.sovereignedge.pocketguide.ui.settings.SettingsScreen

/** Called when something needs a playthrough (ticking a mission off) and none exists yet: opens the setup dialog. */
val LocalNeedPlaythrough = compositionLocalOf<() -> Unit> { {} }

enum class Tab(val label: String, val icon: Int) {
    Map("Map", R.drawable.ic_map),
    Now("Now", R.drawable.ic_pin),
    Story("Story", R.drawable.ic_flag),
    Explore("Explore", R.drawable.ic_explore),
    Reference("Reference", R.drawable.ic_book),
}

/** Screens that open on top of the tabs. [key] identifies one for saved state and encodes it for the saved stack. */
private sealed interface Route {
    val key: String

    data object Settings : Route { override val key = "settings" }
    data object Pins : Route { override val key = "pins" }
    data class Page(val entryId: Long) : Route { override val key = "page:$entryId" }
    data class RegionList(val kind: Kind, val region: String) : Route { override val key = "list:${kind.name}:$region" }

    /** Step-by-step play mode for one page. */
    data class Play(val entryId: Long, val step: Int = 0) : Route { override val key = "play:$entryId" }
    data object Journal : Route { override val key = "journal" }
    data object XboxSync : Route { override val key = "xbox" }

    /** The guided setup for a new playthrough (0) or an existing one. */
    data class Setup(val playthroughId: Long) : Route { override val key = "setup:$playthroughId" }

    /** The built-in chat, which only exists for players who added an API key. */
    data object Chat : Route { override val key = "chat" }

    /** The in-app assistant panel. The question is not saved: after a restart the panel reopens on the provider's site. */
    data class Ai(val provider: AiProvider, val prompt: String) : Route { override val key = "ai:${provider.name}" }

    companion object {
        fun parse(key: String): Route? {
            val parts = key.split(':', limit = 3)
            return when (parts[0]) {
                "settings" -> Settings
                "pins" -> Pins
                "journal" -> Journal
                "xbox" -> XboxSync
                "setup" -> parts.getOrNull(1)?.toLongOrNull()?.let(::Setup)
                "chat" -> Chat
                "play" -> parts.getOrNull(1)?.toLongOrNull()?.let { Play(it) }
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
        // The "AI" sheet: null when closed, otherwise the page it was opened from (0 for none).
        var aiFor by remember { mutableStateOf<Long?>(null) }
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
        val newPlaythrough = { showPlaythroughs = false; routes.add(Route.Setup(0)); Unit }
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
                                    onOpenNow = { tabIndex = Tab.Now.ordinal },
                                    onNewPlaythrough = newPlaythrough,
                                    onOpenAi = { aiFor = 0L },
                                )
                                Tab.Now -> NowScreen(
                                    app, modifier,
                                    onOpenEntry = openPage,
                                    onPlay = { routes.add(Route.Play(it)) },
                                    onOpenJournal = { routes.add(Route.Journal) },
                                    onOpenAi = { aiFor = 0L },
                                    onOpenSettings = openSettings,
                                    onManagePlaythroughs = { showPlaythroughs = true },
                                    onNewPlaythrough = newPlaythrough,
                                    onEditPlaythrough = { routes.add(Route.Setup(settings.activePlaythrough)) },
                                )
                                Tab.Story -> EntryListScreen(app, listOf(Kind.MISSION), null, "Story", modifier, openPage, openSettings)
                                Tab.Explore -> EntryListScreen(app, Kind.MAP_GROUPS, null, "Explore", modifier, openPage, openSettings)
                                Tab.Reference -> EntryListScreen(app, listOf(Kind.REFERENCE), null, "Reference", modifier, openPage, openSettings)
                            } }
                        }
                        Route.Settings -> SettingsScreen(app, onBack = back, onXboxSync = { routes.add(Route.XboxSync) })
                        Route.XboxSync -> com.sovereignedge.pocketguide.ui.sync.XboxSyncScreen(app, onBack = back)
                        Route.Pins -> MapScreen(app, onBack = back)
                        is Route.Page -> EntryDetailScreen(
                            app, route.entryId,
                            onBack = back, onOpenSettings = openSettings, onOpenAi = { aiFor = route.entryId },
                            onPlay = { step -> routes.add(Route.Play(route.entryId, step)) },
                        )
                        is Route.Play -> PlayScreen(app, route.entryId, route.step, onBack = back, onOpenPage = {
                            // Swap play mode for the full page instead of stacking them.
                            back()
                            if (routes.lastOrNull() != Route.Page(route.entryId)) routes.add(Route.Page(route.entryId))
                        })
                        is Route.Setup -> SetupScreen(app, route.playthroughId, onDone = back)
                        Route.Journal -> JournalScreen(app, onBack = back, onOpenEntry = openPage)
                        Route.Chat -> AskScreen(app, Modifier.navigationBarsPadding(), onOpenSettings = openSettings, onOpenAi = { aiFor = 0L }, onBack = back)
                        is Route.Ai -> AiPanel(route.provider, route.prompt, onBack = back)
                        is Route.RegionList -> EntryListScreen(app, listOf(route.kind), route.region, route.region, Modifier, openPage, openSettings, onBack = back)
                    } }
                    if (routes.isNotEmpty()) {
                        // The assistant panel handles Back itself: it steps through the site's history first.
                        if (route !is Route.Ai && route !is Route.Play && route !is Route.Setup) BackHandler(onBack = back)
                        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
                    }
                }
            }

            aiFor?.let { entryId -> AiSheet(app, entryId.takeIf { it != 0L }, onDismiss = { aiFor = null }, onOpenPanel = { provider, prompt -> routes.add(Route.Ai(provider, prompt)) }, onOpenChat = { routes.add(Route.Chat) }) }
            if (showPlaythroughs) PlaythroughSheet(
                app,
                onDismiss = { showPlaythroughs = false },
                onEdit = { showPlaythroughs = false; routes.add(Route.Setup(it.id)) },
                onNew = newPlaythrough,
            )
        }
    }
}
