package com.example.ui.video

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.media.BuiltInMusicTrack
import com.example.data.media.OverlayPosition
import com.example.data.media.VideoAspectPreset
import com.example.data.media.VideoExportResolution
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioEmptyStage
import com.example.ui.components.StudioGradientButton
import com.example.ui.components.StudioToolChip
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatFileSize
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioErrorContainer
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighest
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoEditorScreen(
    modifier: Modifier = Modifier,
    initialTab: VideoToolTab? = null,
    onNavigateBack: () -> Unit = {},
    viewModel: VideoEditorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(initialTab) {
        if (initialTab != null) {
            viewModel.selectTool(initialTab)
        }
    }

    var playerError by remember { mutableStateOf<String?>(null) }
    var isUserScrubbing by remember { mutableStateOf(false) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            playerError = null
            viewModel.onVideoSelected(uri)
        }
    }

    val multiClipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                }
            }
            viewModel.addClipsToMerge(uris)
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            viewModel.setBackgroundMusic(uri)
        }
    }

    val createExportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4")
    ) { destUri: Uri? ->
        if (destUri != null) {
            viewModel.startExport(destUri)
        }
    }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    // Listen to ExoPlayer metadata resolution and playback errors
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    playerError = null
                    val rawDuration = exoPlayer.duration
                    val durMs = if (rawDuration != C.TIME_UNSET && rawDuration > 0L) rawDuration else 0L
                    val vs = exoPlayer.videoSize
                    if (durMs > 0L) {
                        viewModel.onPlayerMetadataResolved(durMs, vs.width, vs.height)
                    }
                    val trimStart = uiState.editConfig.trimStartMs
                    if (trimStart > 0L && exoPlayer.currentPosition < trimStart) {
                        exoPlayer.seekTo(trimStart)
                    }
                }
                viewModel.updatePlaybackState(exoPlayer.isPlaying, exoPlayer.currentPosition.coerceAtLeast(0L))
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                viewModel.updatePlaybackState(isPlaying, exoPlayer.currentPosition.coerceAtLeast(0L))
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val rawDuration = exoPlayer.duration
                    val durMs = if (rawDuration != C.TIME_UNSET && rawDuration > 0L) rawDuration else 0L
                    if (durMs > 0L) {
                        viewModel.onPlayerMetadataResolved(durMs, videoSize.width, videoSize.height)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playerError = error.localizedMessage ?: "Unable to play selected video."
                viewModel.updatePlaybackState(false, exoPlayer.currentPosition.coerceAtLeast(0L))
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    // Load newly selected video URI into ExoPlayer
    LaunchedEffect(uiState.selectedVideoUri) {
        val uri = uiState.selectedVideoUri
        if (uri != null) {
            playerError = null
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }

    // Sync mute state
    LaunchedEffect(uiState.editConfig.muteOriginalAudio) {
        exoPlayer.volume = if (uiState.editConfig.muteOriginalAudio) 0f else 1f
    }

    // Sync slow-motion / speed playback rate
    LaunchedEffect(uiState.editConfig.playbackSpeed) {
        try {
            exoPlayer.playbackParameters = PlaybackParameters(uiState.editConfig.playbackSpeed)
        } catch (_: Throwable) {
        }
    }

    // Sync Media3 video shader effects (LUTs, grading, anime, historical) into live preview
    LaunchedEffect(
        uiState.editConfig.lutPreset,
        uiState.editConfig.use3dLutCube,
        uiState.editConfig.animeStyle,
        uiState.editConfig.historicalPreset,
        uiState.editConfig.brightness,
        uiState.editConfig.contrast,
        uiState.editConfig.saturation,
        uiState.editConfig.temperature,
        uiState.editConfig.matteFade
    ) {
        if (uiState.selectedVideoUri != null) {
            try {
                exoPlayer.setVideoEffects(viewModel.buildPreviewVideoEffects())
            } catch (_: Throwable) {
            }
        }
    }

    // Sync playback position & loop within trim bounds only while actively playing (never fight scrubbing)
    LaunchedEffect(
        exoPlayer,
        uiState.selectedVideoUri,
        uiState.editConfig.trimStartMs,
        uiState.editConfig.trimEndMs
    ) {
        while (true) {
            if (uiState.selectedVideoUri != null) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val trimStart = uiState.editConfig.trimStartMs
                val trimEnd = uiState.editConfig.trimEndMs
                if (!isUserScrubbing &&
                    exoPlayer.isPlaying &&
                    exoPlayer.playbackState == Player.STATE_READY &&
                    trimEnd > trimStart &&
                    pos >= trimEnd
                ) {
                    exoPlayer.seekTo(trimStart)
                }
                if (!isUserScrubbing) {
                    viewModel.updatePlaybackState(exoPlayer.isPlaying, exoPlayer.currentPosition.coerceAtLeast(0L))
                }
            }
            delay(100L)
        }
    }

    // Pause on lifecycle background, release on dispose
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    val togglePlayPause = {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            val trimStart = uiState.editConfig.trimStartMs
            val trimEnd = uiState.editConfig.trimEndMs
            if (exoPlayer.currentPosition < trimStart || (trimEnd > trimStart && exoPlayer.currentPosition >= trimEnd)) {
                exoPlayer.seekTo(trimStart)
            }
            exoPlayer.play()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Toolbar
        VideoStudioTopBar(
            hasVideo = uiState.selectedVideoUri != null,
            onBackClick = onNavigateBack,
            onImportClick = {
                videoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            },
            onResetClick = { viewModel.resetEdits() }
        )

        val visibleError = playerError ?: uiState.loadError
        if (visibleError != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_error_banner"),
                shape = RoundedCornerShape(14.dp),
                color = StudioErrorContainer,
                border = BorderStroke(1.dp, StudioError)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StudioError)
                    Text(
                        text = visibleError,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    ) {
                        Text("Pick Another", color = CyanSpark)
                    }
                }
            }
        }

        if (uiState.selectedVideoUri == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                StudioEmptyStage(
                    icon = Icons.Rounded.VideoLibrary,
                    title = stringResource(R.string.video_empty_title),
                    subtitle = stringResource(R.string.video_empty_subtitle),
                    actionLabel = stringResource(R.string.action_pick_video),
                    onActionClick = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    accentColor = SapphireBlue,
                    testTag = "import_video_button"
                )
            }
        } else {
            // Live Video Preview Stage
            VideoPreviewViewport(
                exoPlayer = exoPlayer,
                uiState = uiState,
                onTogglePlayPause = togglePlayPause,
                onSeekTo = { posMs ->
                    isUserScrubbing = true
                    exoPlayer.seekTo(posMs)
                    viewModel.updatePlaybackState(exoPlayer.isPlaying, posMs)
                },
                onSeekFinished = {
                    isUserScrubbing = false
                },
                onToggleMute = { viewModel.toggleMuteOriginalAudio(!uiState.editConfig.muteOriginalAudio) }
            )

            // Tool Tab Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VideoToolTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        VideoToolTab.TRIM -> Icons.Rounded.ContentCut
                        VideoToolTab.CLIPS -> Icons.Rounded.Layers
                        VideoToolTab.FRAME -> Icons.Rounded.Refresh
                        VideoToolTab.CINEMA -> Icons.Rounded.MovieFilter
                        VideoToolTab.STYLE -> Icons.Rounded.FilterVintage
                        VideoToolTab.OVERLAY -> Icons.Rounded.TextFields
                        VideoToolTab.AUDIO -> Icons.Rounded.MusicNote
                        VideoToolTab.EXPORT -> Icons.Rounded.Download
                    }
                    StudioToolChip(
                        label = tab.label,
                        selected = uiState.selectedTool == tab,
                        onClick = { viewModel.selectTool(tab) },
                        icon = icon,
                        accentColor = SapphireBlue,
                        testTag = "video_tab_${tab.name.lowercase()}"
                    )
                }
            }

            // Tool Inspector Panel
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(20.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioOutline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (uiState.selectedTool) {
                        VideoToolTab.TRIM -> VideoTrimPanel(
                            uiState = uiState,
                            onTrimChange = { s, e ->
                                isUserScrubbing = true
                                val prevStart = uiState.editConfig.trimStartMs
                                viewModel.updateTrimRange(s, e)
                                val previewTarget = if (s != prevStart) s else e
                                exoPlayer.seekTo(previewTarget)
                            },
                            onTrimChangeFinished = {
                                isUserScrubbing = false
                            },
                            onNudgeStart = { delta ->
                                viewModel.nudgeTrimStart(delta)
                                exoPlayer.seekTo(viewModel.uiState.value.editConfig.trimStartMs)
                            },
                            onNudgeEnd = { delta ->
                                viewModel.nudgeTrimEnd(delta)
                                exoPlayer.seekTo(viewModel.uiState.value.editConfig.trimEndMs)
                            },
                            onSetInAtPlayhead = {
                                viewModel.updatePlaybackState(exoPlayer.isPlaying, exoPlayer.currentPosition.coerceAtLeast(0L))
                                viewModel.setTrimStartToPlayhead()
                            },
                            onSetOutAtPlayhead = {
                                viewModel.updatePlaybackState(exoPlayer.isPlaying, exoPlayer.currentPosition.coerceAtLeast(0L))
                                viewModel.setTrimEndToPlayhead()
                            }
                        )
                        VideoToolTab.CLIPS -> VideoClipsPanel(
                            clips = uiState.editConfig.clips,
                            activeIndex = uiState.activeClipIndex,
                            onSplitAtPlayhead = {
                                viewModel.updatePlaybackState(exoPlayer.isPlaying, exoPlayer.currentPosition.coerceAtLeast(0L))
                                viewModel.splitActiveClipAtPlayhead()
                            },
                            onAddClipsClick = {
                                multiClipPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onSelectClip = { viewModel.selectClipSegment(it) },
                            onRemoveClip = { viewModel.removeClipSegment(it) }
                        )
                        VideoToolTab.FRAME -> VideoFramePanel(
                            rotationDegrees = uiState.editConfig.rotationDegrees,
                            aspectPreset = uiState.editConfig.aspectPreset,
                            onRotate90 = { viewModel.rotate90() },
                            onSelectAspect = { viewModel.selectAspectPreset(it) }
                        )
                        VideoToolTab.CINEMA -> VideoCinemaPanel(
                            config = uiState.editConfig,
                            onSelectLut = { viewModel.selectLutPreset(it) },
                            onToggle3dLut = { viewModel.toggle3dLut(it) },
                            onSpeedChange = { viewModel.updatePlaybackSpeed(it) },
                            onSelectTransition = { viewModel.selectTransition(it) },
                            onToggleFade = { viewModel.toggleFadeInOut(it) },
                            onGradingChange = { b, c, s, temp, matte ->
                                viewModel.updateGrading(b, c, s, temp, matte)
                            }
                        )
                        VideoToolTab.STYLE -> VideoAnimeAndHistoricalPanel(
                            config = uiState.editConfig,
                            onSelectAnime = { viewModel.selectAnimeStyle(it) },
                            onSelectHistorical = { viewModel.selectHistoricalPreset(it) },
                            onTitleChange = { viewModel.updateOverlayText(it) }
                        )
                        VideoToolTab.OVERLAY -> VideoOverlayPanel(
                            text = uiState.editConfig.overlayText,
                            position = uiState.editConfig.overlayPosition,
                            colorArgb = uiState.editConfig.overlayColorArgb,
                            onTextChange = { viewModel.updateOverlayText(it) },
                            onPositionChange = { viewModel.updateOverlayPosition(it) },
                            onColorChange = { viewModel.updateOverlayColor(it) }
                        )
                        VideoToolTab.AUDIO -> VideoAudioPanel(
                            muteOriginal = uiState.editConfig.muteOriginalAudio,
                            musicUri = uiState.editConfig.backgroundMusicUri,
                            builtInMusic = uiState.editConfig.builtInMusic,
                            onToggleMute = { viewModel.toggleMuteOriginalAudio(it) },
                            onPickMusic = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            onClearMusic = { viewModel.setBackgroundMusic(null) },
                            onSelectBuiltIn = { viewModel.selectBuiltInMusic(it) }
                        )
                        VideoToolTab.EXPORT -> VideoExportPanel(
                            uiState = uiState,
                            onSelectResolution = { viewModel.selectResolution(it) },
                            onExportClick = {
                                exoPlayer.pause()
                                val resTag = if (uiState.editConfig.resolution == VideoExportResolution.FHD_1080P) {
                                    "1080p"
                                } else {
                                    "720p"
                                }
                                createExportDocLauncher.launch("ProEdit_${resTag}_${System.currentTimeMillis()}.mp4")
                            },
                            onCancelExport = { viewModel.cancelExport() },
                            onDismissStatus = { viewModel.dismissExportBanner() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoStudioTopBar(
    hasVideo: Boolean,
    onBackClick: () -> Unit,
    onImportClick: () -> Unit,
    onResetClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.testTag("video_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Studio",
                    tint = TextPrimary
                )
            }
            Text(
                text = stringResource(R.string.section_video_editor),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (hasVideo) {
                IconButton(
                    onClick = onResetClick,
                    modifier = Modifier.testTag("video_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset video edits",
                        tint = TextSecondary
                    )
                }
            }
            OutlinedButton(
                onClick = onImportClick,
                border = BorderStroke(1.dp, SapphireBlue.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("change_video_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = SapphireBlue,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (hasVideo) "Change" else "Import",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPreviewViewport(
    exoPlayer: ExoPlayer,
    uiState: VideoEditorUiState,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onToggleMute: () -> Unit
) {
    val currentToggle by rememberUpdatedState(onTogglePlayPause)
    val rotatedSwapped = uiState.editConfig.rotationDegrees % 180 != 0
    val naturalRatio = if (uiState.metadata.width > 0 && uiState.metadata.height > 0) {
        uiState.metadata.width.toFloat() / uiState.metadata.height.toFloat()
    } else {
        16f / 9f
    }
    val effectiveNaturalRatio = if (rotatedSwapped) 1f / naturalRatio else naturalRatio
    val previewAspect = uiState.editConfig.aspectPreset.ratio ?: effectiveNaturalRatio
    val duration = uiState.metadata.durationMs.coerceAtLeast(1L)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.Black,
        border = BorderStroke(1.dp, StudioOutline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .padding(8.dp)
                        .aspectRatio(previewAspect.coerceIn(0.45f, 2.4f), matchHeightConstraintsFirst = previewAspect < 1.2f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(R.layout.video_player_view, FrameLayout(ctx), false) as PlayerView).apply {
                                useController = false
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                player = exoPlayer
                                setOnClickListener { currentToggle() }
                            }
                        },
                        update = { view ->
                            if (view.player !== exoPlayer) {
                                view.player = exoPlayer
                            }
                            view.resizeMode = if (uiState.editConfig.aspectPreset != VideoAspectPreset.ORIGINAL) {
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            } else {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .layout { measurable, constraints ->
                                if (rotatedSwapped && constraints.hasBoundedWidth && constraints.hasBoundedHeight) {
                                    val w = constraints.maxWidth
                                    val h = constraints.maxHeight
                                    val placeable = measurable.measure(Constraints.fixed(width = h, height = w))
                                    layout(w, h) {
                                        placeable.place((w - placeable.width) / 2, (h - placeable.height) / 2)
                                    }
                                } else {
                                    val placeable = measurable.measure(constraints)
                                    layout(placeable.width, placeable.height) {
                                        placeable.place(0, 0)
                                    }
                                }
                            }
                            .graphicsLayer {
                                rotationZ = uiState.editConfig.rotationDegrees.toFloat()
                            }
                    )

                    // Live text overlay preview
                    val overlayText = uiState.editConfig.overlayText.trim()
                    if (overlayText.isNotEmpty()) {
                        val align = when (uiState.editConfig.overlayPosition) {
                            OverlayPosition.TOP -> Alignment.TopCenter
                            OverlayPosition.CENTER -> Alignment.Center
                            OverlayPosition.BOTTOM -> Alignment.BottomCenter
                        }
                        Surface(
                            modifier = Modifier
                                .align(align)
                                .padding(12.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianVoid.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = overlayText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(uiState.editConfig.overlayColorArgb),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (uiState.isLoadingMetadata) {
                        CircularProgressIndicator(color = SapphireBlue)
                    }
                }

                // Floating play button when paused
                if (!uiState.isPlaying && !uiState.isLoadingMetadata) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianVoid.copy(alpha = 0.74f),
                        border = BorderStroke(1.dp, SapphireBlue.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("video_play_pause_overlay")
                            .clickable(onClick = onTogglePlayPause)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play video",
                                tint = TextPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }

            // Transport bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurfaceElevated)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("video_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                        tint = TextPrimary
                    )
                }

                Text(
                    text = formatDurationMs(uiState.currentPositionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanSpark
                )

                Slider(
                    value = uiState.currentPositionMs.toFloat().coerceIn(0f, duration.toFloat()),
                    onValueChange = { onSeekTo(it.toLong()) },
                    onValueChangeFinished = onSeekFinished,
                    valueRange = 0f..duration.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = SapphireBlue,
                        activeTrackColor = SapphireBlue,
                        inactiveTrackColor = StudioSurfaceHighest
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("video_seek_slider")
                )

                Text(
                    text = formatDurationMs(duration),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("video_mute_button")
                ) {
                    Icon(
                        imageVector = if (uiState.editConfig.muteOriginalAudio) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = "Toggle original audio",
                        tint = if (uiState.editConfig.muteOriginalAudio) StudioError else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoTrimPanel(
    uiState: VideoEditorUiState,
    onTrimChange: (Long, Long) -> Unit,
    onTrimChangeFinished: () -> Unit,
    onNudgeStart: (Long) -> Unit,
    onNudgeEnd: (Long) -> Unit,
    onSetInAtPlayhead: () -> Unit,
    onSetOutAtPlayhead: () -> Unit
) {
    val totalMs = uiState.metadata.durationMs.coerceAtLeast(1000L)
    val startMs = uiState.editConfig.trimStartMs.coerceIn(0L, totalMs)
    val endMs = uiState.editConfig.trimEndMs.coerceIn(startMs, totalMs)
    val clipDuration = (endMs - startMs).coerceAtLeast(0L)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Trim Range",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        StudioBadge(
            text = "Selected ${formatDurationMs(clipDuration)}",
            accentColor = CyanSpark
        )
    }

    RangeSlider(
        value = startMs.toFloat()..endMs.toFloat(),
        onValueChange = { range ->
            onTrimChange(range.start.toLong(), range.endInclusive.toLong())
        },
        onValueChangeFinished = onTrimChangeFinished,
        valueRange = 0f..totalMs.toFloat(),
        colors = SliderDefaults.colors(
            thumbColor = ElectricViolet,
            activeTrackColor = ElectricViolet,
            inactiveTrackColor = StudioSurfaceHighest
        ),
        modifier = Modifier.testTag("video_trim_slider")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TrimPointCard(
            label = "IN POINT",
            timeText = formatDurationMs(startMs),
            onMinus = { onNudgeStart(-500L) },
            onPlus = { onNudgeStart(500L) },
            onSetAtPlayhead = onSetInAtPlayhead,
            setLabel = "Set In",
            minusTag = "trim_start_minus_button",
            plusTag = "trim_start_plus_button",
            setTag = "trim_set_in_button",
            modifier = Modifier.weight(1f)
        )
        TrimPointCard(
            label = "OUT POINT",
            timeText = formatDurationMs(endMs),
            onMinus = { onNudgeEnd(-500L) },
            onPlus = { onNudgeEnd(500L) },
            onSetAtPlayhead = onSetOutAtPlayhead,
            setLabel = "Set Out",
            minusTag = "trim_end_minus_button",
            plusTag = "trim_end_plus_button",
            setTag = "trim_set_out_button",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TrimPointCard(
    label: String,
    timeText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onSetAtPlayhead: () -> Unit,
    setLabel: String,
    minusTag: String,
    plusTag: String,
    setTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioOutlineSubtle)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(timeText, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedButton(
                    onClick = onMinus,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    border = BorderStroke(1.dp, StudioOutline),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .testTag(minusTag)
                ) {
                    Text("-0.5s", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onPlus,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    border = BorderStroke(1.dp, StudioOutline),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .testTag(plusTag)
                ) {
                    Text("+0.5s", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
            }
            OutlinedButton(
                onClick = onSetAtPlayhead,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                border = BorderStroke(1.dp, SapphireBlue.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .testTag(setTag)
            ) {
                Text(setLabel, style = MaterialTheme.typography.labelSmall, color = CyanSpark)
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VideoFramePanel(
    rotationDegrees: Int,
    aspectPreset: VideoAspectPreset,
    onRotate90: () -> Unit,
    onSelectAspect: (VideoAspectPreset) -> Unit
) {
    Text(
        text = "Crop Aspect & Orientation",
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Rotation: ${rotationDegrees}°",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        StudioToolChip(
            label = "Rotate 90°",
            selected = rotationDegrees != 0,
            onClick = onRotate90,
            icon = Icons.AutoMirrored.Rounded.RotateRight,
            accentColor = ElectricViolet,
            testTag = "video_rotate_button"
        )
    }

    Text(
        text = "Aspect Ratio Crop",
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary
    )

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VideoAspectPreset.entries.forEach { preset ->
            StudioToolChip(
                label = preset.label,
                selected = aspectPreset == preset,
                onClick = { onSelectAspect(preset) },
                accentColor = SapphireBlue,
                testTag = "video_aspect_${preset.name.lowercase()}"
            )
        }
    }
}

@Composable
private fun VideoOverlayPanel(
    text: String,
    position: OverlayPosition,
    colorArgb: Int,
    onTextChange: (String) -> Unit,
    onPositionChange: (OverlayPosition) -> Unit,
    onColorChange: (Int) -> Unit
) {
    Text(
        text = "Burned-In Text Overlay",
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary
    )

    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        label = { Text("Title or watermark text") },
        placeholder = { Text("e.g. Shot on ProEdit Studio") },
        singleLine = true,
        trailingIcon = {
            if (text.isNotEmpty()) {
                IconButton(onClick = { onTextChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear overlay text")
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricViolet,
            unfocusedBorderColor = StudioOutline,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_overlay_input")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OverlayPosition.entries.forEach { pos ->
            StudioToolChip(
                label = pos.label,
                selected = position == pos,
                onClick = { onPositionChange(pos) },
                accentColor = ElectricViolet,
                modifier = Modifier.weight(1f)
            )
        }
    }

    val swatches = listOf(
        Color.White,
        Color(0xFFC084FC),
        Color(0xFF38BDF8),
        Color(0xFFFACC15),
        Color(0xFFF43F5E)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Color", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        swatches.forEach { swatch ->
            val selected = colorArgb == swatch.toArgb()
            Surface(
                shape = CircleShape,
                color = swatch,
                border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) CyanSpark else StudioOutline),
                modifier = Modifier
                    .size(34.dp)
                    .clickable { onColorChange(swatch.toArgb()) }
            ) {}
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VideoAudioPanel(
    muteOriginal: Boolean,
    musicUri: Uri?,
    builtInMusic: BuiltInMusicTrack,
    onToggleMute: (Boolean) -> Unit,
    onPickMusic: () -> Unit,
    onClearMusic: () -> Unit,
    onSelectBuiltIn: (BuiltInMusicTrack) -> Unit
) {
    Text(
        text = "Audio & Music Track",
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Mute Original Video Audio", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text("Silence source mic audio in exported clip", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = muteOriginal,
            onCheckedChange = onToggleMute,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricViolet
            ),
            modifier = Modifier.testTag("video_mute_switch")
        )
    }

    Text(
        text = "Free Built-In Royalty-Free Tracks",
        style = MaterialTheme.typography.labelLarge,
        color = TextPrimary
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BuiltInMusicTrack.entries.forEach { track ->
            StudioToolChip(
                label = track.title,
                selected = builtInMusic == track && musicUri == null,
                onClick = { onSelectBuiltIn(track) },
                icon = Icons.Rounded.MusicNote,
                accentColor = ElectricViolet,
                testTag = "video_builtin_music_${track.id}"
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioOutlineSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = CyanSpark)
                Column {
                    Text(
                        text = if (musicUri != null) "Custom Music Attached" else "Import Device Audio",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = musicUri?.lastPathSegment ?: "Optional MP3 / AAC / WAV soundtrack",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (musicUri != null) {
                TextButton(onClick = onClearMusic) {
                    Text("Remove", color = StudioError)
                }
            } else {
                StudioToolChip(
                    label = "Pick Audio",
                    selected = false,
                    onClick = onPickMusic,
                    accentColor = CyanSpark,
                    testTag = "video_pick_audio_button"
                )
            }
        }
    }
}

@Composable
private fun VideoExportPanel(
    uiState: VideoEditorUiState,
    onSelectResolution: (VideoExportResolution) -> Unit,
    onExportClick: () -> Unit,
    onCancelExport: () -> Unit,
    onDismissStatus: () -> Unit
) {
    Text(
        text = "Export MP4 (Media3 Transformer)",
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        VideoExportResolution.entries.forEach { res ->
            StudioToolChip(
                label = res.label,
                selected = uiState.editConfig.resolution == res,
                onClick = { onSelectResolution(res) },
                accentColor = ElectricViolet,
                modifier = Modifier.weight(1f),
                testTag = "export_res_${res.heightPx}"
            )
        }
    }

    when (val exportState = uiState.exportState) {
        is VideoExportState.Exporting -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, SapphireBlue)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Rendering MP4…", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text("${exportState.progressPercent}%", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                    }
                    LinearProgressIndicator(
                        progress = { exportState.progressPercent / 100f },
                        color = ElectricViolet,
                        trackColor = StudioSurfaceHighest,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = onCancelExport,
                        border = BorderStroke(1.dp, StudioError),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.video_export_cancel), color = StudioError)
                    }
                }
            }
        }
        is VideoExportState.Completed -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = StudioSuccess.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StudioSuccess)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioSuccess)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Export Complete", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text(
                            "Saved ${formatFileSize(exportState.bytesWritten)} MP4 to your chosen folder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismissStatus) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = TextSecondary)
                    }
                }
            }
        }
        is VideoExportState.Error -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = StudioErrorContainer,
                border = BorderStroke(1.dp, StudioError)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StudioError)
                    Text(
                        text = exportState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissStatus) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = TextSecondary)
                    }
                }
            }
        }
        VideoExportState.Idle -> Unit
    }

    if (uiState.exportState !is VideoExportState.Exporting) {
        StudioGradientButton(
            text = stringResource(R.string.video_export_action),
            onClick = onExportClick,
            icon = Icons.Rounded.Download,
            brush = Brush.horizontalGradient(listOf(ElectricViolet, SapphireBlue)),
            testTag = "export_video_button"
        )
    }
}
