package com.sovereignedge.pocketguide.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * The choices made when a playthrough is set up. They steer what the app puts in front of the player: which map
 * groups count as goals, how many suggestions the Now tab makes, whether missions open step by step, and whether
 * the story ahead stays hidden. The build part mirrors the game's own systems (see the "Character build" pages).
 */
data class Setup(
    /** Ways of playing this run, by [Style.id]; any number of them. */
    val styles: List<String> = emptyList(),
    /** The groups the player cares about this run, as [Kind] names. The story is always tracked. */
    val goals: Set<String> = Kind.REGIONAL.map { it.name }.toSet(),
    /** Criminal Profile each character is being steered toward: "quiet", "loud" or "" for no preference. */
    val jason: String = "",
    val lucia: String = "",
    /** Trained stats to keep up, in the player's order of priority: "strength", "cardio", "focus". */
    val stats: List<String> = emptyList(),
    /** Anything else about the build, in the player's own words. */
    val buildNotes: String = "",
    /** True to open missions one objective at a time; false for players who only want the summary. */
    val stepByStep: Boolean = true,
    /** How many things the Now tab suggests nearby: 0 turns suggestions off. */
    val nearby: Int = 4,
    /** Keep the names and summaries of missions beyond the next one hidden. */
    val hideAhead: Boolean = false,
) {
    fun goal(kind: Kind) = kind == Kind.MISSION || kind.name in goals

    /** The play styles as one line, e.g. "Story first + Stealth and planning". Shown under the playthrough's name. */
    fun styleLine(): String = styles.mapNotNull { id -> Style.all.firstOrNull { it.id == id }?.label }.joinToString(" + ")

    /** The build as one line, for the playthrough list and for an assistant the question is handed to. */
    fun buildLine(): String = listOfNotNull(
        jason.takeIf { it.isNotEmpty() }?.let { "Jason ${profileLabel(it)}" },
        lucia.takeIf { it.isNotEmpty() }?.let { "Lucia ${profileLabel(it)}" },
        stats.takeIf { it.isNotEmpty() }?.joinToString(", ", prefix = "training ") { it.replaceFirstChar(Char::uppercase) },
        buildNotes.trim().takeIf { it.isNotEmpty() },
    ).joinToString("  ·  ")

    fun toJson(): String = JSONObject()
        .put("styles", JSONArray(styles)).put("goals", JSONArray(goals.toList()))
        .put("jason", jason).put("lucia", lucia).put("stats", JSONArray(stats)).put("buildNotes", buildNotes)
        .put("stepByStep", stepByStep).put("nearby", nearby).put("hideAhead", hideAhead).toString()

    companion object {
        val PROFILES = listOf("quiet", "loud")
        val STATS = listOf("strength", "cardio", "focus")
        val NEARBY_CHOICES = listOf(0 to "Off", 2 to "A couple", 4 to "A few", 8 to "Lots")

        fun profileLabel(profile: String) = if (profile == "quiet") "quiet (Professional or Hardened)" else "loud (Violent or Psycho)"

        /** One line on what a stat is and how the game has you raise it, from the guide's build pages. */
        fun statTip(stat: String) = when (stat) {
            "strength" -> "Strength sets maximum health. Lift weights until the fitness ring closes, then eat a protein bar or shake to lock it in. It fades if neglected."
            "cardio" -> "Cardio sets maximum stamina. Gym treadmills and bikes are fastest; running, cycling and swimming count but are slow. It fades if neglected."
            else -> "Focus sets how long slow-motion aiming lasts. How it refills depends on your Criminal Profile."
        }

        fun profileTip(profile: String) = if (profile == "quiet") {
            "Quiet: keep kills low and bystanders safe. Non-lethal takedowns and considerate actions earn Focus, and police respond less aggressively."
        } else {
            "Loud: headshots earn Focus, but police respond harder and at Psycho you can't surrender. Ease off before Irredeemable, which is permanent."
        }

        private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }

        /** [legacyStyle] is the single free-text style of a playthrough made before the guided setup existed. */
        fun parse(json: String, legacyStyle: String = "", legacyBuild: String = ""): Setup {
            if (json.isBlank()) {
                val known = Style.all.filter { it.label.equals(legacyStyle.trim(), ignoreCase = true) }.map { it.id }
                return Setup(styles = known, nearby = Style.nearbyFor(known), buildNotes = legacyBuild)
            }
            return runCatching {
                val o = JSONObject(json)
                Setup(
                    styles = o.optJSONArray("styles").strings(),
                    goals = o.optJSONArray("goals").strings().toSet(),
                    jason = o.optString("jason"),
                    lucia = o.optString("lucia"),
                    stats = o.optJSONArray("stats").strings(),
                    buildNotes = o.optString("buildNotes"),
                    stepByStep = o.optBoolean("stepByStep", true),
                    nearby = o.optInt("nearby", 4),
                    hideAhead = o.optBoolean("hideAhead", false),
                )
            }.getOrDefault(Setup())
        }
    }
}

/** A way of playing, and what choosing it sets up by default. The player can change every default afterwards. */
data class Style(val id: String, val label: String, val effect: String, val goals: List<Kind>, val nearby: Int) {
    companion object {
        val all = listOf(
            Style("story", "Story first", "Follow the missions; the app stays out of the way with only a couple of suggestions.", listOf(Kind.MISSION), 2),
            Style("complete", "100% completion", "Track every group on the map and suggest as much as possible wherever you are.", Kind.REGIONAL, 8),
            Style("stealth", "Stealth and planning", "Robberies and their tools come first: safes, illegal operations, unique weapons.", listOf(Kind.MISSION, Kind.ROBBERY, Kind.WEAPON), 4),
            Style("money", "Money and robberies", "Banks, safes, fences and vehicles worth selling.", listOf(Kind.MISSION, Kind.ROBBERY, Kind.VEHICLE, Kind.PERSONAL), 4),
            Style("roam", "Free roam and chaos", "Activities, standout vehicles, weapons and easter eggs, with the story when you feel like it.", listOf(Kind.MISSION, Kind.ACTIVITY, Kind.VEHICLE, Kind.WEAPON, Kind.LOCAL), 4),
        )

        /** The goals a set of styles implies: everything any of them cares about. With none chosen, everything. */
        fun goalsFor(ids: List<String>): Set<String> =
            all.filter { it.id in ids }.flatMap { it.goals }.map { it.name }.toSet().ifEmpty { Kind.REGIONAL.map { it.name }.toSet() }

        /** The most generous suggestion count among the chosen styles; a few when none is chosen. */
        fun nearbyFor(ids: List<String>): Int = all.filter { it.id in ids }.maxOfOrNull { it.nearby } ?: 4
    }
}
