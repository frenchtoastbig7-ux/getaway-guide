package com.sovereignedge.pocketguide.data

import org.json.JSONObject

/**
 * Advice on a guide page that only applies to some builds. The pack stores it per page as a small JSON object keyed
 * by "quiet", "loud", "strength", "cardio" and "focus"; a player is shown the pieces that match what they chose when
 * setting up the playthrough, so two players reading the same mission get different guidance.
 */
object BuildAdvice {
    /** One piece of advice as shown: who or what it is for, and what to do. [step] is the objective it names, or 0. */
    data class Tip(val key: String, val label: String, val text: String, val step: Int)

    private val STEP = Regex("""\bstep (\d{1,2})\b""", RegexOption.IGNORE_CASE)

    fun parse(json: String): Map<String, String> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val o = JSONObject(json)
            o.keys().asSequence().associateWith { o.optString(it) }.filterValues { it.isNotBlank() }
        }.getOrDefault(emptyMap())
    }

    /**
     * The advice on a page that matches [setup], in the order the player would care about: the Criminal Profile
     * they are steering toward first, then their stats in the priority they gave.
     */
    fun forSetup(json: String, setup: Setup): List<Tip> {
        val all = parse(json)
        if (all.isEmpty()) return emptyList()
        val tips = mutableListOf<Tip>()
        for (profile in Setup.PROFILES) {
            val who = listOfNotNull("Jason".takeIf { setup.jason == profile }, "Lucia".takeIf { setup.lucia == profile })
            val text = all[profile]
            if (who.isNotEmpty() && text != null) tips += Tip(profile, "${profile.replaceFirstChar(Char::uppercase)}: ${who.joinToString(" and ")}", text, stepOf(text))
        }
        for (stat in setup.stats) all[stat]?.let { tips += Tip(stat, stat.replaceFirstChar(Char::uppercase), it, stepOf(it)) }
        return tips
    }

    /** Whether a page has anything to say to this build; used to put such pages first among suggestions. */
    fun matches(json: String, setup: Setup): Boolean = forSetup(json, setup).isNotEmpty()

    private fun stepOf(text: String) = STEP.find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
}
