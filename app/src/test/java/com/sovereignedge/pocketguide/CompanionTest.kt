package com.sovereignedge.pocketguide

import com.sovereignedge.pocketguide.data.BuildAdvice
import com.sovereignedge.pocketguide.data.Companion
import com.sovereignedge.pocketguide.data.Entry
import com.sovereignedge.pocketguide.data.Kind
import com.sovereignedge.pocketguide.data.Setup
import com.sovereignedge.pocketguide.data.Style
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionTest {
    private var id = 0L
    private fun entry(kind: Kind, title: String, region: String, category: String = "c", doneAt: Long = 0) =
        Entry(++id, kind, region, category, title, "", "", id.toInt(), doneAt)

    @Test
    fun followsTheStoryAndSuggestsWhatIsNearby() {
        val placed = listOf(
            entry(Kind.MISSION, "One", "Leonida Keys", "Chapter 1", doneAt = 10),
            entry(Kind.MISSION, "Two", "Vice City", "Chapter 1"),
            entry(Kind.MISSION, "Three", "Vice City", "Chapter 2"),
            entry(Kind.ROBBERY, "Rifle", "Vice City"),
            entry(Kind.ROBBERY, "Found already", "Vice City", doneAt = 5),
            entry(Kind.COLLECTIBLE, "Card", "Vice City"),
            entry(Kind.LOCAL, "Elsewhere", "Mount Kalaga"),
            entry(Kind.ACTIVITY, "Race", "Vice City"),
        )
        val standing = Companion.standing(placed, Setup(nearby = 2))
        assertEquals("Two", standing.next?.title)
        assertEquals("One", standing.last?.title)
        assertEquals("Chapter 1", standing.chapter)
        assertEquals(1 to 2, standing.chapterDone to standing.chapterTotal)
        assertEquals("Vice City", standing.region)
        // Only goals are suggested: with robberies off, the rifle is skipped.
        assertEquals(listOf("Card", "Race"), Companion.standing(placed, Setup(goals = setOf("COLLECTIBLE", "ACTIVITY"))).nearby.map { it.title })
        // Story-first: two suggestions, mixed kinds, nothing done and nothing from another region.
        assertEquals(listOf("Rifle", "Card"), standing.nearby.map { it.title })
        assertEquals(listOf("Rifle", "Card", "Race"), Companion.standing(placed, Setup(nearby = 8)).nearby.map { it.title })
    }

    @Test
    fun fallsBackWhenTheNextMissionHasNoRegionAndWhenTheStoryIsDone() {
        val unplaced = listOf(
            entry(Kind.MISSION, "One", "Port Gellhorn", doneAt = 3),
            entry(Kind.MISSION, "Two", ""),
            entry(Kind.ROBBERY, "Stash", "Port Gellhorn"),
        )
        val standing = Companion.standing(unplaced, Setup())
        assertEquals("Port Gellhorn", standing.region)
        assertEquals(listOf("Stash"), standing.nearby.map { it.title })

        val finished = Companion.standing(listOf(entry(Kind.MISSION, "Only", "Vice City", doneAt = 1)), Setup())
        assertNull(finished.next)
        assertEquals(1 to 1, finished.storyDone to finished.storyTotal)
    }

    @Test
    fun stylesSetDefaultsAndSetupSurvivesSaving() {
        assertEquals(setOf("MISSION"), Style.goalsFor(listOf("story")))
        assertEquals(8, Style.nearbyFor(listOf("story", "complete")))
        assertTrue("ROBBERY" in Style.goalsFor(listOf("story", "stealth")))
        val setup = Setup(styles = listOf("story", "stealth"), goals = setOf("ROBBERY"), jason = "quiet", lucia = "loud", stats = listOf("focus", "strength"), nearby = 2, hideAhead = true, stepByStep = false)
        assertEquals(setup, Setup.parse(setup.toJson()))
        assertEquals("Story first + Stealth and planning", setup.styleLine())
        assertTrue(setup.buildLine().startsWith("Jason quiet"))
        // A playthrough made before the guided setup keeps its style and build text.
        assertEquals(listOf("complete"), Setup.parse("", legacyStyle = "100% completion", legacyBuild = "driving").styles)
    }

    @Test
    fun buildAdviceShowsOnlyWhatThePlayerChose() {
        val page = """{"quiet":"In step 3, crouch past the dock.","loud":"Expect police.","focus":"Use slow motion on the boat.","cardio":"Long swim."}"""
        val tips = BuildAdvice.forSetup(page, Setup(jason = "quiet", lucia = "quiet", stats = listOf("focus")))
        assertEquals(listOf("Quiet: Jason and Lucia", "Focus"), tips.map { it.label })
        assertEquals(3, tips[0].step)
        // One character each way: both pieces show, each naming who it is for.
        assertEquals(listOf("Quiet: Jason", "Loud: Lucia"), BuildAdvice.forSetup(page, Setup(jason = "quiet", lucia = "loud")).map { it.label })
        assertTrue(BuildAdvice.forSetup(page, Setup()).isEmpty())
        assertTrue(BuildAdvice.forSetup("", Setup(jason = "loud")).isEmpty())
    }
}
