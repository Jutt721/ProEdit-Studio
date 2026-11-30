package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiPhotoRepository"

data class SmartGradeResult(
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val enableBlur: Boolean,
    val rationale: String
)

enum class AiEffectStyle(
    val displayName: String,
    val description: String,
    val promptInstruction: String
) {
    CYBERPUNK_NEON(
        displayName = "Cyberpunk",
        description = "Electric violet & cyan neon lighting",
        promptInstruction = "Transform this photo with cinematic cyberpunk studio lighting, subtle electric purple and cyan neon rim lights, crisp contrast, while preserving the subject's identity and natural structure."
    ),
    CINEMATIC_FILM(
        displayName = "Cinema 35mm",
        description = "Rich anamorphic film grade",
        promptInstruction = "Apply a high-end 35mm cinematic film color grade with rich shadow depth, subtle warm highlights, cool shadows, and natural filmic dynamic range while keeping all subjects faithful."
    ),
    STUDIO_GLOW(
        displayName = "Studio Glow",
        description = "Soft editorial key light",
        promptInstruction = "Re-light this photo with soft, flattering editorial studio key lighting, refined skin/surface detail, balanced exposure, and clean tonal separation."
    ),
    OIL_PAINTING(
        displayName = "Fine Oil",
        description = "Expressive museum brushwork",
        promptInstruction = "Restyle this photo as a refined fine-art oil painting with expressive textured brushwork and rich pigment depth while keeping the composition and subject recognizable."
    ),
    ANIME_ART(
        displayName = "Anime Style",
        description = "Clean cel-shaded illustration",
        promptInstruction = "Transform this photo into a high-detail modern anime film illustration with clean linework, luminous cel shading, and vibrant atmospheric lighting."
    ),
    CARTOON_3D(
        displayName = "3D Cartoon",
        description = "Pixar-inspired 3D character render",
        promptInstruction = "Restyle this photo into a charming 3D animated film render with soft subsurface lighting, expressive stylized features, and rich cinematic depth while keeping the pose and identity."
    ),
    HISTORICAL_ROYAL(
        displayName = "Royal Portrait",
        description = "Classical museum royal painting",
        promptInstruction = "Transform this photo into a regal historical oil portrait inspired by ancient royal court paintings, warm dramatic chiaroscuro lighting, and refined period wardrobe details while preserving facial identity."
    )
}

interface AiPhotoRepository {
    suspend fun analyzeAutoGrade(input: Bitmap): SmartGradeResult
    suspend fun removeBackground(input: Bitmap): Bitmap
    suspend fun replaceBackground(input: Bitmap, sceneDescription: String): Bitmap
    suspend fun removeObject(input: Bitmap, targetDescription: String): Bitmap
    suspend fun enhancePhoto(input: Bitmap): Bitmap
    suspend fun applyEffect(input: Bitmap, style: AiEffectStyle): Bitmap
}

class FirebaseAiPhotoRepository : AiPhotoRepository {

    // Free-tier multimodal vision model (no Blaze billing required)
    private val autoGradeModel by lazy {
        val gradeSchema = Schema.obj(
            properties = mapOf(
                "brightness" to Schema.double(description = "Exposure brightness adjustment between -45.0 and +45.0"),
                "contrast" to Schema.double(description = "Contrast multiplier between 0.80 and 1.45"),
                "saturation" to Schema.double(description = "Color saturation multiplier between 0.65 and 1.55"),
                "enableBlur" to Schema.boolean(description = "True if this photo is a portrait or central subject that benefits from subtle background bokeh blur"),
                "rationale" to Schema.string(description = "Short 1-sentence summary of the recommended color grade")
            )
        )
        val config = generationConfig {
            responseMimeType = "application/json"
            responseSchema = gradeSchema
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config
        )
    }

    // Generative image-to-image model (requires Blaze billing plan)
    private val imageEditModel by lazy {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
    }

    override suspend fun analyzeAutoGrade(input: Bitmap): SmartGradeResult {
        val preparedBitmap = downscaleForInference(input, maxDimension = 1024)
        try {
            val response = withTimeout(60_000L) {
                autoGradeModel.generateContent(
                    content {
                        image(preparedBitmap)
                        text(
                            "Analyze lighting, dynamic range, white balance, and subject framing in this photo. " +
                                "Return balanced, tasteful color grading parameters to make it look crisp and vibrant without clipping highlights."
                        )
                    }
                )
            }
            val rawJson = response.text
                ?: throw IllegalStateException("Gemini AI did not return grading parameters.")
            val json = JSONObject(rawJson)
            return SmartGradeResult(
                brightness = json.optDouble("brightness", 0.0).toFloat().coerceIn(-100f, 100f),
                contrast = json.optDouble("contrast", 1.0).toFloat().coerceIn(0.5f, 1.8f),
                saturation = json.optDouble("saturation", 1.0).toFloat().coerceIn(0f, 2f),
                enableBlur = json.optBoolean("enableBlur", false),
                rationale = json.optString("rationale", "Balanced exposure and color contrast applied.")
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Smart Auto-Grade timed out", e)
            throw IllegalStateException("AI analysis timed out after 60 seconds. Check your connection and retry.", e)
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "AI quota exceeded", e)
            throw IllegalStateException("Cloud AI rate limit exceeded. Please try again later.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Smart Auto-Grade failed", e)
            throw IllegalStateException(
                e.localizedMessage ?: "Cloud AI analysis failed. Verify internet connectivity and retry.",
                e
            )
        }
    }

    override suspend fun removeBackground(input: Bitmap): Bitmap {
        return runImageEdit(
            input = input,
            instruction = "Isolate the primary foreground subject cleanly and remove the entire background, replacing the background with a pure solid clean neutral studio backdrop (#FFFFFF) with crisp, accurate hair and edge separation. Keep the subject completely unaltered."
        )
    }

    override suspend fun replaceBackground(input: Bitmap, sceneDescription: String): Bitmap {
        val cleanScene = sceneDescription.trim()
        require(cleanScene.isNotEmpty()) { "Describe the new background scene." }
        return runImageEdit(
            input = input,
            instruction = "Keep the primary foreground subject completely intact with natural lighting and crisp edge blending, and replace the entire background with: $cleanScene. Match shadows and ambient reflections realistically."
        )
    }

    override suspend fun removeObject(input: Bitmap, targetDescription: String): Bitmap {
        val cleanTarget = targetDescription.trim()
        require(cleanTarget.isNotEmpty()) { "Describe what object or detail should be removed." }
        return runImageEdit(
            input = input,
            instruction = "Seamlessly remove '$cleanTarget' from this photo and realistically reconstruct the background behind it so there are no artifacts or traces left. Preserve everything else in the image exactly."
        )
    }

    override suspend fun enhancePhoto(input: Bitmap): Bitmap {
        return runImageEdit(
            input = input,
            instruction = "Professionally enhance this photo: sharpen fine textures, reduce digital noise, balance dynamic range and exposure, recover highlight and shadow detail, and apply natural color clarity without over-processing."
        )
    }

    override suspend fun applyEffect(input: Bitmap, style: AiEffectStyle): Bitmap {
        return runImageEdit(
            input = input,
            instruction = style.promptInstruction
        )
    }

    private suspend fun runImageEdit(input: Bitmap, instruction: String): Bitmap {
        val preparedBitmap = downscaleForInference(input, maxDimension = 1536)
        try {
            val response = withTimeout(60_000L) {
                imageEditModel.generateContent(
                    content {
                        image(preparedBitmap)
                        text(instruction)
                    }
                )
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            return imagePart?.image
                ?: throw IllegalStateException("Gemini AI did not return an edited image. Please try again.")
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI image edit timed out after 60s", e)
            throw IllegalStateException("AI processing timed out after 60 seconds. Check your connection and retry.", e)
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "AI quota exceeded", e)
            throw IllegalStateException("Cloud AI rate limit or Blaze billing quota exceeded. Generative pixel editing requires Firebase Blaze.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI image edit failed", e)
            throw IllegalStateException(
                e.localizedMessage ?: "Cloud AI processing failed. Verify internet connectivity and Firebase AI billing status.",
                e
            )
        }
    }

    private fun downscaleForInference(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDimension && height <= maxDimension) {
            return source
        }
        val ratio = minOf(
            maxDimension.toFloat() / width.toFloat(),
            maxDimension.toFloat() / height.toFloat()
        )
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
