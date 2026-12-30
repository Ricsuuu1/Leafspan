package com.leafspan.app

import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.leafspan.app.data.DiseaseLibrary
import com.leafspan.app.data.TfliteLeafClassifier
import com.leafspan.app.data.prepareForModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LeafspanClassifierInstrumentedTest {

    @Test
    fun testRealModelAndLibraryOnTestPhotos() {
        val testContext = InstrumentationRegistry.getInstrumentation().context
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext

        // Read model, labels and library with targetContext
        val library = DiseaseLibrary.load(targetContext)
        assertNotNull("DiseaseLibrary must load from targetContext", library)
        assertTrue("DiseaseLibrary must contain 28 problem entries", library.items.size == 28)

        val classifier = TfliteLeafClassifier(targetContext, library)

        // Read test photos with instrumentation context
        val photoFiles = try {
            testContext.assets.list("test_photos")?.filter {
                (it.endsWith(".jpg", ignoreCase = true) || it.endsWith(".png", ignoreCase = true) || it.endsWith(".jpeg", ignoreCase = true)) && !it.startsWith(".")
            } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        if (photoFiles.isEmpty()) {
            println("REPORT: No test photos found in app/src/androidTest/assets/test_photos/. Ready for user to add test images.")
            return
        }

        println("REPORT: Found ${photoFiles.size} test photo(s) in test_photos/")

        var passedCount = 0
        for (filename in photoFiles) {
            val expectedLabel = if (filename.contains("__")) {
                filename.substringBefore("__")
            } else {
                filename.substringBefore(".")
            }

            val bitmap = testContext.assets.open("test_photos/$filename").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
            assertNotNull("Failed to decode image from test_photos/$filename", bitmap)

            val input = prepareForModel(bitmap)
            val result = classifier.classify(input)

            println(
                "REPORT | Photo: $filename | Expected: $expectedLabel | Predicted: ${result.labelId} | Confidence: ${result.confidencePercent}% | Kind: ${result.kind} | Plant: ${result.plant} | Condition: ${result.label}",
            )

            if (result.labelId == expectedLabel) {
                passedCount++
            }
        }

        println("REPORT: Classified $passedCount / ${photoFiles.size} photos correctly.")
        assertEquals("All test photos should match expected label", photoFiles.size, passedCount)
    }
}
