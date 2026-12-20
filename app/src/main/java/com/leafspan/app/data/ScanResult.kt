package com.leafspan.app.data

/** What the result screen should show for a scan. */
enum class ResultKind { EarlyWarning, Possible, Unrecognized, Healthy }

data class ScanResult(
    val plant: String,
    val label: String,
    val confidencePercent: Int,
    val severity: String,
    val isHealthy: Boolean = false,
) {
    /** Confidence rules from the proposal: 75%+ confirmed, 65-74% possible, below 65% unrecognized. */
    val kind: ResultKind
        get() = when {
            confidencePercent < 65 -> ResultKind.Unrecognized
            confidencePercent < 75 -> ResultKind.Possible
            isHealthy -> ResultKind.Healthy
            else -> ResultKind.EarlyWarning
        }
}

/** Sample data for the UI. Replaced by real results once the model is connected. */
val SampleRecentScan = ScanResult(
    plant = "Tomato Leaf",
    label = "Early Blight",
    confidencePercent = 82,
    severity = "Moderate",
)
