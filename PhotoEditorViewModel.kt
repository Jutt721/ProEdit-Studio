package com.example.ui.photo

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.NetworkMonitor
import com.example.data.ai.AiEffectStyle
import com.example.data.ai.AiPhotoRepository
import com.example.data.ai.FirebaseAiPhotoRepository
import com.example.data.media.AnimeCartoonStyle
import com.example.data.media.CinematicLutPreset
import com.example.data.media.HairColorPreset
import com.example.data.media.HealSpot
import com.example.data.media.HistoricalEraPreset
import com.example.data.media.LocalBgPreset
import com.example.data.media.MakeupPreset
import com.example.data.media.PhotoAdjustments
import com.example.data.media.PhotoAspectPreset
import com.example.data.media.PhotoExportFormat
import com.example.data.media.PhotoProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "PhotoEditorViewModel"

enum class PhotoToolTab(val label: String) {
    ADJUST("Adjust"),
    BEAUTY("Beauty"),
    EFFECTS("Free Effects"),
    CROP("Crop"),
    BLUR("Depth Blur"),
    AI_TOOLS("AI Magic"),
    SAVE("Save")
}

sealed interface AiOperationState {
    data object Idle : AiOperationState
    data class Processing(val taskName: String) : AiOperationState
    data class Success(val taskName: String, val detail: String? = null) : AiOperationState
    data class Error(val message: String) : AiOperationState
}

sealed interface PhotoSaveState {
    data object Idle : PhotoSaveState
    data object Saving : PhotoSaveState
    data class Saved(val bytesWritten: Long) : PhotoSaveState
    data class Error(val message: String) : PhotoSaveState
}

data class PhotoEditorUiState(
    val sourceUri: Uri? = null,
    val originalBitmap: Bitmap? = null,
    val workingBaseBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val adjustments: PhotoAdjustments = PhotoAdjustments(),
    val selectedTool: PhotoToolTab = PhotoToolTab.ADJUST,
    val isComparingOriginal: Boolean = false,
    val isBlemishTapMode: Boolean = false,
    val isLoadingImage: Boolean = false,
    val loadError: String? = null,
    val isOnline: Boolean = true,
    val objectRemovalQuery: String = "",
    val bgReplacementQuery: String = "",
    val aiState: AiOperationState = AiOperationState.Idle,
    val exportFormat: PhotoExportFormat = PhotoExportFormat.JPEG,
    val saveState: PhotoSaveState = PhotoSaveState.Idle
) {
    val hasAiApplied: Boolean
        get() = originalBitmap != null && workingBaseBitmap != null && originalBitmap !== workingBaseBitmap
}

class PhotoEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val aiRepository: AiPhotoRepository = FirebaseAiPhotoRepository()

    private val _uiState = MutableStateFlow(
        PhotoEditorUiState(isOnline = NetworkMonitor.isOnline(application.applicationContext))
    )
    val uiState: StateFlow<PhotoEditorUiState> = _uiState.asStateFlow()

    private var renderJob: Job? = null
    private var aiJob: Job? = null

    init {
        viewModelScope.launch {
            NetworkMonitor.observeConnectivity(getApplication()).collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
    }

    fun onPhotoSelected(uri: Uri) {
        aiJob?.cancel()
        renderJob?.cancel()
        _uiState.update {
            it.copy(
                sourceUri = uri,
                isLoadingImage = true,
                loadError = null,
                isBlemishTapMode = false,
                aiState = AiOperationState.Idle,
                saveState = PhotoSaveState.Idle
            )
        }
        viewModelScope.launch {
            try {
                val bitmap = PhotoProcessor.loadBitmapFromUri(getApplication(), uri)
                _uiState.update {
                    it.copy(
                        originalBitmap = bitmap,
                        workingBaseBitmap = bitmap,
                        previewBitmap = bitmap,
                        adjustments = PhotoAdjustments(),
                        isLoadingImage = false,
                        loadError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load photo", e)
                _uiState.update {
                    it.copy(
                        isLoadingImage = false,
                        loadError = e.localizedMessage ?: "Unable to load selected photo."
                    )
                }
            }
        }
    }

    fun selectTool(tool: PhotoToolTab) {
        _uiState.update {
            it.copy(
                selectedTool = tool,
                isBlemishTapMode = if (tool != PhotoToolTab.BEAUTY) false else it.isBlemishTapMode
            )
        }
    }

    fun setComparingOriginal(comparing: Boolean) {
        _uiState.update { it.copy(isComparingOriginal = comparing) }
    }

    // Basic Color Adjustments
    fun updateBrightness(value: Float) {
        updateAdjustments { it.copy(brightness = value.coerceIn(-100f, 100f)) }
    }

    fun updateContrast(value: Float) {
        updateAdjustments { it.copy(contrast = value.coerceIn(0.5f, 1.8f)) }
    }

    fun updateSaturation(value: Float) {
        updateAdjustments { it.copy(saturation = value.coerceIn(0f, 2f)) }
    }

    fun updateTemperature(value: Float) {
        updateAdjustments { it.copy(temperature = value.coerceIn(-1f, 1f)) }
    }

    fun updateTint(value: Float) {
        updateAdjustments { it.copy(tint = value.coerceIn(-1f, 1f)) }
    }

    fun updateMatteFade(value: Float) {
        updateAdjustments { it.copy(matteFade = value.coerceIn(0f, 1f)) }
    }

    fun resetColorSliders() {
        updateAdjustments {
            it.copy(
                brightness = 0f,
                contrast = 1f,
                saturation = 1f,
                temperature = 0f,
                tint = 0f,
                matteFade = 0f
            )
        }
    }

    // Crop & Blur
    fun rotate90() {
        updateAdjustments { it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) }
    }

    fun selectAspectPreset(preset: PhotoAspectPreset) {
        updateAdjustments { it.copy(aspectPreset = preset) }
    }

    fun toggleBlur(enabled: Boolean) {
        updateAdjustments { it.copy(blurEnabled = enabled) }
    }

    fun updateBlurIntensity(value: Float) {
        updateAdjustments { it.copy(blurIntensity = value.coerceIn(0f, 1f), blurEnabled = true) }
    }

    fun updateFocusRadius(value: Float) {
        updateAdjustments { it.copy(focusRadius = value.coerceIn(0.2f, 0.75f), blurEnabled = true) }
    }

    // Free On-Device Beauty Studio
    fun toggleNaturalRetouch(enabled: Boolean) {
        updateAdjustments { it.copy(beauty = it.beauty.copy(naturalRetouchActive = enabled)) }
    }

    fun updateSkinSmoothing(value: Float) {
        updateAdjustments { it.copy(beauty = it.beauty.copy(skinSmoothing = value.coerceIn(0f, 1f))) }
    }

    fun toggleAutoBlemish(enabled: Boolean) {
        updateAdjustments { it.copy(beauty = it.beauty.copy(autoBlemishClean = enabled)) }
    }

    fun toggleBlemishTapMode(enabled: Boolean) {
        _uiState.update { it.copy(isBlemishTapMode = enabled) }
    }

    fun addHealSpot(xNorm: Float, yNorm: Float) {
        updateAdjustments {
            val spot = HealSpot(xNorm.coerceIn(0f, 1f), yNorm.coerceIn(0f, 1f))
            it.copy(beauty = it.beauty.copy(healSpots = it.beauty.healSpots + spot))
        }
    }

    fun undoHealSpot() {
        updateAdjustments {
            val list = it.beauty.healSpots
            it.copy(beauty = it.beauty.copy(healSpots = if (list.isNotEmpty()) list.dropLast(1) else emptyList()))
        }
    }

    fun clearHealSpots() {
        updateAdjustments { it.copy(beauty = it.beauty.copy(healSpots = emptyList())) }
    }

    fun updateTeethWhitening(value: Float) {
        updateAdjustments { it.copy(beauty = it.beauty.copy(teethWhitening = value.coerceIn(0f, 1f))) }
    }

    fun updateEyeEnhancement(value: Float) {
        updateAdjustments { it.copy(beauty = it.beauty.copy(eyeEnhancement = value.coerceIn(0f, 1f))) }
    }

    fun selectMakeupPreset(preset: MakeupPreset) {
        updateAdjustments { it.copy(beauty = it.beauty.copy(makeupPreset = preset)) }
    }

    fun selectHairColor(preset: HairColorPreset) {
        updateAdjustments { it.copy(beauty = it.beauty.copy(hairColorPreset = preset)) }
    }

    fun updateFaceLighting(value: Float) {
        updateAdjustments { it.copy(beauty = it.beauty.copy(faceLighting = value.coerceIn(0f, 1f))) }
    }

    fun updateReshapeSlim(value: Float) {
        updateAdjustments { it.copy(beauty = it.beauty.copy(reshapeSlim = value.coerceIn(-0.25f, 0.25f))) }
    }

    // Free Effects Library: LUTs, Anime/Cartoon, Historical, Local BG Replacement
    fun selectLutPreset(preset: CinematicLutPreset) {
        updateAdjustments { it.copy(lutPreset = preset) }
    }

    fun selectAnimeStyle(style: AnimeCartoonStyle) {
        updateAdjustments { it.copy(animeStyle = style) }
    }

    fun selectHistoricalPreset(preset: HistoricalEraPreset) {
        updateAdjustments { current ->
            val title = if (preset != HistoricalEraPreset.NONE && current.historicalTitle.isBlank()) {
                preset.defaultBannerTitle
            } else {
                current.historicalTitle
            }
            current.copy(historicalPreset = preset, historicalTitle = title)
        }
    }

    fun updateHistoricalTitle(title: String) {
        updateAdjustments { it.copy(historicalTitle = title.take(40)) }
    }

    fun selectLocalBgPreset(preset: LocalBgPreset) {
        updateAdjustments {
            it.copy(
                backgroundReplacement = it.backgroundReplacement.copy(
                    preset = preset,
                    customBgBitmap = null
                )
            )
        }
    }

    fun setCustomLocalBgUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val bgBmp = PhotoProcessor.loadBitmapFromUri(getApplication(), uri, maxDimension = 1080)
                updateAdjustments {
                    it.copy(
                        backgroundReplacement = it.backgroundReplacement.copy(
                            preset = LocalBgPreset.NONE,
                            customBgBitmap = bgBmp
                        )
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load custom backdrop", e)
            }
        }
    }

    fun clearLocalBgReplacement() {
        updateAdjustments {
            it.copy(
                backgroundReplacement = it.backgroundReplacement.copy(
                    preset = LocalBgPreset.NONE,
                    customBgBitmap = null
                )
            )
        }
    }

    fun updateLocalBgSensitivity(value: Float) {
        updateAdjustments {
            it.copy(
                backgroundReplacement = it.backgroundReplacement.copy(
                    edgeSensitivity = value.coerceIn(0.15f, 0.70f)
                )
            )
        }
    }

    fun resetAllEdits() {
        val original = _uiState.value.originalBitmap ?: return
        renderJob?.cancel()
        _uiState.update {
            it.copy(
                workingBaseBitmap = original,
                previewBitmap = original,
                adjustments = PhotoAdjustments(),
                isBlemishTapMode = false,
                aiState = AiOperationState.Idle,
                saveState = PhotoSaveState.Idle
            )
        }
    }

    // Cloud AI Magic Studio
    fun updateObjectRemovalQuery(query: String) {
        _uiState.update { it.copy(objectRemovalQuery = query.take(120)) }
    }

    fun updateBgReplacementQuery(query: String) {
        _uiState.update { it.copy(bgReplacementQuery = query.take(120)) }
    }

    fun runSmartAutoGrade() {
        val state = _uiState.value
        val base = state.workingBaseBitmap ?: return
        if (!NetworkMonitor.isOnline(getApplication())) {
            _uiState.update {
                it.copy(aiState = AiOperationState.Error("Internet connection required for Cloud AI tools."))
            }
            return
        }

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.update { it.copy(aiState = AiOperationState.Processing("Smart AI Auto-Grade")) }
            try {
                val grade = aiRepository.analyzeAutoGrade(base)
                val nextAdjustments = state.adjustments.copy(
                    brightness = grade.brightness,
                    contrast = grade.contrast,
                    saturation = grade.saturation,
                    blurEnabled = grade.enableBlur || state.adjustments.blurEnabled
                )
                val rendered = PhotoProcessor.renderEditedBitmap(
                    source = base,
                    adjustments = nextAdjustments,
                    previewMaxDimension = 960
                )
                _uiState.update {
                    it.copy(
                        adjustments = nextAdjustments,
                        previewBitmap = rendered,
                        aiState = AiOperationState.Success(
                            taskName = "Smart AI Auto-Grade",
                            detail = grade.rationale
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart Auto-Grade failed", e)
                _uiState.update {
                    it.copy(
                        aiState = AiOperationState.Error(
                            e.localizedMessage ?: "Smart AI Auto-Grade failed. Please try again."
                        )
                    )
                }
            }
        }
    }

    fun runAiBackgroundRemoval() {
        runAiTask("Background Removal") { currentBitmap ->
            aiRepository.removeBackground(currentBitmap)
        }
    }

    fun runAiBackgroundReplacement() {
        val scene = _uiState.value.bgReplacementQuery.trim()
        if (scene.isEmpty()) {
            _uiState.update {
                it.copy(aiState = AiOperationState.Error("Enter or pick a new background scene first."))
            }
            return
        }
        runAiTask("AI Background Replace") { currentBitmap ->
            aiRepository.replaceBackground(currentBitmap, scene)
        }
    }

    fun runAiObjectRemoval() {
        val query = _uiState.value.objectRemovalQuery.trim()
        if (query.isEmpty()) {
            _uiState.update {
                it.copy(aiState = AiOperationState.Error("Enter what object or blemish you want to remove."))
            }
            return
        }
        runAiTask("Object Removal") { currentBitmap ->
            aiRepository.removeObject(currentBitmap, query)
        }
    }

    fun runAiEnhance() {
        runAiTask("AI Photo Enhancement") { currentBitmap ->
            aiRepository.enhancePhoto(currentBitmap)
        }
    }

    fun runAiEffect(style: AiEffectStyle) {
        runAiTask("AI Effect: ${style.displayName}") { currentBitmap ->
            aiRepository.applyEffect(currentBitmap, style)
        }
    }

    fun dismissAiStatus() {
        _uiState.update { it.copy(aiState = AiOperationState.Idle) }
    }

    fun selectExportFormat(format: PhotoExportFormat) {
        _uiState.update { it.copy(exportFormat = format) }
    }

    fun saveEditedPhoto(destinationUri: Uri) {
        val state = _uiState.value
        val base = state.workingBaseBitmap ?: return
        _uiState.update { it.copy(saveState = PhotoSaveState.Saving) }

        viewModelScope.launch {
            try {
                val fullRes = PhotoProcessor.renderEditedBitmap(
                    source = base,
                    adjustments = state.adjustments,
                    previewMaxDimension = 2048
                )
                val bytes = PhotoProcessor.saveBitmapToUri(
                    context = getApplication(),
                    bitmap = fullRes,
                    destinationUri = destinationUri,
                    format = state.exportFormat
                )
                _uiState.update { it.copy(saveState = PhotoSaveState.Saved(bytes)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save edited photo", e)
                _uiState.update {
                    it.copy(saveState = PhotoSaveState.Error(e.localizedMessage ?: "Failed to save photo."))
                }
            }
        }
    }

    fun dismissSaveState() {
        _uiState.update { it.copy(saveState = PhotoSaveState.Idle) }
    }

    private fun runAiTask(taskName: String, transform: suspend (Bitmap) -> Bitmap) {
        val state = _uiState.value
        val base = state.workingBaseBitmap ?: return
        if (!NetworkMonitor.isOnline(getApplication())) {
            _uiState.update {
                it.copy(aiState = AiOperationState.Error("Internet connection required for Cloud AI tools."))
            }
            return
        }

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.update { it.copy(aiState = AiOperationState.Processing(taskName)) }
            try {
                val preparedInput = PhotoProcessor.renderEditedBitmap(
                    source = base,
                    adjustments = state.adjustments,
                    previewMaxDimension = 1536
                )
                val aiResult = transform(preparedInput)
                _uiState.update {
                    it.copy(
                        workingBaseBitmap = aiResult,
                        previewBitmap = aiResult,
                        adjustments = PhotoAdjustments(),
                        aiState = AiOperationState.Success(taskName)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI task $taskName failed", e)
                _uiState.update {
                    it.copy(
                        aiState = AiOperationState.Error(
                            e.localizedMessage ?: "$taskName failed. Please try again."
                        )
                    )
                }
            }
        }
    }

    private fun updateAdjustments(transform: (PhotoAdjustments) -> PhotoAdjustments) {
        _uiState.update { it.copy(adjustments = transform(it.adjustments)) }
        schedulePreviewRender()
    }

    private fun schedulePreviewRender() {
        val base = _uiState.value.workingBaseBitmap ?: return
        val adjustments = _uiState.value.adjustments
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            delay(30L)
            val rendered = PhotoProcessor.renderEditedBitmap(
                source = base,
                adjustments = adjustments,
                previewMaxDimension = 960
            )
            _uiState.update { it.copy(previewBitmap = rendered) }
        }
    }
}
