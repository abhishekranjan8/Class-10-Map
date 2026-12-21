package com.example.data

import android.content.Context
import org.json.JSONArray

object MapDataLoader {
    const val MAP_ASPECT_RATIO: Float = 1600f / 1886f

    @Volatile
    private var cachedPoints: List<MapPoint>? = null

    fun loadPoints(context: Context): List<MapPoint> {
        cachedPoints?.let { return it }
        val jsonText = context.assets.open("map_data.json").bufferedReader().use { it.readText() }
        val array = JSONArray(jsonText)
        val result = ArrayList<MapPoint>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            result.add(
                MapPoint(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    subject = obj.getString("subject"),
                    chapter = obj.getString("chapter"),
                    subGroup = obj.getString("subGroup"),
                    state = obj.getString("state"),
                    x = obj.getDouble("x").toFloat(),
                    y = obj.getDouble("y").toFloat(),
                    taskType = obj.optString("taskType", "Locate & Label"),
                    note = obj.optString("note", "")
                )
            )
        }
        cachedPoints = result
        return result
    }
}
