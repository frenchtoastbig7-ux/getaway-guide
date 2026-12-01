package com.sovereignedge.pocketguide.data

import org.json.JSONObject

/**
 * A small schematic drawn beside a walkthrough: the places the steps happen, and the route through them. It is a
 * sketch pieced together from written guides, not a survey: positions are relative, nothing is to scale.
 * Coordinates are on a grid [WIDTH] wide and [HEIGHT] tall with the origin at the top left.
 */
data class MiniMap(val areas: List<Area>, val points: List<Point>, val legend: List<Pair<String, String>>, val note: String) {
    /** A labelled shape: a building, a stretch of water, a road, a fenced zone, a danger or a pickup spot. */
    data class Area(val label: String, val kind: String, val x: Float, val y: Float, val w: Float, val h: Float)

    /** A stop on the route. [steps] are the walkthrough's objective numbers that happen here. */
    data class Point(val steps: List<Int>, val x: Float, val y: Float, val label: String)

    companion object {
        const val WIDTH = 100f
        const val HEIGHT = 70f
        val KINDS = listOf("building", "water", "road", "zone", "hazard", "pickup", "green")

        /** Null for an empty or malformed map: a page then simply shows no sketch. */
        fun parse(json: String): MiniMap? {
            if (json.isBlank()) return null
            return runCatching {
                val root = JSONObject(json)
                val areas = root.optJSONArray("areas")?.let { array ->
                    (0 until array.length()).map { i ->
                        val a = array.getJSONObject(i)
                        Area(a.optString("label"), a.optString("kind", "building"), a.getDouble("x").toFloat(), a.getDouble("y").toFloat(), a.getDouble("w").toFloat(), a.getDouble("h").toFloat())
                    }
                }.orEmpty()
                val points = root.getJSONArray("points").let { array ->
                    (0 until array.length()).map { i ->
                        val p = array.getJSONObject(i)
                        val steps = p.getJSONArray("steps").let { s -> (0 until s.length()).map { s.getInt(it) } }
                        Point(steps, p.getDouble("x").toFloat(), p.getDouble("y").toFloat(), p.optString("label"))
                    }
                }
                val legend = root.optJSONArray("legend")?.let { array ->
                    (0 until array.length()).map { i -> array.getJSONObject(i).let { it.optString("kind") to it.optString("label") } }
                }.orEmpty()
                MiniMap(areas, points, legend, root.optString("note")).takeIf { it.points.isNotEmpty() }
            }.getOrNull()
        }
    }
}
