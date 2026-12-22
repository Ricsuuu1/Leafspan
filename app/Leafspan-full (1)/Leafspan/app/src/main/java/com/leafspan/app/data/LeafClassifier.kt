package com.leafspan.app.data

import android.graphics.Bitmap

/**
 * The one place the AI model plugs in.
 *
 * The UI only calls [classify]. When the teammate's .tflite model is ready, write a
 * TfliteLeafClassifier that implements this interface and swap it in LeafspanApp.kt.
 * No screen needs to change.
 */
interface LeafClassifier {
    /** [input] is already cropped to a square and resized to 224x224. */
    fun classify(input: Bitmap): ScanResult
}

/** Returns a fixed sample result so the screens can be built and tested without a model. */
class SampleClassifier : LeafClassifier {
    override fun classify(input: Bitmap): ScanResult = SampleRecentScan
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
