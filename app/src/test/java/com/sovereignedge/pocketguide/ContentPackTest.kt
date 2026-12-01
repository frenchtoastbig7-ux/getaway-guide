package com.sovereignedge.pocketguide

import com.sovereignedge.pocketguide.data.ContentPack
import com.sovereignedge.pocketguide.data.Kind
import com.sovereignedge.pocketguide.data.Regions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ContentPackTest {
    @Test
    fun parsesRowsAndSkipsBrokenOnes() {
        val pack = ContentPack.parse(
            """{"version": 3, "entries": [
                {"kind":"MISSION","region":"Vice City","category":"Chapter 1","title":"First","summary":"s","body":"b"},
                {"kind":"NOPE","title":"Unknown kind"},
                {"kind":"ROBBERY","title":"  "},
                {"kind":"REFERENCE","category":"Weapons","title":"Pistol"}
            ]}""",
        )
        assertEquals(3, pack.version)
        assertEquals(listOf(Kind.MISSION to "First", Kind.REFERENCE to "Pistol"), pack.rows.map { it.first to it.second.title })
        assertEquals("b", pack.rows[0].second.body)
    }

    /** The pack that ships in the APK must load, and every row must sit in a real region or in none. */
    @Test
    fun bundledPackIsWellFormed() {
        val file = listOf("src/main/assets/content/pack.json", "app/src/main/assets/content/pack.json").map(::File).first { it.exists() }
        val pack = ContentPack.parse(file.readText())
        assertTrue(pack.version >= 0)
        val titles = HashSet<Pair<Kind, String>>()
        for ((kind, row) in pack.rows) {
            assertTrue("unknown region '${row.region}' on ${row.title}", row.region.isEmpty() || row.region in Regions.names)
            assertTrue("duplicate ${row.title}", titles.add(kind to row.title.lowercase()))
        }
    }
}
