package com.sovereignedge.pocketguide.data

/**
 * A named spot on the drawn map: a town, an island, a landmark. [x] and [y] are fractions of the drawing, read off
 * where the game's own map labels the place. [aliases] are lowercase phrases that mean this place in guide text.
 */
data class Place(val name: String, val x: Float, val y: Float, val aliases: List<String>)

/**
 * The places the map can pin things to. Guide entries carry a written location, not coordinates, so an entry is
 * pinned to the first place its text names; that puts it in the right town, not on the exact spot. Entries that name
 * none of these stay at region level. Only places whose position is known are listed: districts the game's map does
 * not label (most of Vice City's) are deliberately absent rather than guessed.
 */
object Places {
    private const val W = 530f
    private const val H = 860f
    private fun place(name: String, x: Int, y: Int, vararg aliases: String) = Place(name, x / W, y / H, aliases.toList())

    val all = listOf(
        // Leonida Keys
        place("Key Lento", 296, 793, "key lento"),
        place("Goose Key", 55, 820, "goose key", "mile zero"),
        // Vice City and its bay
        place("Vice Beach", 503, 440, "vice beach"),
        place("Port Vice City", 441, 521, "port vice city", "port of vice city"),
        place("Gloriana Key", 432, 569, "gloriana key"),
        place("Catalan Key", 398, 590, "catalan key"),
        place("Dalton Island", 495, 553, "dalton island"),
        place("VC International Airport", 265, 521, "vc international", "vice city international", "vcia"),
        place("Hamlet", 285, 660, "hamlet"),
        // Ambrosia and the lake
        place("Ambrosia", 250, 263, "town of ambrosia", "ambrosia town", "in ambrosia"),
        place("Lake Leonida", 305, 250, "lake leonida"),
        place("Thrillbilly Mud Club", 204, 249, "thrillbilly"),
        place("Bellville", 334, 347, "bellville", "belville"),
        place("Waning Sands", 404, 301, "waning sands"),
        // The north
        place("Mount Kalaga", 222, 172, "mount kalaga", "mt. kalaga", "kalaga national park"),
        place("Millport", 376, 156, "millport"),
        // The west coast
        place("Port Gellhorn", 82, 285, "port gellhorn"),
        place("Gellhorn Raceway", 75, 392, "gellhorn international raceway", "international raceway", "gellhorn raceway"),
        place("Capri", 54, 478, "capri"),
        // The south
        place("Watson Bay", 160, 668, "watson bay"),
    )

    /** Longest alias first, so "port vice city" is not taken for something shorter. */
    private val index = all.flatMap { p -> p.aliases.map { it to p } }.sortedByDescending { it.first.length }

    /** The place an entry's text names, or null. The title counts first, then the summary, then the write-up. */
    fun locate(entry: Entry): Place? {
        for (text in listOf(entry.title, entry.summary, entry.body)) {
            val lower = text.lowercase()
            index.firstOrNull { (alias, _) -> alias in lower }?.let { return it.second }
        }
        return null
    }
}
