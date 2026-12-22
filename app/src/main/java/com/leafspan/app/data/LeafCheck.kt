package com.leafspan.app.data

import android.graphics.Bitmap
import android.graphics.Color

/**
 * A quick check before the model runs: does the photo contain any leaf-like colour?
 *
 * The model has no "not a leaf" class, so on its own it guesses a disease for any photo
 * (a screen, a wall, a hand). This check turns away photos with almost no green or
 * yellow-green, which is where leaves show up. It cannot tell a leaf from other green
 * objects, so the model still needs a "not_supported" class for the full fix.
 */
object LeafCheck {
    /** Share of pixels that must look like leaf colour. */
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
            // Yellow-green through green, with enough colour and brightness to not be grey/black
            if (hue in 45f..170f && hsv[1] > 0.18f && hsv[2] > 0.12f) leafLike++
        }
        return leafLike.toFloat() / pixels.size >= MIN_LEAF_SHARE
    }
}

/** Runs [LeafCheck] first and only asks the model when the photo could contain a leaf. */
class GuardedLeafClassifier(private val inner: LeafClassifier) : LeafClassifier {
    override fun classify(input: Bitmap): ScanResult =
        if (LeafCheck.looksLikeLeaf(input)) {
            inner.classify(input)
        } else {
            ScanResult(
                plant = "Unknown plant",
                label = "No leaf detected",
                confidencePercent = 0,
                severity = "None",
            )
        }
}
