package com.leafspan.app.data

/** What the result screen should show for a scan. */
enum class ResultKind { EarlyWarning, Possible, Healthy, LowConfidence, NotALeaf }

enum class DataSource { Online, Offline }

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
    val dataSource: DataSource = DataSource.Offline,
    val dataSourceLabel: String = "Offline result, less reliable",
    val isUnsure: Boolean = false,
    val onlineDescription: String? = null,
    val fallbackReason: String? = null,
) {
    /** Result classification logic:
     *  - not_a_leaf is NotALeaf regardless of confidence
     *  - isUnsure is LowConfidence
     *  - confidence < 65% is LowConfidence
     *  - isHealthy & confidence >= 65% is Healthy
     *  - problem label & 65-74% is Possible
     *  - problem label & 75%+ is EarlyWarning
     */
    val kind: ResultKind
        get() = when {
            labelId == "not_a_leaf" -> ResultKind.NotALeaf
            isUnsure -> ResultKind.LowConfidence
            dataSource == DataSource.Online -> if (isHealthy) ResultKind.Healthy else ResultKind.Possible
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

data class PredictionSelection(
    val labelId: String,
    val percent: Int,
    val topCandidates: List<CandidateMatch>,
)

/** Pure function to select prediction result adhering to plant picker rules. */
fun selectPrediction(
    scores: FloatArray,
    labels: List<String>,
    selectedPlant: String?,
    library: DiseaseLibrary? = null,
): PredictionSelection {
    if (scores.isEmpty() || labels.isEmpty() || scores.size != labels.size) {
        return PredictionSelection("not_a_leaf", 0, emptyList())
    }

    val overallBest = scores.indices.maxByOrNull { scores[it] } ?: 0
    val isNotALeafOverallBest = labels.getOrNull(overallBest) == "not_a_leaf"

    val rawLabelId: String
    val top3Scores: FloatArray
    val top3Labels: List<String>

    if (selectedPlant == null) {
        rawLabelId = labels[overallBest]
        top3Scores = scores
        top3Labels = labels
    } else {
        val plantIndices = labels.indices.filter { labels[it].substringBefore('_') == selectedPlant }
        val bestPlantIndex = plantIndices.maxByOrNull { scores[it] } ?: plantIndices.firstOrNull() ?: overallBest

        rawLabelId = if (isNotALeafOverallBest) {
            "not_a_leaf"
        } else {
            labels[bestPlantIndex]
        }

        top3Scores = if (plantIndices.isNotEmpty()) FloatArray(plantIndices.size) { scores[plantIndices[it]] } else scores
        top3Labels = if (plantIndices.isNotEmpty()) plantIndices.map { labels[it] } else labels
    }

    val rawIndex = labels.indexOf(rawLabelId)
    val exactPercent = if (rawIndex >= 0) (scores[rawIndex] * 100f).toInt().coerceIn(0, 100) else 0

    val candidates = extractTopCandidates(top3Scores, top3Labels, library, topK = 3)

    return PredictionSelection(
        labelId = rawLabelId,
        percent = exactPercent,
        topCandidates = candidates,
    )
}
