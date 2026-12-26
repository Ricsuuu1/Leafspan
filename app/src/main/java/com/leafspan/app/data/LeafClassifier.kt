package com.leafspan.app.data

import android.graphics.Bitmap

/**
 * The interface for on-device plant disease classification.
 */
interface LeafClassifier {
    /** [input] is already cropped to a square and resized to 224x224. */
    fun classify(input: Bitmap): ScanResult
}

const val MODEL_INPUT_SIZE = 224

/** Crops the centre square of the photo and resizes it to what the model expects. */
fun prepareForModel(source: Bitmap): Bitmap {
    val side = minOf(source.width, source.height)
    val x = (source.width - side) / 2
    val y = (source.height - side) / 2
    val square = Bitmap.createBitmap(source, x, y, side, side)
    return Bitmap.createScaledBitmap(square, MODEL_INPUT_SIZE, MODEL_INPUT_SIZE, true)
}
