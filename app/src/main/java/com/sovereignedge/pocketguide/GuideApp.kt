package com.sovereignedge.pocketguide

import android.app.Application
import com.sovereignedge.pocketguide.ai.ClaudeService
import com.sovereignedge.pocketguide.ai.Generator
import com.sovereignedge.pocketguide.data.ContentPack
import com.sovereignedge.pocketguide.data.Draft
import com.sovereignedge.pocketguide.data.Kind
import com.sovereignedge.pocketguide.data.Marker
import com.sovereignedge.pocketguide.data.Playthrough
import com.sovereignedge.pocketguide.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class GuideApp : Application() {
    lateinit var repo: Repo
    lateinit var secrets: SecretStore
    lateinit var settings: Settings
    lateinit var claude: ClaudeService
    lateinit var generator: Generator
    lateinit var xbox: com.sovereignedge.pocketguide.sync.XboxSync

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** The player's own map picture, copied into app storage when they import one. */
    val mapFile: File get() = File(filesDir, "map.jpg")

    override fun onCreate() {
        super.onCreate()
        secrets = SecretStore(this)
        settings = Settings(this, secrets)
        repo = Repo(this)
        claude = ClaudeService(settings)
        generator = Generator(scope, repo, settings, claude)
        xbox = com.sovereignedge.pocketguide.sync.XboxSync(this, scope, repo, secrets)
        loadBuiltInGuide()
        scope.launch(Dispatchers.IO) { ensureActivePlaythrough() }
    }

    /**
     * Keeps a playthrough open whenever one exists: after a backup is restored (settings are not backed up) or the
     * open one is deleted, the most recently created one takes over instead of the app looking empty.
     */
    suspend fun ensureActivePlaythrough() = withContext(Dispatchers.IO) {
        val active = settings.current.activePlaythrough
        if (active != 0L && repo.playthroughNow(active) != null) return@withContext
        settings.setActivePlaythrough(repo.playthroughsNow().maxByOrNull { it.created }?.id ?: 0L)
    }

    /** Loads the bundled guide on first run and after an update that carries a newer one. */
    fun loadBuiltInGuide(force: Boolean = false) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val pack = ContentPack.read(this@GuideApp)
                if (force || pack.version > settings.current.packVersion) {
                    repo.importPack(pack.rows)
                    settings.setPackVersion(pack.version)
                }
            }.onFailure { android.util.Log.e("PocketGuide", "Built-in guide failed to load", it) }
        }
    }

    /**
     * Debug builds only: a realistic playthrough on the built-in guide, for store screenshots. Partway through
     * Chapter 2, with a build chosen and a few things found along the way.
     */
    suspend fun seedShowcase() {
        val setup = com.sovereignedge.pocketguide.data.Setup(
            styles = listOf("story", "stealth"),
            goals = com.sovereignedge.pocketguide.data.Style.goalsFor(listOf("story", "stealth")),
            jason = "quiet", lucia = "loud", stats = listOf("strength", "cardio"),
        )
        val id = repo.savePlaythrough(Playthrough(0, "Jason & Lucia", setup.styleLine(), setup.buildLine(), "", System.currentTimeMillis(), setup))
        settings.setActivePlaythrough(id)
        val story = com.sovereignedge.pocketguide.sync.Catchup.story(repo.entriesNow(Kind.MISSION, id))
        story.take(31).forEach { repo.setEntryDone(id, it.id, true) }
        repo.entriesNow(Kind.ROBBERY, id).filter { it.region == "Leonida Keys" }.take(2).forEach { repo.setEntryDone(id, it.id, true) }
        repo.entriesNow(Kind.COLLECTIBLE, id).take(3).forEach { repo.setEntryDone(id, it.id, true) }
        repo.addJournalNote(id, "Saved the Starlet Motel run for later. Need cash before Vice City.")
    }

    /** Debug builds only: obviously fake rows for looking at the screens without spending API credit. */
    suspend fun seedDemo() {
        val note = "Placeholder row for trying the app; not real game content."
        repo.addDrafts(
            Kind.MISSION,
            (1..3).map { Draft("Sample chapter 1", "Sample mission $it", note, "Vice City") } +
                (4..5).map { Draft("Sample chapter 2", "Sample mission $it", note, "Grassrivers") },
        )
        repo.addDrafts(Kind.COLLECTIBLE, (1..6).map { Draft("Sample collectible type", "Sample collectible $it", "Placeholder location.", if (it < 4) "Vice City" else "Leonida Keys") })
        repo.addDrafts(Kind.ROBBERY, (1..2).map { Draft("Safes", "Sample loot $it", "Placeholder location.", "Vice City") })
        repo.addDrafts(Kind.LOCAL, listOf(Draft("Easter Eggs", "Sample easter egg", "Placeholder location.", "Mount Kalaga")))
        repo.addDrafts(Kind.REFERENCE, listOf("Vehicles", "Weapons").flatMap { c -> (1..3).map { Draft(c, "Sample ${c.lowercase().dropLast(1)} $it", "Placeholder facts.") } })
        val playthrough = repo.savePlaythrough(Playthrough(0, "Sample run", "Story first", "Placeholder build: driving and stealth", "", 0))
        settings.setActivePlaythrough(playthrough)
        repo.entriesNow(Kind.MISSION).firstOrNull()?.let {
            repo.setEntryDone(playthrough, it.id, true)
            repo.setBody(it.id, "## Sample walkthrough\n\n1. This is **placeholder** text.\n2. Real pages come from the built-in guide.\n\n### Sources\n- [Example](https://example.com)", com.sovereignedge.pocketguide.data.Source.USER)
        }
        repo.saveMarker(Marker(0, "Sample collectible type", "Sample pin", "Placeholder note.", 0.35f, 0.4f))
        val shop = repo.saveMarker(Marker(0, "Shops", "Sample shop", "", 0.62f, 0.55f))
        repo.setMarkerDone(playthrough, shop, true)
    }
}
