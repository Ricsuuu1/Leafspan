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

    /** Finds the library entry by exact label ID matching. Returns null for healthy or not_a_leaf. */
    fun find(labelId: String): DiseaseInfo? = byId(labelId)

    fun findByDiseaseName(name: String): DiseaseInfo? =
        items.firstOrNull { it.name.equals(name, ignoreCase = true) }

    companion object {
        const val FILE = "disease_library.json"

        fun load(context: Context): DiseaseLibrary {
            val text = try {
                context.assets.open(FILE).bufferedReader().use { it.readText() }
            } catch (e: Exception) {
                throw IllegalStateException("Failed to read $FILE from assets", e)
            }
            val array = try {
                JSONObject(text).getJSONArray("diseases")
            } catch (e: Exception) {
                throw IllegalStateException("Failed to parse $FILE JSON array", e)
            }
            val list = List(array.length()) { parse(array.getJSONObject(it)) }
            check(list.isNotEmpty()) { "$FILE contains no disease entries" }
            return DiseaseLibrary(list)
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
    }
}
