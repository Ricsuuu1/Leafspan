package com.leafspan.app.data

/** What the result screen should show for a scan. */
enum class ResultKind { EarlyWarning, Possible, Healthy, LowConfidence, NotALeaf }

data class ScanResult(
    val labelId: String,
    val plant: String,
    val label: String,
    val confidencePercent: Int,
    val severity: String,
    val isHealthy: Boolean = false,
) {
    /** Result classification logic:
     *  - not_a_leaf is NotALeaf regardless of confidence
     *  - confidence < 65% is LowConfidence
     *  - isHealthy & confidence >= 65% is Healthy
     *  - problem label & 65-74% is Possible
     *  - problem label & 75%+ is EarlyWarning
     */
    val kind: ResultKind
        get() = when {
            labelId == "not_a_leaf" -> ResultKind.NotALeaf
            confidencePercent < 65 -> ResultKind.LowConfidence
            isHealthy -> ResultKind.Healthy
            confidencePercent < 75 -> ResultKind.Possible
            else -> ResultKind.EarlyWarning
        }
}

/** Helper function to create fixed ScanResult objects for healthy labels and non-leaf labels. */
fun createResultFromLabel(
    labelId: String,
    percent: Int,
    libraryEntry: DiseaseInfo? = null,
): ScanResult {
    if (labelId == "not_a_leaf") {
        return ScanResult(
            labelId = "not_a_leaf",
            plant = "Unknown plant",
            label = "No leaf detected",
            confidencePercent = percent,
            severity = "None",
            isHealthy = false,
        )
    }

    if (libraryEntry != null) {
        return ScanResult(
            labelId = labelId,
            plant = libraryEntry.plant,
            label = libraryEntry.name,
            confidencePercent = percent,
            severity = libraryEntry.severity,
            isHealthy = false,
        )
    }

    val healthyPlantName = when (labelId) {
        "ampalaya_healthy" -> "Ampalaya"
        "guava_healthy" -> "Guava"
        "kamatis_healthy" -> "Tomato (Kamatis)"
        "malunggay_healthy" -> "Moringa (Malunggay)"
        "okra_healthy" -> "Okra"
        "sili_healthy" -> "Chili (Sili)"
        "sitaw_healthy" -> "Yardlong Bean (Sitaw)"
        "talong_healthy" -> "Eggplant (Talong)"
        else -> "Plant"
    }

    val isHealthy = labelId.endsWith("_healthy")
    return ScanResult(
        labelId = labelId,
        plant = healthyPlantName,
        label = if (isHealthy) "Healthy" else labelId,
        confidencePercent = percent,
        severity = if (isHealthy) "None" else "Moderate",
        isHealthy = isHealthy,
    )
}
