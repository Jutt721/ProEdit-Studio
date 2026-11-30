package com.example.ui.video

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.media.AnimeCartoonStyle
import com.example.data.media.BuiltInMusicTrack
import com.example.data.media.CinematicLutPreset
import com.example.data.media.HistoricalEraPreset
import com.example.data.media.OverlayPosition
import com.example.data.media.VideoAspectPreset
import com.example.data.media.VideoClipSegment
import com.example.data.media.VideoEditConfig
import com.example.data.media.VideoExportManager
import com.example.data.media.VideoExportResolution
import com.example.data.media.VideoMetadata
import com.example.data.media.VideoTransitionStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class VideoToolTab(val label: String) {
    TRIM("Trim"),
    CLIPS("Split & Merge"),
    FRAME("Crop & Rotate"),
    CINEMA("Cinema & LUT"),
    STYLE("Anime & History"),
    OVERLAY("Text"),
    AUDIO("Audio"),
    EXPORT("Export")
}

sealed interface VideoExportState {
    data object Idle : VideoExportState
    data class Exporting(val progressPercent: Int) : VideoExportState
    data class Completed(val bytesWritten: Long, val destinationUri: Uri) : VideoExportState
    data class Error(val message: String) : VideoExportState
}

data class VideoEditorUiState(
    val selectedVideoUri: Uri? = null,
    val metadata: VideoMetadata = VideoMetadata(0L, 1920, 1080),
    val editConfig: VideoEditConfig = VideoEditConfig(),
    val activeClipIndex: Int = 0,
    val selectedTool: VideoToolTab = VideoToolTab.TRIM,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val isLoadingMetadata: Boolean = false,
    val loadError: String? = null,
    val exportState: VideoExportState = VideoExportState.Idle
) {
    val activeClip: VideoClipSegment?
        get() = editConfig.clips.getOrNull(activeClipIndex)
}

class VideoEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val exportManager = VideoExportManager(application.applicationContext)

    private val _uiState = MutableStateFlow(VideoEditorUiState())
    val uiState: StateFlow<VideoEditorUiState> = _uiState.asStateFlow()

    private var metadataJob: Job? = null

    fun onVideoSelected(uri: Uri) {
        exportManager.cancel()
        metadataJob?.cancel()
        val initialSegment = VideoClipSegment(
            id = UUID.randomUUID().toString(),
            uri = uri,
            label = "Clip 1",
            durationMs = 0L,
            trimStartMs = 0L,
            trimEndMs = 0L
        )
        _uiState.update {
            it.copy(
                selectedVideoUri = uri,
                metadata = VideoMetadata(0L, 1920, 1080),
                editConfig = VideoEditConfig(clips = listOf(initialSegment)),
                activeClipIndex = 0,
                currentPositionMs = 0L,
                isPlaying = false,
                isLoadingMetadata = true,
                loadError = null,
                exportState = VideoExportState.Idle
            )
        }
        metadataJob = viewModelScope.launch {
            try {
                val meta = withContext(Dispatchers.IO) {
                    exportManager.extractMetadata(uri)
                }
                _uiState.update { current ->
                    if (current.selectedVideoUri != uri) return@update current
                    if (current.metadata.durationMs > 0L) {
                        current.copy(isLoadingMetadata = false, loadError = null)
                    } else if (meta.durationMs > 0L) {
                        val updatedClip = VideoClipSegment(
                            id = initialSegment.id,
                            uri = uri,
                            label = "Clip 1",
                            durationMs = meta.durationMs,
                            trimStartMs = 0L,
                            trimEndMs = meta.durationMs
                        )
                        current.copy(
                            metadata = meta,
                            editConfig = current.editConfig.copy(
                                trimStartMs = 0L,
                                trimEndMs = meta.durationMs,
                                clips = listOf(updatedClip)
                            ),
                            currentPositionMs = 0L,
                            isPlaying = false,
                            isLoadingMetadata = false,
                            loadError = null
                        )
                    } else {
                        current.copy(isLoadingMetadata = false)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { current ->
                    if (current.selectedVideoUri != uri || current.metadata.durationMs > 0L) {
                        current.copy(isLoadingMetadata = false)
                    } else {
                        current.copy(
                            isLoadingMetadata = false,
                            loadError = e.localizedMessage ?: "Failed to load video metadata."
                        )
                    }
                }
            }
        }
    }

    fun onPlayerMetadataResolved(durationMs: Long, width: Int, height: Int) {
        if (durationMs <= 0L) return
        _uiState.update { current ->
            val resolvedWidth = if (width > 0) width else current.metadata.width
            val resolvedHeight = if (height > 0) height else current.metadata.height
            val needsTrimInit = current.metadata.durationMs <= 0L || current.editConfig.trimEndMs <= 0L
            val nextEnd = if (needsTrimInit) durationMs else current.editConfig.trimEndMs.coerceAtMost(durationMs)
            val nextStart = current.editConfig.trimStartMs.coerceIn(0L, (nextEnd - 500L).coerceAtLeast(0L))
            val updatedClips = current.editConfig.clips.mapIndexed { idx, clip ->
                if (idx == current.activeClipIndex && clip.durationMs <= 0L) {
                    clip.copy(durationMs = durationMs, trimStartMs = nextStart, trimEndMs = nextEnd)
                } else {
                    clip
                }
            }
            current.copy(
                metadata = VideoMetadata(durationMs, resolvedWidth, resolvedHeight),
                editConfig = current.editConfig.copy(
                    trimStartMs = nextStart,
                    trimEndMs = nextEnd,
                    clips = updatedClips
                ),
                isLoadingMetadata = false,
                loadError = null
            )
        }
    }

    fun addClipsToMerge(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val newSegments = withContext(Dispatchers.IO) {
                uris.mapIndexed { idx, uri ->
                    val meta = exportManager.extractMetadata(uri)
                    val dur = meta.durationMs.coerceAtLeast(3000L)
                    VideoClipSegment(
                        id = UUID.randomUUID().toString(),
                        uri = uri,
                        label = "Clip ${_uiState.value.editConfig.clips.size + idx + 1}",
                        durationMs = dur,
                        trimStartMs = 0L,
                        trimEndMs = dur
                    )
                }
            }
            _uiState.update { current ->
                if (current.selectedVideoUri == null && newSegments.isNotEmpty()) {
                    val first = newSegments.first()
                    current.copy(
                        selectedVideoUri = first.uri,
                        metadata = VideoMetadata(first.durationMs, 1920, 1080),
                        editConfig = current.editConfig.copy(
                            trimStartMs = first.trimStartMs,
                            trimEndMs = first.trimEndMs,
                            clips = newSegments
                        ),
                        activeClipIndex = 0
                    )
                } else {
                    current.copy(
                        editConfig = current.editConfig.copy(
                            clips = current.editConfig.clips + newSegments
                        )
                    )
                }
            }
        }
    }

    fun splitActiveClipAtPlayhead() {
        val state = _uiState.value
        val clips = state.editConfig.clips
        val active = clips.getOrNull(state.activeClipIndex) ?: return
        val splitPoint = state.currentPositionMs.coerceIn(
            active.trimStartMs + 500L,
            (active.trimEndMs - 500L).coerceAtLeast(active.trimStartMs + 500L)
        )
        if (splitPoint <= active.trimStartMs + 300L || splitPoint >= active.trimEndMs - 300L) return

        val firstHalf = active.copy(
            label = "${active.label} (A)",
            trimEndMs = splitPoint
        )
        val secondHalf = active.copy(
            id = UUID.randomUUID().toString(),
            label = "${active.label} (B)",
            trimStartMs = splitPoint
        )
        val nextClips = clips.toMutableList().apply {
            removeAt(state.activeClipIndex)
            add(state.activeClipIndex, secondHalf)
            add(state.activeClipIndex, firstHalf)
        }
        _uiState.update {
            it.copy(
                editConfig = it.editConfig.copy(
                    trimStartMs = firstHalf.trimStartMs,
                    trimEndMs = firstHalf.trimEndMs,
                    clips = nextClips
                )
            )
        }
    }

    fun selectClipSegment(index: Int) {
        val clips = _uiState.value.editConfig.clips
        val seg = clips.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                activeClipIndex = index,
                selectedVideoUri = seg.uri,
                metadata = it.metadata.copy(durationMs = seg.durationMs),
                editConfig = it.editConfig.copy(
                    trimStartMs = seg.trimStartMs,
                    trimEndMs = seg.trimEndMs
                ),
                currentPositionMs = seg.trimStartMs
            )
        }
    }

    fun removeClipSegment(index: Int) {
        val clips = _uiState.value.editConfig.clips
        if (clips.size <= 1 || index !in clips.indices) return
        val nextClips = clips.toMutableList().apply { removeAt(index) }
        val nextIdx = index.coerceAtMost(nextClips.lastIndex)
        val active = nextClips[nextIdx]
        _uiState.update {
            it.copy(
                activeClipIndex = nextIdx,
                selectedVideoUri = active.uri,
                metadata = it.metadata.copy(durationMs = active.durationMs),
                editConfig = it.editConfig.copy(
                    trimStartMs = active.trimStartMs,
                    trimEndMs = active.trimEndMs,
                    clips = nextClips
                )
            )
        }
    }

    fun selectTool(tool: VideoToolTab) {
        _uiState.update { it.copy(selectedTool = tool) }
    }

    fun updatePlaybackState(isPlaying: Boolean, positionMs: Long) {
        _uiState.update {
            it.copy(isPlaying = isPlaying, currentPositionMs = positionMs)
        }
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        val duration = _uiState.value.metadata.durationMs
        if (duration <= 0L) return
        val minSpan = minOf(500L, duration)
        val clampedStart = startMs.coerceIn(0L, (duration - minSpan).coerceAtLeast(0L))
        val clampedEnd = endMs.coerceIn((clampedStart + minSpan).coerceAtMost(duration), duration)
        _uiState.update { current ->
            val updatedClips = current.editConfig.clips.mapIndexed { idx, seg ->
                if (idx == current.activeClipIndex) {
                    seg.copy(trimStartMs = clampedStart, trimEndMs = clampedEnd)
                } else {
                    seg
                }
            }
            current.copy(
                editConfig = current.editConfig.copy(
                    trimStartMs = clampedStart,
                    trimEndMs = clampedEnd,
                    clips = updatedClips
                )
            )
        }
    }

    fun nudgeTrimStart(deltaMs: Long) {
        val cfg = _uiState.value.editConfig
        updateTrimRange(cfg.trimStartMs + deltaMs, cfg.trimEndMs)
    }

    fun nudgeTrimEnd(deltaMs: Long) {
        val cfg = _uiState.value.editConfig
        updateTrimRange(cfg.trimStartMs, cfg.trimEndMs + deltaMs)
    }

    fun setTrimStartToPlayhead() {
        val state = _uiState.value
        updateTrimRange(state.currentPositionMs, state.editConfig.trimEndMs)
    }

    fun setTrimEndToPlayhead() {
        val state = _uiState.value
        updateTrimRange(state.editConfig.trimStartMs, state.currentPositionMs)
    }

    fun rotate90() {
        _uiState.update {
            val next = (it.editConfig.rotationDegrees + 90) % 360
            it.copy(editConfig = it.editConfig.copy(rotationDegrees = next))
        }
    }

    fun selectAspectPreset(preset: VideoAspectPreset) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(aspectPreset = preset))
        }
    }

    // Cinematic Studio controls
    fun selectLutPreset(preset: CinematicLutPreset) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(lutPreset = preset))
        }
    }

    fun toggle3dLut(enabled: Boolean) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(use3dLutCube = enabled))
        }
    }

    fun updatePlaybackSpeed(speed: Float) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(playbackSpeed = speed.coerceIn(0.25f, 2.0f)))
        }
    }

    fun selectTransition(style: VideoTransitionStyle) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(transitionStyle = style))
        }
    }

    fun toggleFadeInOut(enabled: Boolean) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(fadeInOutEnabled = enabled))
        }
    }

    fun updateGrading(
        brightness: Float = _uiState.value.editConfig.brightness,
        contrast: Float = _uiState.value.editConfig.contrast,
        saturation: Float = _uiState.value.editConfig.saturation,
        temperature: Float = _uiState.value.editConfig.temperature,
        matteFade: Float = _uiState.value.editConfig.matteFade
    ) {
        _uiState.update {
            it.copy(
                editConfig = it.editConfig.copy(
                    brightness = brightness.coerceIn(-80f, 80f),
                    contrast = contrast.coerceIn(0.5f, 1.8f),
                    saturation = saturation.coerceIn(0f, 2f),
                    temperature = temperature.coerceIn(-1f, 1f),
                    matteFade = matteFade.coerceIn(0f, 1f)
                )
            )
        }
    }

    // Anime & Historical Video Studio controls
    fun selectAnimeStyle(style: AnimeCartoonStyle) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(animeStyle = style))
        }
    }

    fun selectHistoricalPreset(preset: HistoricalEraPreset, applyDefaultTitle: Boolean = true) {
        _uiState.update { current ->
            val nextTitle = if (applyDefaultTitle && preset != HistoricalEraPreset.NONE && current.editConfig.overlayText.isBlank()) {
                preset.defaultBannerTitle
            } else if (preset == HistoricalEraPreset.NONE) {
                current.editConfig.overlayText
            } else {
                current.editConfig.overlayText
            }
            current.copy(
                editConfig = current.editConfig.copy(
                    historicalPreset = preset,
                    overlayText = nextTitle
                )
            )
        }
    }

    fun updateOverlayText(text: String) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(overlayText = text.take(48)))
        }
    }

    fun updateOverlaySubtitle(text: String) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(overlaySubtitle = text.take(64)))
        }
    }

    fun updateOverlayPosition(position: OverlayPosition) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(overlayPosition = position))
        }
    }

    fun updateOverlayColor(colorArgb: Int) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(overlayColorArgb = colorArgb))
        }
    }

    fun toggleMuteOriginalAudio(muted: Boolean) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(muteOriginalAudio = muted))
        }
    }

    fun setBackgroundMusic(uri: Uri?) {
        _uiState.update {
            it.copy(
                editConfig = it.editConfig.copy(
                    backgroundMusicUri = uri,
                    builtInMusic = if (uri != null) BuiltInMusicTrack.NONE else it.editConfig.builtInMusic
                )
            )
        }
    }

    fun selectBuiltInMusic(track: BuiltInMusicTrack) {
        _uiState.update {
            it.copy(
                editConfig = it.editConfig.copy(
                    builtInMusic = track,
                    backgroundMusicUri = if (track != BuiltInMusicTrack.NONE) null else it.editConfig.backgroundMusicUri
                )
            )
        }
    }

    fun selectResolution(resolution: VideoExportResolution) {
        _uiState.update {
            it.copy(editConfig = it.editConfig.copy(resolution = resolution))
        }
    }

    fun startExport(destinationUri: Uri) {
        val state = _uiState.value
        val sourceUri = state.selectedVideoUri ?: return
        _uiState.update { it.copy(exportState = VideoExportState.Exporting(0)) }

        exportManager.startExport(
            sourceUri = sourceUri,
            destinationUri = destinationUri,
            metadata = state.metadata,
            config = state.editConfig,
            onProgress = { pct ->
                _uiState.update { current ->
                    if (current.exportState is VideoExportState.Exporting) {
                        current.copy(exportState = VideoExportState.Exporting(pct))
                    } else {
                        current
                    }
                }
            },
            onSuccess = { bytes ->
                _uiState.update {
                    it.copy(exportState = VideoExportState.Completed(bytes, destinationUri))
                }
            },
            onError = { message ->
                _uiState.update {
                    it.copy(exportState = VideoExportState.Error(message))
                }
            }
        )
    }

    fun cancelExport() {
        exportManager.cancel()
        _uiState.update { it.copy(exportState = VideoExportState.Idle) }
    }

    fun dismissExportBanner() {
        _uiState.update { it.copy(exportState = VideoExportState.Idle) }
    }

    fun resetEdits() {
        exportManager.cancel()
        val duration = _uiState.value.metadata.durationMs
        val primaryUri = _uiState.value.selectedVideoUri
        val baseClip = if (primaryUri != null) {
            listOf(
                VideoClipSegment(
                    id = UUID.randomUUID().toString(),
                    uri = primaryUri,
                    label = "Clip 1",
                    durationMs = duration,
                    trimStartMs = 0L,
                    trimEndMs = duration
                )
            )
        } else {
            emptyList()
        }
        _uiState.update {
            it.copy(
                activeClipIndex = 0,
                editConfig = VideoEditConfig(
                    trimStartMs = 0L,
                    trimEndMs = duration,
                    clips = baseClip
                ),
                exportState = VideoExportState.Idle
            )
        }
    }

    fun buildPreviewVideoEffects() = exportManager.buildVideoEffects(
        config = _uiState.value.editConfig.copy(overlayText = "", overlaySubtitle = ""),
        sourceWidth = _uiState.value.metadata.width,
        sourceHeight = _uiState.value.metadata.height,
        includeResolutionScaling = false
    )

    override fun onCleared() {
        exportManager.cancel()
        super.onCleared()
    }
}
