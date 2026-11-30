package com.example.ui.shorts

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.media.BuiltInMusicTrack
import com.example.data.media.CinematicLutPreset
import com.example.data.media.OverlayPosition
import com.example.data.media.ShortsAspectFormat
import com.example.data.media.ShortsCategory
import com.example.data.media.ShortsTemplate
import com.example.data.media.ShortsTemplateCatalog
import com.example.data.media.VideoEditConfig
import com.example.data.media.VideoExportManager
import com.example.data.media.VideoExportResolution
import com.example.data.media.VideoMetadata
import com.example.data.media.VideoTransitionStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ShortsToolTab(val label: String) {
    TEMPLATES("Templates"),
    MEDIA("Media & Format"),
    TEXT("Text & Grade"),
    MUSIC("Music & Motion"),
    EXPORT("Export")
}

sealed interface ShortsExportState {
    data object Idle : ShortsExportState
    data class Exporting(val progressPercent: Int) : ShortsExportState
    data class Completed(val bytesWritten: Long, val destinationUri: Uri) : ShortsExportState
    data class Error(val message: String) : ShortsExportState
}

data class ShortsCreatorUiState(
    val selectedCategory: ShortsCategory = ShortsCategory.TRENDING,
    val selectedTemplate: ShortsTemplate = ShortsTemplateCatalog.allTemplates.first(),
    val selectedTool: ShortsToolTab = ShortsToolTab.TEMPLATES,
    val photoSlides: List<Uri> = emptyList(),
    val videoUri: Uri? = null,
    val videoMetadata: VideoMetadata = VideoMetadata(0L, 1080, 1920),
    val aspectFormat: ShortsAspectFormat = ShortsAspectFormat.REELS_9_16,
    val headlineText: String = ShortsTemplateCatalog.allTemplates.first().defaultHeadline,
    val subheadlineText: String = ShortsTemplateCatalog.allTemplates.first().defaultSubheadline,
    val overlayPosition: OverlayPosition = OverlayPosition.BOTTOM,
    val textColorArgb: Int = ShortsTemplateCatalog.allTemplates.first().accentColorArgb,
    val lutPreset: CinematicLutPreset = ShortsTemplateCatalog.allTemplates.first().lutPreset,
    val transitionStyle: VideoTransitionStyle = ShortsTemplateCatalog.allTemplates.first().transition,
    val slideDurationMs: Long = ShortsTemplateCatalog.allTemplates.first().slideDurationMs,
    val builtInMusic: BuiltInMusicTrack = ShortsTemplateCatalog.allTemplates.first().recommendedMusic,
    val customMusicUri: Uri? = null,
    val resolution: VideoExportResolution = VideoExportResolution.FHD_1080P,
    val isPreviewPlaying: Boolean = true,
    val activeSlideIndex: Int = 0,
    val exportState: ShortsExportState = ShortsExportState.Idle
) {
    val hasMedia: Boolean
        get() = photoSlides.isNotEmpty() || videoUri != null
}

class ShortsCreatorViewModel(application: Application) : AndroidViewModel(application) {

    private val exportManager = VideoExportManager(application.applicationContext)

    private val _uiState = MutableStateFlow(ShortsCreatorUiState())
    val uiState: StateFlow<ShortsCreatorUiState> = _uiState.asStateFlow()

    fun selectTool(tool: ShortsToolTab) {
        _uiState.update { it.copy(selectedTool = tool) }
    }

    fun selectCategory(category: ShortsCategory) {
        val matching = ShortsTemplateCatalog.allTemplates.firstOrNull { it.category == category }
        _uiState.update { it.copy(selectedCategory = category) }
        if (matching != null) {
            applyTemplate(matching)
        }
    }

    fun applyTemplate(template: ShortsTemplate) {
        _uiState.update {
            it.copy(
                selectedCategory = template.category,
                selectedTemplate = template,
                aspectFormat = template.defaultAspect,
                headlineText = template.defaultHeadline,
                subheadlineText = template.defaultSubheadline,
                textColorArgb = template.accentColorArgb,
                lutPreset = template.lutPreset,
                transitionStyle = template.transition,
                slideDurationMs = template.slideDurationMs,
                builtInMusic = if (it.customMusicUri == null) template.recommendedMusic else BuiltInMusicTrack.NONE
            )
        }
    }

    fun onPhotoSlidesSelected(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update {
            it.copy(
                photoSlides = uris,
                videoUri = null,
                activeSlideIndex = 0,
                isPreviewPlaying = true,
                exportState = ShortsExportState.Idle
            )
        }
    }

    fun onVideoSelected(uri: Uri) {
        _uiState.update {
            it.copy(
                videoUri = uri,
                photoSlides = emptyList(),
                isPreviewPlaying = true,
                exportState = ShortsExportState.Idle
            )
        }
        viewModelScope.launch {
            val meta = withContext(Dispatchers.IO) {
                exportManager.extractMetadata(uri)
            }
            _uiState.update { current ->
                if (current.videoUri == uri) current.copy(videoMetadata = meta) else current
            }
        }
    }

    fun advancePreviewSlide() {
        val slides = _uiState.value.photoSlides
        if (slides.size <= 1) return
        _uiState.update {
            it.copy(activeSlideIndex = (it.activeSlideIndex + 1) % slides.size)
        }
    }

    fun togglePreviewPlayback() {
        _uiState.update { it.copy(isPreviewPlaying = !it.isPreviewPlaying) }
    }

    fun selectAspectFormat(format: ShortsAspectFormat) {
        _uiState.update { it.copy(aspectFormat = format) }
    }

    fun updateHeadline(text: String) {
        _uiState.update { it.copy(headlineText = text.take(48)) }
    }

    fun updateSubheadline(text: String) {
        _uiState.update { it.copy(subheadlineText = text.take(64)) }
    }

    fun updateOverlayPosition(position: OverlayPosition) {
        _uiState.update { it.copy(overlayPosition = position) }
    }

    fun updateTextColor(colorArgb: Int) {
        _uiState.update { it.copy(textColorArgb = colorArgb) }
    }

    fun selectLut(preset: CinematicLutPreset) {
        _uiState.update { it.copy(lutPreset = preset) }
    }

    fun selectTransition(style: VideoTransitionStyle) {
        _uiState.update { it.copy(transitionStyle = style) }
    }

    fun updateSlideDuration(ms: Long) {
        _uiState.update { it.copy(slideDurationMs = ms.coerceIn(1500L, 6000L)) }
    }

    fun selectBuiltInMusic(track: BuiltInMusicTrack) {
        _uiState.update {
            it.copy(
                builtInMusic = track,
                customMusicUri = if (track != BuiltInMusicTrack.NONE) null else it.customMusicUri
            )
        }
    }

    fun setCustomMusicUri(uri: Uri?) {
        _uiState.update {
            it.copy(
                customMusicUri = uri,
                builtInMusic = if (uri != null) BuiltInMusicTrack.NONE else it.builtInMusic
            )
        }
    }

    fun selectResolution(resolution: VideoExportResolution) {
        _uiState.update { it.copy(resolution = resolution) }
    }

    fun startExport(destinationUri: Uri) {
        val state = _uiState.value
        if (!state.hasMedia) return

        _uiState.update { it.copy(exportState = ShortsExportState.Exporting(0)) }

        val config = VideoEditConfig(
            trimStartMs = 0L,
            trimEndMs = state.videoMetadata.durationMs,
            aspectPreset = state.aspectFormat.videoPreset,
            overlayText = state.headlineText,
            overlaySubtitle = state.subheadlineText,
            overlayPosition = state.overlayPosition,
            overlayColorArgb = state.textColorArgb,
            backgroundMusicUri = state.customMusicUri,
            builtInMusic = state.builtInMusic,
            resolution = state.resolution,
            lutPreset = state.lutPreset,
            transitionStyle = state.transitionStyle,
            fadeInOutEnabled = state.transitionStyle == VideoTransitionStyle.FADE_BLACK
        )

        val onProgress: (Int) -> Unit = { pct ->
            _uiState.update { current ->
                if (current.exportState is ShortsExportState.Exporting) {
                    current.copy(exportState = ShortsExportState.Exporting(pct))
                } else {
                    current
                }
            }
        }
        val onSuccess: (Long) -> Unit = { bytes ->
            _uiState.update { it.copy(exportState = ShortsExportState.Completed(bytes, destinationUri)) }
        }
        val onError: (String) -> Unit = { msg ->
            _uiState.update { it.copy(exportState = ShortsExportState.Error(msg)) }
        }

        val videoUri = state.videoUri
        if (videoUri != null) {
            exportManager.startExport(
                sourceUri = videoUri,
                destinationUri = destinationUri,
                metadata = state.videoMetadata,
                config = config,
                onProgress = onProgress,
                onSuccess = onSuccess,
                onError = onError
            )
        } else {
            exportManager.startSlideshowExport(
                imageUris = state.photoSlides,
                slideDurationMs = state.slideDurationMs,
                destinationUri = destinationUri,
                config = config,
                onProgress = onProgress,
                onSuccess = onSuccess,
                onError = onError
            )
        }
    }

    fun cancelExport() {
        exportManager.cancel()
        _uiState.update { it.copy(exportState = ShortsExportState.Idle) }
    }

    fun dismissExportStatus() {
        _uiState.update { it.copy(exportState = ShortsExportState.Idle) }
    }

    override fun onCleared() {
        exportManager.cancel()
        super.onCleared()
    }
}
