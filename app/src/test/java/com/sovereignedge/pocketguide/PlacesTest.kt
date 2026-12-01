package com.sovereignedge.pocketguide

import com.sovereignedge.pocketguide.data.Entry
import com.sovereignedge.pocketguide.data.Kind
import com.sovereignedge.pocketguide.data.Places
import com.sovereignedge.pocketguide.data.Regions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlacesTest {
    private fun entry(title: String, summary: String = "", body: String = "") = Entry(1, Kind.WEAPON, "", "c", title, summary, body, 0)

    @Test
    fun pinsAnEntryToThePlaceItsTextNames() {
        assertEquals("Key Lento", Places.locate(entry("Free rifle", "On the radio tower in Key Lento."))?.name)
        assertEquals("Port Vice City", Places.locate(entry("Stash", "Behind the cranes at Port Vice City"))?.name)
        assertEquals("Goose Key", Places.locate(entry("Tank", "Parked at Mile Zero Air Station"))?.name)
        // The title outranks the write-up.
        assertEquals("Hamlet", Places.locate(entry("Hamlet impound", body = "Drive in from Key Lento."))?.name)
        assertNull(Places.locate(entry("Somewhere", "On a rooftop in Ocean Beach")))
    }

    /** Every place must sit on land that belongs to a region, or its pin could never be reached by zooming in. */
    @Test
    fun everyPlaceIsInsideARegion() {
        val atSea = Places.all.filter { Regions.at(it.x, it.y) == null }.map { it.name }
        assertEquals("places drawn in open sea", emptyList<String>(), atSea)
    }
}
