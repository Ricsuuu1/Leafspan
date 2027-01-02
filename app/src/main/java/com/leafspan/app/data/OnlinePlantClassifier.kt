package com.leafspan.app.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OnlinePlantClassifier(
    private val context: Context,
    private val offlineClassifier: LeafClassifier,
    private val library: DiseaseLibrary? = null,
) {
    private val generativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.2f
            },
            systemInstruction = content {
                text("You are an expert plant pathologist and agronomist. Analyze the provided plant leaf image. " +
                        "First, determine if the image is a valid plant leaf. If it is NOT a plant leaf, set NotALeaf to true. " +
                        "If a plant type hint is provided by the user, take it as a hint, but objectively determine if the photo matches the hint or is a different plant. " +
                        "CRITICAL CONSTRAINT: Never invent or recommend specific chemical pesticide or fertilizer dosages/amounts. Provide organic, cultural, or general management practices only. " +
                        "Respond in the exact format:\n" +
                        "Plant: [Plant Name or Unknown]\n" +
                        "Condition: [Disease Name or Healthy or Not a leaf]\n" +
                        "Healthy: [true/false]\n" +
                        "NotALeaf: [true/false]\n" +
                        "Unsure: [true/false]\n" +
                        "Treatment: [Management recommendations without chemical doses]")
            }
        )
    }

    suspend fun classify(input: Bitmap, selectedPlant: String?): ScanResult = withContext(Dispatchers.IO) {
        try {
            val hintText = if (!selectedPlant.isNullOrBlank()) {
                "User selected plant hint: $selectedPlant. Please verify if the image matches this plant."
            } else {
                "No plant hint provided."
            }

            val response = generativeModel.generateContent(
                content {
                    image(input)
                    text("Analyze this leaf image. $hintText")
                }
            )

            val text = response.text ?: throw IllegalStateException("Empty response from Gemini")
            parseGeminiResponse(text, library)
        } catch (e: CancellationException) {
            throw e // the scan was cancelled, so don't fall back
        } catch (e: Exception) {
            val errorMessage = e.localizedMessage ?: e.message ?: "Unknown error"
            Log.e("Leafspan", "Online classification failed, falling back to offline: $errorMessage", e)

            val offlineResult = offlineClassifier.classify(prepareForModel(input))
            offlineResult.copy(
                dataSource = DataSource.Offline,
                dataSourceLabel = "Offline result, less reliable",
                fallbackReason = "Fell back to offline model because online AI request failed: $errorMessage"
            )
        }
    }

    private fun parseGeminiResponse(text: String, library: DiseaseLibrary?): ScanResult {
        var plant = "Unknown Plant"
        var condition = "Unknown Condition"
        var isHealthy = false
        var isNotALeaf = false
        var isUnsure = false
        var treatment = "Monitor plant health and provide proper care."

        text.lineSequence().forEach { raw ->
            val line = raw.replace("*", "").trim() // Gemini sometimes adds bold marks
            when {
                line.startsWith("Plant:", ignoreCase = true) -> plant = line.substringAfter(':').trim()
                line.startsWith("Condition:", ignoreCase = true) -> condition = line.substringAfter(':').trim()
                line.startsWith("Healthy:", ignoreCase = true) -> isHealthy = line.substringAfter(':').trim().toBoolean()
                line.startsWith("NotALeaf:", ignoreCase = true) -> isNotALeaf = line.substringAfter(':').trim().toBoolean()
                line.startsWith("Unsure:", ignoreCase = true) -> isUnsure = line.substringAfter(':').trim().toBoolean()
                line.startsWith("Treatment:", ignoreCase = true) -> treatment = line.substringAfter(':').trim()
            }
        }

        if (isNotALeaf || condition.contains("not a leaf", ignoreCase = true)) {
            return ScanResult(
                labelId = "not_a_leaf",
                plant = "Unknown plant",
                label = "No leaf detected",
                confidencePercent = 0,
                severity = "None",
                isHealthy = false,
                dataSource = DataSource.Online,
                dataSourceLabel = "Online AI result, may be wrong",
                isUnsure = false,
            )
        }

        val labelId = condition.lowercase().replace(' ', '_')
        // Match the plant as well, because several plants share disease names such as "Leaf Spot"
        val entry = library?.items?.firstOrNull { info ->
            (listOf(info.plant) + info.plantAliases).any { it.equals(plant, ignoreCase = true) } &&
                    (listOf(info.name) + info.aliases).any { it.equals(condition, ignoreCase = true) }
        }

        return ScanResult(
            labelId = entry?.id ?: labelId,
            plant = plant,
            label = condition,
            confidencePercent = 0, // Never show -1%
            severity = entry?.severity ?: if (isHealthy) "None" else "Moderate",
            isHealthy = isHealthy,
            dataSource = DataSource.Online,
            dataSourceLabel = "Online AI result, may be wrong",
            isUnsure = isUnsure,
            onlineDescription = treatment,
        )
    }
}