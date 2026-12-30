package com.leafspan.app.data

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Legacy HSV color filter. Bypassed in favor of model-native not_a_leaf class.
 */
object LeafCheck {
    private const val MIN_LEAF_SHARE = 0.10f

    fun looksLikeLeaf(photo: Bitmap): Boolean {
        val size = 64
        val small = Bitmap.createScaledBitmap(photo, size, size, true)
        val pixels = IntArray(size * size)
        small.getPixels(pixels, 0, size, 0, 0, size, size)

        val hsv = FloatArray(3)
        var leafLike = 0
        for (p in pixels) {
            Color.colorToHSV(p, hsv)
            val hue = hsv[0]
            if (hue in 45f..170f && hsv[1] > 0.18f && hsv[2] > 0.12f) leafLike++
        }
        return leafLike.toFloat() / pixels.size >= MIN_LEAF_SHARE
    }
}

/** Runs the model, then rejects an answer for a different plant than the one the user picked. */
class GuardedLeafClassifier(private val inner: LeafClassifier) : LeafClassifier {
    override fun classify(input: Bitmap): ScanResult {
        val result = inner.classify(input)
        val chosen = PlantChoice.selected ?: return result
        if (result.labelId == "not_a_leaf" || result.labelId.substringBefore('_') == chosen) return result

        // Confidence 0 makes the result screen show "Not sure, retake the photo"
        return ScanResult(
            labelId = "wrong_plant",
            plant = "Unknown plant",
            label = "Not sure",
            confidencePercent = 0,
            severity = "None",
            isHealthy = false,
            // Still list what the model saw, so a blocked answer can be understood
            topCandidates = result.topCandidates,
        )
    }
}