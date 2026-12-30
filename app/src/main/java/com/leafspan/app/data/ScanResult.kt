package com.leafspan.app.data

/** What the result screen should show for a scan. */
enum class ResultKind { EarlyWarning, Possible, Healthy, LowConfidence, NotALeaf }

/** Candidate prediction match for unconfirmed results. */
data class CandidateMatch(
    val labelId: String,
    val plant: String,
    val label: String,
    val confidencePercent: Int,
    val isHealthy: Boolean = false,
)

data class ScanResult(
    val labelId: String,
    val plant: String,
    val label: String,
    val confidencePercent: Int,
    val severity: String,
    val isHealthy: Boolean = false,
    val topCandidates: List<CandidateMatch> = emptyList(),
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

/** Pure function to rank and extract top K candidate predictions excluding not_a_leaf. */
fun extractTopCandidates(
    scores: FloatArray,
    labels: List<String>,
    library: DiseaseLibrary? = null,
    topK: Int = 3,
): List<CandidateMatch> {
    if (scores.isEmpty() || labels.isEmpty() || scores.size != labels.size) return emptyList()

    val sortedIndices = scores.indices
        .filter { labels.getOrNull(it) != "not_a_leaf" }
        .sortedByDescending { scores[it] }
        .take(topK)

    return sortedIndices.map { index ->
        val labelId = labels[index]
        val percent = (scores[index] * 100f).toInt().coerceIn(0, 100)
        val entry = library?.find(labelId)
        val res = createResultFromLabel(labelId, percent, entry)
        CandidateMatch(
            labelId = labelId,
            plant = res.plant,
            label = res.label,
            confidencePercent = percent,
            isHealthy = res.isHealthy,
        )
    }
}

/** Helper function to create fixed ScanResult objects for healthy labels and non-leaf labels. */
fun createResultFromLabel(
    labelId: String,
    percent: Int,
    libraryEntry: DiseaseInfo? = null,
    topCandidates: List<CandidateMatch> = emptyList(),
): ScanResult {
    if (labelId == "not_a_leaf") {
        return ScanResult(
            labelId = "not_a_leaf",
            plant = "Unknown plant",
            label = "No leaf detected",
            confidencePercent = percent,
            severity = "None",
            isHealthy = false,
            topCandidates = topCandidates,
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
            topCandidates = topCandidates,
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
        topCandidates = topCandidates,
    )
}
