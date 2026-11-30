package com.example.data.freeai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Stores an optional user-provided Hugging Face Access Token in app-private storage only.
 * Zero provider API keys are hardcoded or bundled into APK source code.
 */
class SecureProviderConfigStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getHuggingFaceToken(): String = prefs.getString(KEY_HF_TOKEN, "").orEmpty().trim()

    fun hasHuggingFaceToken(): Boolean = getHuggingFaceToken().isNotEmpty()

    fun saveHuggingFaceToken(token: String) {
        val clean = token.trim()
        prefs.edit().apply {
            if (clean.isEmpty()) remove(KEY_HF_TOKEN) else putString(KEY_HF_TOKEN, clean)
        }.apply()
    }

    fun clearHuggingFaceToken() {
        prefs.edit().remove(KEY_HF_TOKEN).apply()
    }

    companion object {
        private const val PREFS_NAME = "proedit_free_ai_provider_prefs"
        private const val KEY_HF_TOKEN = "user_hf_token"
    }
}

sealed interface FreeAiRemoteResult<out T> {
    data class Success<T>(val data: T) : FreeAiRemoteResult<T>
    data class NotConfigured(val message: String) : FreeAiRemoteResult<Nothing>
    data class Error(val message: String) : FreeAiRemoteResult<Nothing>
}

/**
 * Connects strictly over HTTPS to Hugging Face Inference Router when the user configures
 * their own token. Never returns fake images or mock responses on failure or missing keys.
 */
object HuggingFaceInferenceClient {

    private const val IMAGE_ROUTER_BASE = "https://router.huggingface.co/hf-inference/models/"
    private const val CHAT_ROUTER_URL = "https://router.huggingface.co/v1/chat/completions"

    suspend fun generateImage(
        model: OpenImageModel,
        prompt: String,
        negativePrompt: String,
        style: ImageGenStyle,
        token: String
    ): FreeAiRemoteResult<Bitmap> = withContext(Dispatchers.IO) {
        val cleanToken = token.trim()
        if (cleanToken.isEmpty()) {
            return@withContext FreeAiRemoteResult.NotConfigured(
                "Hugging Face token not configured. Open Provider Setup to add your own HF token, " +
                    "or use Free On-Device AI Art & Anime filters in Photo Studio."
            )
        }
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return@withContext FreeAiRemoteResult.Error("Enter an image description prompt first.")
        }

        val fullPrompt = "$cleanPrompt, ${style.promptSuffix}"
        val payload = JSONObject().apply {
            put("inputs", fullPrompt)
            val params = JSONObject().apply {
                if (negativePrompt.isNotBlank()) {
                    put("negative_prompt", negativePrompt.trim())
                }
                if (model == OpenImageModel.FLUX_SCHNELL) {
                    put("num_inference_steps", 4)
                } else {
                    put("num_inference_steps", 25)
                }
            }
            put("parameters", params)
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL("$IMAGE_ROUTER_BASE${model.id}")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 90_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $cleanToken")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "image/png")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }

            val code = conn.responseCode
            if (code in 200..299) {
                val bytes = conn.inputStream.use { it.readBytes() }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp != null) {
                    FreeAiRemoteResult.Success(bmp)
                } else {
                    FreeAiRemoteResult.Error("Provider returned unrecognized image data.")
                }
            } else {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                FreeAiRemoteResult.Error(mapHttpError(code, errBody))
            }
        } catch (e: Exception) {
            FreeAiRemoteResult.Error(
                e.localizedMessage ?: "Network request failed. Check internet connection and try again."
            )
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun generateOpenLlmText(
        model: OpenWritingLlmModel,
        mode: WritingToolMode,
        topic: String,
        tone: WritingTone,
        platform: String,
        token: String
    ): FreeAiRemoteResult<String> = withContext(Dispatchers.IO) {
        val cleanToken = token.trim()
        if (cleanToken.isEmpty()) {
            return@withContext FreeAiRemoteResult.NotConfigured(
                "No Hugging Face token configured. Generated using Free On-Device Writing Engine instead."
            )
        }
        val cleanTopic = topic.trim()
        if (cleanTopic.isEmpty()) {
            return@withContext FreeAiRemoteResult.Error("Enter a topic or idea first.")
        }

        val systemMsg = "You are a concise creative assistant for $platform creators. Output clean plain text only."
        val userMsg = "Tool: ${mode.title}. Topic: $cleanTopic. Tone: ${tone.label}. Platform: $platform. Keep it practical and concise."

        val body = JSONObject().apply {
            put("model", model.id)
            put("max_tokens", 320)
            put("temperature", 0.7)
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().apply { put("role", "system"); put("content", systemMsg) })
                    put(JSONObject().apply { put("role", "user"); put("content", userMsg) })
                }
            )
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL(CHAT_ROUTER_URL)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $cleanToken")
                setRequestProperty("Content-Type", "application/json")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }

            val code = conn.responseCode
            if (code in 200..299) {
                val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(jsonStr)
                val content = root.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.trim()
                if (!content.isNullOrEmpty()) {
                    FreeAiRemoteResult.Success(content)
                } else {
                    FreeAiRemoteResult.Error("Open-source LLM returned an empty response.")
                }
            } else {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                FreeAiRemoteResult.Error(mapHttpError(code, errBody))
            }
        } catch (e: Exception) {
            FreeAiRemoteResult.Error(e.localizedMessage ?: "Cloud request failed.")
        } finally {
            conn?.disconnect()
        }
    }

    private fun mapHttpError(code: Int, body: String): String {
        val cleanSnippet = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
        return when (code) {
            401, 403 -> "Invalid or unauthorized Hugging Face token (HTTP $code). Verify token permissions in Provider Setup."
            402 -> "Hugging Face free monthly inference credits exhausted or paid credit required (HTTP 402)."
            429 -> "Hugging Face rate limit reached (HTTP 429). Please wait or use Free On-Device tools."
            503 -> "Model is currently loading on provider servers (HTTP 503). Retry in 20–30 seconds."
            else -> if (cleanSnippet.isNotBlank()) "Provider error ($code): $cleanSnippet" else "Provider error (HTTP $code)."
        }
    }
}
