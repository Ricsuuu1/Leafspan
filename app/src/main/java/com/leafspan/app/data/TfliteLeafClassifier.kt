package com.leafspan.app.data

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Runs assets/plant.tflite on the phone using assets/labels.txt.
 *
 * Input: float32 tensor [1, 224, 224, 3], RGB values 0-255.
 * Output: 37 softmax scores in the exact order of labels.txt.
 */
class TfliteLeafClassifier(
    context: Context,
    private val library: DiseaseLibrary? = null,
) : LeafClassifier {

    private val labels: List<String> = try {
        context.assets.open(LABELS_FILE)
            .bufferedReader().readLines().map { it.trim() }.filter { it.isNotEmpty() }
    } catch (e: Exception) {
        throw IllegalStateException("Failed to read $LABELS_FILE from assets", e)
    }

    private val interpreter: Interpreter

    init {
        check(labels.size == EXPECTED_LABEL_COUNT) {
            "labels.txt must contain exactly $EXPECTED_LABEL_COUNT entries, but found ${labels.size}"
        }

        val bytes = try {
            context.assets.open(MODEL_FILE).use { it.readBytes() }
        } catch (e: Exception) {
            throw IllegalStateException("Failed to read $MODEL_FILE from assets", e)
        }

        val model = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        model.put(bytes)
        model.rewind()
        interpreter = Interpreter(model)

        val outputClasses = interpreter.getOutputTensor(0).shape()[1]
        check(outputClasses == EXPECTED_LABEL_COUNT) {
            "Model output class count ($outputClasses) does not match expected $EXPECTED_LABEL_COUNT"
        }
    }

    override fun classify(input: Bitmap): ScanResult {
        val size = MODEL_INPUT_SIZE
        val pixels = IntArray(size * size)
        Bitmap.createScaledBitmap(input, size, size, true).getPixels(pixels, 0, size, 0, 0, size, size)

        // Average the photo and its mirror image, which steadies borderline answers
        val normal = run(pixels, mirror = false)
        val mirrored = run(pixels, mirror = true)
        var scores = FloatArray(EXPECTED_LABEL_COUNT) { (normal[it] + mirrored[it]) / 2f }
        var names = labels

        // If the user picked a plant and the model mostly agrees, compare only that plant's classes
        val chosen = PlantChoice.selected
        val overallBest = scores.indices.maxByOrNull { scores[it] } ?: 0
        if (chosen != null && labels[overallBest] != "not_a_leaf") {
            val own = labels.indices.filter { labels[it].substringBefore('_') == chosen }
            var total = 0f
            for (i in own) total += scores[i]
            if (total >= MIN_PLANT_SHARE) {
                val all = scores
                scores = FloatArray(own.size) { all[own[it]] / total }
                names = own.map { labels[it] }
            }
        }

        val best = scores.indices.maxByOrNull { scores[it] } ?: 0
        val percent = (scores[best] * 100f).toInt().coerceIn(0, 100)
        val rawLabelId = names[best]

        val candidates = extractTopCandidates(scores, names, library, topK = 3)
        val entry = library?.find(rawLabelId)
        return createResultFromLabel(rawLabelId, percent, entry, topCandidates = candidates)
    }

    /** Runs the model once. [mirror] flips the picture left to right. */
    private fun run(pixels: IntArray, mirror: Boolean): FloatArray {
        val size = MODEL_INPUT_SIZE
        val buffer = ByteBuffer.allocateDirect(size * size * 3 * 4).order(ByteOrder.nativeOrder())
        for (y in 0 until size) {
            for (x in 0 until size) {
                val p = pixels[y * size + if (mirror) size - 1 - x else x]
                buffer.putFloat(((p shr 16) and 0xFF).toFloat()) // R (0-255)
                buffer.putFloat(((p shr 8) and 0xFF).toFloat())  // G (0-255)
                buffer.putFloat((p and 0xFF).toFloat())          // B (0-255)
            }
        }
        buffer.rewind()

        val output = Array(1) { FloatArray(EXPECTED_LABEL_COUNT) }
        interpreter.run(buffer, output)
        return output[0]
    }

    companion object {
        const val MODEL_FILE = "plant.tflite"
        const val LABELS_FILE = "labels.txt"
        const val EXPECTED_LABEL_COUNT = 37
        /** How much of the model's score must be on the picked plant before narrowing to it. */
        const val MIN_PLANT_SHARE = 0.6f
    }
}