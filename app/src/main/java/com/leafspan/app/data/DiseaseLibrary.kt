package com.leafspan.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** One disease entry from assets/disease_library.json. */
data class DiseaseInfo(
    val id: String,
    val plant: String,
    val plantAliases: List<String>,
    val name: String,
    val aliases: List<String>,
    val severity: String,
    val summary: String,
    val symptoms: List<String>,
    val advice: List<String>,
)

/** The offline disease library: details and care advice for each disease the app knows. */
class DiseaseLibrary(val items: List<DiseaseInfo>) {

    fun byId(id: String): DiseaseInfo? = items.firstOrNull { it.id == id }

    /** Finds the library entry that matches a scan result, or null (healthy, unknown disease). */
    fun find(result: ScanResult): DiseaseInfo? {
        if (result.isHealthy) return null
        val plant = norm(result.plant)
        val label = norm(result.label)
        if (label.isEmpty()) return null
        return items.firstOrNull { info ->
            val plants = (listOf(info.plant) + info.plantAliases).map(::norm)
            val names = (listOf(info.name) + info.aliases).map(::norm)
            (plant == "plant" || plant in plants) &&
                names.any { label.contains(it) || it.contains(label) }
        }
    }

    companion object {
        const val FILE = "disease_library.json"

        fun load(context: Context): DiseaseLibrary {
            val text = context.assets.open(FILE).bufferedReader().use { it.readText() }
            val array = JSONObject(text).getJSONArray("diseases")
            return DiseaseLibrary(List(array.length()) { parse(array.getJSONObject(it)) })
        }

        fun empty() = DiseaseLibrary(emptyList())

        private fun parse(o: JSONObject) = DiseaseInfo(
            id = o.getString("id"),
            plant = o.getString("plant"),
            plantAliases = strings(o.optJSONArray("plantAliases")),
            name = o.getString("name"),
            aliases = strings(o.optJSONArray("aliases")),
            severity = o.optString("severity", "Moderate"),
            summary = o.optString("summary"),
            symptoms = strings(o.optJSONArray("symptoms")),
            advice = strings(o.optJSONArray("advice")),
        )

        private fun strings(a: JSONArray?): List<String> =
            if (a == null) emptyList() else List(a.length()) { a.getString(it) }

        private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
    }
}
