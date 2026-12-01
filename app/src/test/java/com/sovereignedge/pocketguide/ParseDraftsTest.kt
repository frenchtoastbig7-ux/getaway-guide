package com.sovereignedge.pocketguide

import com.sovereignedge.pocketguide.ai.parseDrafts
import org.junit.Assert.assertEquals
import org.junit.Test

class ParseDraftsTest {
    @Test
    fun readsFencedArrayAfterProseWithCitations() {
        val reply = """
            I checked two guides [1] and the list below agrees with both [2].
            ```json
            [{"region":"vice city","category":"Chapter 1","title":"First","summary":"Do a thing."},
             {"category":"","title":"Second","summary":""},
             {"category":"x","title":"  ","summary":"dropped"}]
            ```
        """.trimIndent()
        val drafts = parseDrafts(reply, "General")
        assertEquals(listOf("First", "Second"), drafts.map { it.title })
        assertEquals("General", drafts[1].category)
        assertEquals("vice city", drafts[0].region)
    }

    @Test
    fun regionSpellingsMapToTheSixRegions() {
        val canonical = com.sovereignedge.pocketguide.data.Regions::canonical
        assertEquals("Vice City", canonical("vice city"))
        assertEquals("Leonida Keys", canonical("The Keys"))
        assertEquals("Mount Kalaga", canonical("Mt. Kalaga National Park"))
        assertEquals("Port Gellhorn", canonical("Port Gellhorn"))
        assertEquals("", canonical(""))
        assertEquals("", canonical("Liberty City"))
        // The whole state, or a fragment of a name, is not a region.
        assertEquals("", canonical("Leonida"))
        assertEquals("", canonical("city"))
        assertEquals("", canonical("river"))
        assertEquals("Grassrivers", canonical("Grassrivers"))
        assertEquals("Ambrosia", canonical("ambrosia"))
        assertEquals("Leonida Keys", canonical("Leonida Keys"))
    }

    @Test
    fun readsBareArrayAndToleratesGarbage() {
        assertEquals(1, parseDrafts("""Here: [ {"title":"Only","category":"A","summary":"s"} ] done""", "G").size)
        assertEquals(0, parseDrafts("```json\n[]\n```", "G").size)
        assertEquals(0, parseDrafts("Nothing could be confirmed [1].", "G").size)
        assertEquals(0, parseDrafts("[{\"title\": \"cut off", "G").size)
    }
}
