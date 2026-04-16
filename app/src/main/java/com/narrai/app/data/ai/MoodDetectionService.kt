package com.narrai.app.data.ai

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class MoodDetectionService {

    private val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)

    suspend fun detectMood(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        return@withContext try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val labels = labeler.process(image).await()

            var detectedMood: String? = null

            for (label in labels) {
                val text = label.text.lowercase()
                val confidence = label.confidence

                if (confidence > 0.7f) {
                    detectedMood = mapLabelToMood(text)
                    if (detectedMood != null) break
                }
            }

            labeler.close()
            detectedMood

        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // New text-based mood inference
    fun detectMoodFromText(text: String): String? {
        val lowerText = text.lowercase()
        return when {
            Regex("\\b(happy|joy|excited|great|wonderful|best|smile|yay|glad|amazing|love this)\\b").containsMatchIn(lowerText) -> "Happy"
            Regex("\\b(sad|cry|depressed|heartbroken|tears|unhappy|down|grief|upset)\\b").containsMatchIn(lowerText) -> "Sad"
            Regex("\\b(angry|mad|furious|rage|annoyed|frustrated|hate|pissed)\\b").containsMatchIn(lowerText) -> "Angry"
            Regex("\\b(calm|peace|relaxing|chill|breeze|quiet|serene|soothing)\\b").containsMatchIn(lowerText) -> "Calm"
            Regex("\\b(love|romantic|sweet|darling|heart|kiss|affection|adore)\\b").containsMatchIn(lowerText) -> "Love"
            Regex("\\b(anxious|nervous|scared|worried|fear|panic|dread|stress)\\b").containsMatchIn(lowerText) -> "Anxious"
            Regex("\\b(tired|sleepy|exhausted|drained|fatigue|yawn|rest|bed)\\b").containsMatchIn(lowerText) -> "Tired"
            else -> null
        }
    }

    private fun mapLabelToMood(text: String): String? {
        return when {
            text in listOf("smile", "happy", "joy", "celebration", "party", "fun") -> "Happy"
            text in listOf("cry", "sad", "tear", "sorrow", "depression") -> "Sad"
            text in listOf("angry", "mad", "frustrated", "rage") -> "Angry"
            text in listOf("calm", "peaceful", "nature", "relax", "meditation", "beach") -> "Calm"
            text in listOf("love", "romance", "heart", "couple", "wedding", "kiss") -> "Love"
            text in listOf("worried", "scared", "fear", "dark", "storm", "danger") -> "Anxious"
            text in listOf("sleep", "tired", "bed", "night", "rest") -> "Tired"
            else -> null
        }
    }
}