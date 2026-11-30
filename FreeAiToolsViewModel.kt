package com.example.ui.freeai

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.freeai.FreeAiLocalProcessors
import com.example.data.freeai.FreeAiRemoteResult
import com.example.data.freeai.FreeAiWorkspaceRoute
import com.example.data.freeai.HuggingFaceInferenceClient
import com.example.data.freeai.ImageGenStyle
import com.example.data.freeai.OpenImageModel
import com.example.data.freeai.OpenWritingLlmModel
import com.example.data.freeai.RoyaltySafeSfx
import com.example.data.freeai.SecureProviderConfigStore
import com.example.data.freeai.WritingTone
import com.example.data.freeai.WritingToolMode
import com.example.data.freeai.FreeAiCategory
import com.example.data.media.BuiltInMusicTrack
import com.example.data.media.StudioAudioLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import kotlin.math.max

data class FreeAiToolsUiState(
    val selectedCategory: FreeAiCategory = FreeAiCategory.ALL,
    val activeWorkspace: FreeAiWorkspaceRoute = FreeAiWorkspaceRoute.HUB,
    val workspaceSubMode: String = "",
    val hasHfToken: Boolean = false,
    val showProviderDialog: Boolean = false,
    // Image Gen
    val selectedImageModel: OpenImageModel = OpenImageModel.FLUX_SCHNELL,
    val selectedImageStyle: ImageGenStyle = ImageGenStyle.CINEMATIC,
    val imagePrompt: String = "",
    val negativePrompt: String = "blurry, watermark, low quality, deformed",
    val generatedImageBitmap: Bitmap? = null,
    val isGeneratingImage: Boolean = false,
    val imageGenStatus: String? = null,
    val imageGenError: String? = null,
    // Photo Enhance & Restore
    val photoActionMode: String = "enhance",
    val upscale2x: Boolean = true,
    val clarityAmount: Float = 0.55f,
    val sourcePhotoBitmap: Bitmap? = null,
    val resultPhotoBitmap: Bitmap? = null,
    val showOriginalCompare: Boolean = false,
    val isProcessingPhoto: Boolean = false,
    val photoStatus: String? = null,
    val photoError: String? = null,
    // Writing
    val writingMode: WritingToolMode = WritingToolMode.CAPTION,
    val writingTopic: String = "",
    val writingTone: WritingTone = WritingTone.ENGAGING,
    val writingPlatform: String = "Reels & Shorts",
    val selectedLlmModel: OpenWritingLlmModel = OpenWritingLlmModel.QWEN_2_5_7B,
    val writingOutput: String = "",
    val isGeneratingWriting: Boolean = false,
    val writingStatus: String? = null,
    val writingError: String? = null,
    // Audio & TTS
    val audioSubTab: String = "tts",
    val ttsScript: String = "",
    val ttsRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val isTtsReady: Boolean = false,
    val ttsStatus: String = "Checking Android device TTS engine...",
    val ttsSynthesizedWavFile: File? = null,
    val isSynthesizingTts: Boolean = false,
    val cleanedWavFile: File? = null,
    val isCleaningAudio: Boolean = false,
    val audioStatus: String? = null,
    val audioError: String? = null,
    val playingPreviewLabel: String? = null
)

class FreeAiToolsViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val configStore = SecureProviderConfigStore(appContext)

    private val _uiState = MutableStateFlow(
        FreeAiToolsUiState(hasHfToken = configStore.hasHuggingFaceToken())
    )
    val uiState: StateFlow<FreeAiToolsUiState> = _uiState.asStateFlow()

    private var textToSpeech: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        runCatching {
            lateinit var ttsInstance: TextToSpeech
            ttsInstance = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val langResult = runCatching { ttsInstance.setLanguage(Locale.US) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                    val available = langResult != TextToSpeech.LANG_MISSING_DATA &&
                        langResult != TextToSpeech.LANG_NOT_SUPPORTED
                    _uiState.update {
                        it.copy(
                            isTtsReady = available,
                            ttsStatus = if (available) {
                                "Android On-Device TTS ready (free system voices)"
                            } else {
                                "Device TTS language pack missing. Check Android Speech settings."
                            }
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isTtsReady = false,
                            ttsStatus = "Device TextToSpeech engine unavailable on this device."
                        )
                    }
                }
            }
            ttsInstance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    if (utteranceId == UTTERANCE_EXPORT_WAV) {
                        _uiState.update {
                            it.copy(
                                isSynthesizingTts = false,
                                ttsStatus = "TTS WAV voiceover generated locally. Tap Play or Export."
                            )
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    handleTtsSynthesisError(utteranceId)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    handleTtsSynthesisError(utteranceId)
                }
            })
            textToSpeech = ttsInstance
        }.onFailure {
            _uiState.update {
                it.copy(
                    isTtsReady = false,
                    ttsStatus = "Device TTS could not initialize in this environment."
                )
            }
        }
    }

    private fun handleTtsSynthesisError(utteranceId: String?) {
        if (utteranceId == UTTERANCE_EXPORT_WAV) {
            _uiState.update {
                it.copy(
                    isSynthesizingTts = false,
                    ttsSynthesizedWavFile = null,
                    audioError = "Device TTS could not synthesize WAV audio for this voice."
                )
            }
        }
    }

    // --- Navigation & Dialog Controls ---

    fun selectCategory(category: FreeAiCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun openWorkspace(route: FreeAiWorkspaceRoute, subMode: String = "") {
        _uiState.update { current ->
            val nextImgModel = if (route == FreeAiWorkspaceRoute.IMAGE_GEN && subMode.isNotBlank()) {
                OpenImageModel.entries.firstOrNull { it.id == subMode } ?: current.selectedImageModel
            } else {
                current.selectedImageModel
            }
            val nextPhotoMode = if (route == FreeAiWorkspaceRoute.PHOTO_ENHANCE_RESTORE && subMode.isNotBlank()) {
                subMode
            } else {
                current.photoActionMode
            }
            val nextWritingMode = if (route == FreeAiWorkspaceRoute.WRITING && subMode.isNotBlank()) {
                WritingToolMode.entries.firstOrNull { it.name == subMode } ?: current.writingMode
            } else {
                current.writingMode
            }
            val nextAudioSubTab = if (route == FreeAiWorkspaceRoute.AUDIO_STUDIO && subMode.isNotBlank()) {
                subMode
            } else {
                current.audioSubTab
            }

            current.copy(
                activeWorkspace = route,
                workspaceSubMode = subMode,
                selectedImageModel = nextImgModel,
                photoActionMode = nextPhotoMode,
                writingMode = nextWritingMode,
                audioSubTab = nextAudioSubTab
            )
        }
    }

    fun navigateToHub() {
        stopAudioPreview()
        _uiState.update { it.copy(activeWorkspace = FreeAiWorkspaceRoute.HUB) }
    }

    fun openProviderConfigDialog() {
        _uiState.update { it.copy(showProviderDialog = true) }
    }

    fun dismissProviderConfigDialog() {
        _uiState.update { it.copy(showProviderDialog = false) }
    }

    fun saveHuggingFaceToken(token: String) {
        configStore.saveHuggingFaceToken(token)
        _uiState.update {
            it.copy(
                hasHfToken = configStore.hasHuggingFaceToken(),
                showProviderDialog = false,
                imageGenError = null,
                imageGenStatus = if (configStore.hasHuggingFaceToken()) {
                    "Personal Hugging Face token saved securely on device."
                } else {
                    "Hugging Face token cleared."
                }
            )
        }
    }

    fun clearHuggingFaceToken() {
        configStore.clearHuggingFaceToken()
        _uiState.update {
            it.copy(
                hasHfToken = false,
                showProviderDialog = false,
                imageGenStatus = "Hugging Face token removed from device storage."
            )
        }
    }

    // --- Image Generation Workspace ---

    fun selectImageModel(model: OpenImageModel) {
        _uiState.update { it.copy(selectedImageModel = model, imageGenError = null) }
    }

    fun selectImageStyle(style: ImageGenStyle) {
        _uiState.update { it.copy(selectedImageStyle = style) }
    }

    fun updateImagePrompt(text: String) {
        _uiState.update { it.copy(imagePrompt = text, imageGenError = null) }
    }

    fun updateNegativePrompt(text: String) {
        _uiState.update { it.copy(negativePrompt = text) }
    }

    fun sendPromptToImageGen(promptText: String) {
        val mainPrompt = promptText.substringBefore("Suggested Negative Prompt:").trim()
        val negPrompt = if (promptText.contains("Suggested Negative Prompt:")) {
            promptText.substringAfter("Suggested Negative Prompt:").trim()
        } else {
            _uiState.value.negativePrompt
        }
        _uiState.update {
            it.copy(
                activeWorkspace = FreeAiWorkspaceRoute.IMAGE_GEN,
                imagePrompt = mainPrompt,
                negativePrompt = negPrompt,
                imageGenError = null
            )
        }
    }

    fun generateOpenSourceImage() {
        val state = _uiState.value
        val token = configStore.getHuggingFaceToken()
        _uiState.update {
            it.copy(isGeneratingImage = true, imageGenError = null, imageGenStatus = "Connecting to Hugging Face Router (${state.selectedImageModel.displayName})...")
        }
        viewModelScope.launch {
            val result = HuggingFaceInferenceClient.generateImage(
                model = state.selectedImageModel,
                prompt = state.imagePrompt,
                negativePrompt = state.negativePrompt,
                style = state.selectedImageStyle,
                token = token
            )
            when (result) {
                is FreeAiRemoteResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isGeneratingImage = false,
                            generatedImageBitmap = result.data,
                            imageGenError = null,
                            imageGenStatus = "Generated via ${state.selectedImageModel.displayName} (${state.selectedImageModel.licenseName})."
                        )
                    }
                }
                is FreeAiRemoteResult.NotConfigured -> {
                    _uiState.update {
                        it.copy(
                            isGeneratingImage = false,
                            imageGenStatus = null,
                            imageGenError = result.message
                        )
                    }
                }
                is FreeAiRemoteResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isGeneratingImage = false,
                            imageGenStatus = null,
                            imageGenError = result.message
                        )
                    }
                }
            }
        }
    }

    // --- Photo Enhance, Upscale & Old Photo Restoration Workspace ---

    fun selectPhotoActionMode(mode: String) {
        _uiState.update { it.copy(photoActionMode = mode, photoError = null) }
    }

    fun toggleUpscale2x(enabled: Boolean) {
        _uiState.update { it.copy(upscale2x = enabled) }
    }

    fun updateClarityAmount(value: Float) {
        _uiState.update { it.copy(clarityAmount = value.coerceIn(0f, 1f)) }
    }

    fun toggleCompareOriginal() {
        _uiState.update { it.copy(showOriginalCompare = !it.showOriginalCompare) }
    }

    fun loadPhotoForEnhancement(uri: Uri) {
        _uiState.update { it.copy(isProcessingPhoto = true, photoError = null, photoStatus = "Loading photo locally...") }
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { decodeScaledBitmap(uri, maxDimension = 1024) }
            if (loaded == null) {
                _uiState.update {
                    it.copy(
                        isProcessingPhoto = false,
                        photoStatus = null,
                        photoError = "Could not decode selected image."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        sourcePhotoBitmap = loaded,
                        resultPhotoBitmap = null,
                        showOriginalCompare = false,
                        isProcessingPhoto = false,
                        photoStatus = "Loaded ${loaded.width}×${loaded.height}. Choose Enhance/Upscale or Old Photo Restore.",
                        photoError = null
                    )
                }
            }
        }
    }

    fun runLocalPhotoProcessing() {
        val state = _uiState.value
        val src = state.sourcePhotoBitmap ?: run {
            _uiState.update { it.copy(photoError = "Import a photo first using the Photo Picker.") }
            return
        }
        _uiState.update {
            it.copy(
                isProcessingPhoto = true,
                photoError = null,
                photoStatus = if (state.photoActionMode == "restore") {
                    "Despeckling dust & restoring faded tones on-device..."
                } else {
                    "Sharpening details & enhancing tones on-device..."
                }
            )
        }
        viewModelScope.launch {
            val out = withContext(Dispatchers.Default) {
                if (state.photoActionMode == "restore") {
                    FreeAiLocalProcessors.restoreOldPhoto(src)
                } else {
                    FreeAiLocalProcessors.enhanceAndUpscalePhoto(
                        source = src,
                        upscale2x = state.upscale2x,
                        clarityAmount = state.clarityAmount
                    )
                }
            }
            _uiState.update {
                it.copy(
                    resultPhotoBitmap = out,
                    showOriginalCompare = false,
                    isProcessingPhoto = false,
                    photoError = null,
                    photoStatus = "Completed locally (${out.width}×${out.height}px) — 100% Free On-Device."
                )
            }
        }
    }

    // --- Writing & Prompt Workspace ---

    fun selectWritingMode(mode: WritingToolMode) {
        _uiState.update { it.copy(writingMode = mode, writingError = null) }
    }

    fun updateWritingTopic(text: String) {
        _uiState.update { it.copy(writingTopic = text, writingError = null) }
    }

    fun selectWritingTone(tone: WritingTone) {
        _uiState.update { it.copy(writingTone = tone) }
    }

    fun selectWritingPlatform(platform: String) {
        _uiState.update { it.copy(writingPlatform = platform) }
    }

    fun selectWritingLlmModel(model: OpenWritingLlmModel) {
        _uiState.update { it.copy(selectedLlmModel = model) }
    }

    fun generateWritingLocally() {
        val state = _uiState.value
        val output = FreeAiLocalProcessors.generateLocalWriting(
            mode = state.writingMode,
            topicInput = state.writingTopic,
            tone = state.writingTone,
            platform = state.writingPlatform
        )
        _uiState.update {
            it.copy(
                writingOutput = output,
                writingError = null,
                writingStatus = "Generated 100% free offline on device."
            )
        }
    }

    fun generateWritingWithOpenLlm() {
        val state = _uiState.value
        val token = configStore.getHuggingFaceToken()
        if (token.isEmpty()) {
            // Honest fallback notice + generate offline cleanly
            val local = FreeAiLocalProcessors.generateLocalWriting(
                mode = state.writingMode,
                topicInput = state.writingTopic,
                tone = state.writingTone,
                platform = state.writingPlatform
            )
            _uiState.update {
                it.copy(
                    writingOutput = local,
                    writingStatus = "Generated using Free Local Engine.",
                    writingError = "No Hugging Face token configured for ${state.selectedLlmModel.displayName}; used free local generator."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isGeneratingWriting = true,
                writingError = null,
                writingStatus = "Requesting ${state.selectedLlmModel.displayName} via Hugging Face Router..."
            )
        }
        viewModelScope.launch {
            val result = HuggingFaceInferenceClient.generateOpenLlmText(
                model = state.selectedLlmModel,
                mode = state.writingMode,
                topic = state.writingTopic,
                tone = state.writingTone,
                platform = state.writingPlatform,
                token = token
            )
            when (result) {
                is FreeAiRemoteResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isGeneratingWriting = false,
                            writingOutput = result.data,
                            writingError = null,
                            writingStatus = "Generated via ${state.selectedLlmModel.displayName} (${state.selectedLlmModel.licenseName})."
                        )
                    }
                }
                is FreeAiRemoteResult.NotConfigured, is FreeAiRemoteResult.Error -> {
                    val errMsg = when (result) {
                        is FreeAiRemoteResult.NotConfigured -> result.message
                        is FreeAiRemoteResult.Error -> result.message
                        else -> "Cloud request unavailable."
                    }
                    _uiState.update {
                        it.copy(
                            isGeneratingWriting = false,
                            writingStatus = null,
                            writingError = errMsg
                        )
                    }
                }
            }
        }
    }

    // --- Audio & TTS Workspace ---

    fun selectAudioSubTab(tab: String) {
        _uiState.update { it.copy(audioSubTab = tab, audioError = null) }
    }

    fun updateTtsScript(text: String) {
        _uiState.update { it.copy(ttsScript = text, audioError = null) }
    }

    fun updateTtsRate(rate: Float) {
        _uiState.update { it.copy(ttsRate = rate.coerceIn(0.6f, 1.6f)) }
    }

    fun updateTtsPitch(pitch: Float) {
        _uiState.update { it.copy(ttsPitch = pitch.coerceIn(0.6f, 1.5f)) }
    }

    fun speakTtsPreview() {
        val state = _uiState.value
        val text = state.ttsScript.trim()
        if (text.isEmpty()) {
            _uiState.update { it.copy(audioError = "Enter voiceover text first.") }
            return
        }
        val tts = textToSpeech
        if (tts == null || !state.isTtsReady) {
            _uiState.update {
                it.copy(audioError = "Android device TextToSpeech is unavailable or lacks a voice pack.")
            }
            return
        }
        runCatching {
            tts.setSpeechRate(state.ttsRate)
            tts.setPitch(state.ttsPitch)
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_SPEAK)
            _uiState.update { it.copy(ttsStatus = "Speaking live preview on device...", audioError = null) }
        }.onFailure { err ->
            _uiState.update { it.copy(audioError = err.localizedMessage ?: "TTS playback failed.") }
        }
    }

    fun synthesizeTtsToWav() {
        val state = _uiState.value
        val text = state.ttsScript.trim()
        if (text.isEmpty()) {
            _uiState.update { it.copy(audioError = "Enter voiceover text before synthesizing WAV.") }
            return
        }
        val tts = textToSpeech
        if (tts == null || !state.isTtsReady) {
            _uiState.update {
                it.copy(audioError = "Android device TextToSpeech engine is not ready to render WAV.")
            }
            return
        }

        val outFile = File(appContext.cacheDir, "proedit_tts_${System.currentTimeMillis()}.wav")
        _uiState.update {
            it.copy(
                isSynthesizingTts = true,
                audioError = null,
                ttsStatus = "Rendering WAV voiceover via device TTS..."
            )
        }
        runCatching {
            tts.setSpeechRate(state.ttsRate)
            tts.setPitch(state.ttsPitch)
            val result = tts.synthesizeToFile(text, Bundle(), outFile, UTTERANCE_EXPORT_WAV)
            if (result == TextToSpeech.SUCCESS) {
                _uiState.update { it.copy(ttsSynthesizedWavFile = outFile) }
            } else {
                _uiState.update {
                    it.copy(
                        isSynthesizingTts = false,
                        ttsSynthesizedWavFile = null,
                        audioError = "Device TTS rejected file synthesis."
                    )
                }
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isSynthesizingTts = false,
                    audioError = err.localizedMessage ?: "TTS synthesis failed."
                )
            }
        }
    }

    fun cleanupSelectedWav(uri: Uri) {
        _uiState.update {
            it.copy(isCleaningAudio = true, audioError = null, audioStatus = "Filtering hum & normalizing WAV...")
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { FreeAiLocalProcessors.enhanceWavFile(appContext, uri) }
            }
            result.onSuccess { cleaned ->
                _uiState.update {
                    it.copy(
                        isCleaningAudio = false,
                        cleanedWavFile = cleaned,
                        audioError = null,
                        audioStatus = "Cleaned WAV ready (${cleaned.length() / 1024} KB). Tap Play or Export."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCleaningAudio = false,
                        audioError = err.localizedMessage ?: "Failed to process WAV file."
                    )
                }
            }
        }
    }

    fun playLocalFilePreview(file: File, label: String) {
        if (!file.exists() || file.length() <= 44L) {
            _uiState.update { it.copy(audioError = "Audio file is not ready yet.") }
            return
        }
        playUriPreview(Uri.fromFile(file), label)
    }

    fun playSfxPreview(sfx: RoyaltySafeSfx) {
        val uri = FreeAiLocalProcessors.getOrCreateSfxUri(appContext, sfx)
        playUriPreview(uri, sfx.title)
    }

    fun playMusicTrackPreview(track: BuiltInMusicTrack) {
        val uri = StudioAudioLibrary.getOrCreateTrackUri(appContext, track, durationSec = 10) ?: return
        playUriPreview(uri, track.title)
    }

    fun getOrCreateSfxFile(sfx: RoyaltySafeSfx): File {
        val uri = FreeAiLocalProcessors.getOrCreateSfxUri(appContext, sfx)
        return File(requireNotNull(uri.path))
    }

    fun getOrCreateMusicFile(track: BuiltInMusicTrack): File? {
        val uri = StudioAudioLibrary.getOrCreateTrackUri(appContext, track, durationSec = 15) ?: return null
        return File(requireNotNull(uri.path))
    }

    private fun playUriPreview(uri: Uri, label: String) {
        stopAudioPreview()
        runCatching {
            val player = MediaPlayer().apply {
                setDataSource(appContext, uri)
                prepare()
                setOnCompletionListener {
                    _uiState.update { s -> s.copy(playingPreviewLabel = null) }
                }
                start()
            }
            mediaPlayer = player
            _uiState.update { it.copy(playingPreviewLabel = label, audioError = null) }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    playingPreviewLabel = null,
                    audioError = err.localizedMessage ?: "Audio preview playback failed on this device."
                )
            }
        }
    }

    fun stopAudioPreview() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        _uiState.update { it.copy(playingPreviewLabel = null) }
    }

    // --- Export Utilities ---

    fun saveBitmapToUri(bitmap: Bitmap, destUri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openOutputStream(destUri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } ?: false
                }.getOrDefault(false)
            }
            onResult(if (ok) "Saved PNG cleanly to chosen location." else "Failed to write image file.")
        }
    }

    fun copyFileToUri(sourceFile: File, destUri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openOutputStream(destUri)?.use { out ->
                        FileInputStream(sourceFile).use { input -> input.copyTo(out) }
                    }
                    true
                }.getOrDefault(false)
            }
            onResult(if (ok) "Exported WAV audio cleanly." else "Failed to export audio file.")
        }
    }

    private fun decodeScaledBitmap(uri: Uri, maxDimension: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val longest = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (longest > 0 && longest / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }.getOrNull()
    }

    override fun onCleared() {
        stopAudioPreview()
        runCatching { textToSpeech?.stop() }
        runCatching { textToSpeech?.shutdown() }
        textToSpeech = null
        super.onCleared()
    }

    companion object {
        private const val UTTERANCE_SPEAK = "proedit_tts_speak"
        private const val UTTERANCE_EXPORT_WAV = "proedit_tts_export_wav"
    }
}
