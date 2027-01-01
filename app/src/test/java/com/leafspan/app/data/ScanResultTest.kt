package com.leafspan.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ScanResultTest {

    @Test
    fun testConfidenceThresholdsForProblemLabels() {
        val labelId = "sili_leaf_curl"

        // 64% -> LowConfidence
        val res64 = createResultFromLabel(labelId, 64)
        assertEquals(ResultKind.LowConfidence, res64.kind)

        // 65% -> Possible
        val res65 = createResultFromLabel(labelId, 65)
        assertEquals(ResultKind.Possible, res65.kind)

        // 74% -> Possible
        val res74 = createResultFromLabel(labelId, 74)
        assertEquals(ResultKind.Possible, res74.kind)

        // 75% -> EarlyWarning
        val res75 = createResultFromLabel(labelId, 75)
        assertEquals(ResultKind.EarlyWarning, res75.kind)
    }

    @Test
    fun testConfidenceThresholdsForHealthyLabels() {
        val labelId = "sili_healthy"

        // 64% -> LowConfidence
        val res64 = createResultFromLabel(labelId, 64)
        assertEquals(ResultKind.LowConfidence, res64.kind)

        // 65% -> Healthy
        val res65 = createResultFromLabel(labelId, 65)
        assertEquals(ResultKind.Healthy, res65.kind)

        // 75% -> Healthy
        val res75 = createResultFromLabel(labelId, 75)
        assertEquals(ResultKind.Healthy, res75.kind)
    }

    @Test
    fun testNotALeafAtAnyConfidence() {
        val confidences = listOf(0, 10, 64, 65, 74, 75, 99, 100)
        for (c in confidences) {
            val res = createResultFromLabel("not_a_leaf", c)
            assertEquals("Expected NotALeaf at $c% confidence", ResultKind.NotALeaf, res.kind)
            assertEquals("No leaf detected", res.label)
        }
    }

    @Test
    fun testExtractTopCandidatesExcludesNotALeafAndRanksCorrectly() {
        val labels = listOf(
            "not_a_leaf",
            "sili_leaf_curl",
            "kamatis_early_blight",
            "ampalaya_healthy",
            "talong_wilt",
        )
        val scores = floatArrayOf(
            0.90f, // not_a_leaf (should be excluded)
            0.48f, // sili_leaf_curl -> #1 candidate
            0.30f, // kamatis_early_blight -> #2 candidate
            0.15f, // ampalaya_healthy -> #3 candidate
            0.05f, // talong_wilt -> excluded by topK=3
        )

        val candidates = extractTopCandidates(scores, labels, library = null, topK = 3)
        assertEquals(3, candidates.size)

        // Candidate 1: sili_leaf_curl
        assertEquals("sili_leaf_curl", candidates[0].labelId)
        assertEquals(48, candidates[0].confidencePercent)
        assertFalse(candidates[0].isHealthy)

        // Candidate 2: kamatis_early_blight
        assertEquals("kamatis_early_blight", candidates[1].labelId)
        assertEquals(30, candidates[1].confidencePercent)
        assertFalse(candidates[1].isHealthy)

        // Candidate 3: ampalaya_healthy
        assertEquals("ampalaya_healthy", candidates[2].labelId)
        assertEquals("Ampalaya", candidates[2].plant)
        assertEquals("Healthy", candidates[2].label)
        assertEquals(15, candidates[2].confidencePercent)
        assertTrue(candidates[2].isHealthy)
    }

    @Test
    fun testAll28ProblemLabelsHaveLibraryEntries() {
        val assetsDir = File("src/main/assets")
        val labelsFile = File(assetsDir, "labels.txt")
        val libraryFile = File(assetsDir, "disease_library.json")

        assertTrue("labels.txt must exist", labelsFile.exists())
        assertTrue("disease_library.json must exist", libraryFile.exists())

        val labels = labelsFile.readLines().map { it.trim() }.filter { it.isNotEmpty() }
        assertEquals("labels.txt must contain 37 labels", 37, labels.size)

        val jsonText = libraryFile.readText()
        val idRegex = """"id"\s*:\s*"([^"]+)"""".toRegex()
        val libraryIds = idRegex.findAll(jsonText).map { it.groupValues[1] }.toSet()

        assertEquals("disease_library.json must contain 28 problem entries", 28, libraryIds.size)

        val healthyLabels = labels.filter { it.endsWith("_healthy") }
        val nonLeafLabels = labels.filter { it == "not_a_leaf" }
        val problemLabels = labels.filter { !it.endsWith("_healthy") && it != "not_a_leaf" }

        assertEquals(8, healthyLabels.size)
        assertEquals(1, nonLeafLabels.size)
        assertEquals(28, problemLabels.size)

        for (problemId in problemLabels) {
            assertTrue("Missing library entry for problem label: $problemId", libraryIds.contains(problemId))
        }
    }

    @Test
    fun testSelectPredictionNoSelection() {
        val scores = floatArrayOf(0.1f, 0.8f, 0.1f)
        val labels = listOf("not_a_leaf", "guava_healthy", "guava_black_rot")
        val selection = selectPrediction(scores, labels, null)
        assertEquals("guava_healthy", selection.labelId)
        assertEquals(80, selection.percent)
    }

    @Test
    fun testSelectPredictionWithSelectionRestrictsTopCandidates() {
        val scores = floatArrayOf(0.1f, 0.2f, 0.6f, 0.1f)
        val labels = listOf("not_a_leaf", "guava_healthy", "guava_black_rot", "sili_healthy")
        val selection = selectPrediction(scores, labels, "guava")
        assertEquals("guava_black_rot", selection.labelId)
        assertEquals(60, selection.percent)
        // Candidates should not contain sili_healthy or not_a_leaf
        for (candidate in selection.topCandidates) {
            assertTrue(candidate.labelId.startsWith("guava_"))
        }
    }

    @Test
    fun testSelectPredictionNotALeafWinning() {
        val scores = floatArrayOf(0.7f, 0.2f, 0.1f)
        val labels = listOf("not_a_leaf", "guava_healthy", "guava_black_rot")
        val selection = selectPrediction(scores, labels, "guava")
        assertEquals("not_a_leaf", selection.labelId)
        assertEquals(70, selection.percent)
    }

    @Test
    fun testSelectPredictionLowScoresSelectedPlant() {
        val scores = floatArrayOf(0.1f, 0.05f, 0.05f, 0.8f) // not_a_leaf (0.1), guava_healthy (0.05), guava_black_rot (0.05), sili_healthy (0.8)
        val labels = listOf("not_a_leaf", "guava_healthy", "guava_black_rot", "sili_healthy")
        val selection = selectPrediction(scores, labels, "guava", null)
        assertTrue("Expected guava label, got ${selection.labelId}", selection.labelId.startsWith("guava_"))
        assertEquals(5, selection.percent)
        val result = createResultFromLabel(selection.labelId, selection.percent, null, selection.topCandidates)
        assertEquals(ResultKind.LowConfidence, result.kind)
        // Top 3 should stay limited to guava
        for (candidate in selection.topCandidates) {
            assertTrue(candidate.labelId.startsWith("guava_"))
        }
    }
}
