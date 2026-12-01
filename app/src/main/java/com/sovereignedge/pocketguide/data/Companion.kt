package com.sovereignedge.pocketguide.data

/**
 * Where a playthrough stands and what the app should put in front of the player, worked out from what they have
 * ticked off. Nothing here is stored: it is recomputed whenever the lists change.
 */
data class Standing(
    /** The first story mission not yet done, in play order; null once the story is finished. */
    val next: Entry?,
    /** The mission most recently ticked off. */
    val last: Entry?,
    /** The chapter of [next] and how far through it the player is. */
    val chapter: String,
    val chapterDone: Int,
    val chapterTotal: Int,
    val storyDone: Int,
    val storyTotal: Int,
    /** The region the player is taken to be in: the next mission's, else the last finished one's, else none. */
    val region: String,
    /** Things worth doing while in [region], fewer or more depending on how the player wants to play. */
    val nearby: List<Entry>,
)

object Companion {
    /** Kinds offered as nearby suggestions, in the order they are dealt out. */
    private val NEARBY = listOf(Kind.ROBBERY, Kind.WEAPON, Kind.VEHICLE, Kind.COLLECTIBLE, Kind.LOCAL, Kind.ACTIVITY, Kind.CARDS, Kind.PERSONAL)

    /** [placed] is every non-reference entry with its done state for the playthrough, missions in play order. */
    fun standing(placed: List<Entry>, setup: Setup): Standing {
        val missions = placed.filter { it.kind == Kind.MISSION }
        val next = missions.firstOrNull { !it.done }
        val last = missions.filter { it.done }.maxByOrNull { it.doneAt }
        val chapter = next?.category ?: last?.category.orEmpty()
        val inChapter = missions.filter { it.category == chapter }
        val region = next?.region?.ifBlank { null } ?: last?.region.orEmpty()

        // Deal one of each kind in turn so the list is a mix, not eight collectibles.
        // Only groups the player made a goal of this run are suggested.
        val pools = NEARBY.filter { setup.goal(it) }.map { kind -> 
            // Within a group, things that have something to say to this build come first.
            placed.filter { it.kind == kind && !it.done && it.region == region && region.isNotEmpty() }
                .sortedByDescending { BuildAdvice.matches(it.build, setup) }.toMutableList()
        }
        val nearby = mutableListOf<Entry>()
        val limit = setup.nearby
        while (nearby.size < limit && pools.any { it.isNotEmpty() }) {
            for (pool in pools) if (pool.isNotEmpty() && nearby.size < limit) nearby += pool.removeAt(0)
        }
        return Standing(next, last, chapter, inChapter.count { it.done }, inChapter.size, missions.count { it.done }, missions.size, region, nearby)
    }
}
