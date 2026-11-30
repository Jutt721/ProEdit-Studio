package com.example.ui.shorts

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.media.BuiltInMusicTrack
import com.example.data.media.CinematicLutPreset
import com.example.data.media.EffectTierBadge
import com.example.data.media.OverlayPosition
import com.example.data.media.ShortsAspectFormat
import com.example.data.media.ShortsCategory
import com.example.data.media.ShortsTemplateCatalog
import com.example.data.media.VideoExportResolution
import com.example.data.media.VideoTransitionStyle
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioGradientButton
import com.example.ui.components.StudioLabeledSlider
import com.example.ui.components.StudioToolChip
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
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun ShortsCreatorScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    viewModel: ShortsCreatorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val multiPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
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
            viewModel.onPhotoSlidesSelected(uris)
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            viewModel.onVideoSelected(uri)
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            viewModel.setCustomMusicUri(uri)
        }
    }

    val exportDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4")
    ) { destUri ->
        if (destUri != null) {
            viewModel.startExport(destUri)
        }
    }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    LaunchedEffect(uiState.videoUri, uiState.isPreviewPlaying) {
        val vUri = uiState.videoUri
        if (vUri != null) {
            if (exoPlayer.currentMediaItem?.localConfiguration?.uri != vUri) {
                exoPlayer.setMediaItem(MediaItem.fromUri(vUri))
                exoPlayer.prepare()
            }
            exoPlayer.playWhenReady = uiState.isPreviewPlaying
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }

    // Auto-cycle photo slideshow preview when playing
    LaunchedEffect(uiState.photoSlides, uiState.isPreviewPlaying, uiState.slideDurationMs) {
        if (uiState.photoSlides.size > 1 && uiState.isPreviewPlaying) {
            while (true) {
                delay(uiState.slideDurationMs)
                viewModel.advancePreviewSlide()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("shorts_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Studio", tint = TextPrimary)
                }
                Column {
                    Text("Shorts & Reels Studio", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "${uiState.selectedTemplate.name} • ${uiState.aspectFormat.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanSpark
                    )
                }
            }
            StudioBadge(text = "FREE TEMPLATES", accentColor = StudioSuccess)
        }

        // Live Reel Canvas Preview
        ShortsPreviewStage(
            uiState = uiState,
            exoPlayer = exoPlayer,
            onPickPhotos = {
                multiPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onPickVideo = {
                videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onTogglePlay = { viewModel.togglePreviewPlayback() }
        )

        // Tool Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShortsToolTab.entries.forEach { tab ->
                val icon = when (tab) {
                    ShortsToolTab.TEMPLATES -> Icons.Rounded.AutoAwesome
                    ShortsToolTab.MEDIA -> Icons.Rounded.PhotoLibrary
                    ShortsToolTab.TEXT -> Icons.Rounded.TextFields
                    ShortsToolTab.MUSIC -> Icons.Rounded.MusicNote
                    ShortsToolTab.EXPORT -> Icons.Rounded.Download
                }
                StudioToolChip(
                    label = tab.label,
                    selected = uiState.selectedTool == tab,
                    onClick = { viewModel.selectTool(tab) },
                    icon = icon,
                    accentColor = ElectricViolet,
                    testTag = "shorts_tab_${tab.name.lowercase()}"
                )
            }
        }

        // Inspector Card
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
                    ShortsToolTab.TEMPLATES -> ShortsTemplatesPanel(
                        uiState = uiState,
                        onSelectCategory = { viewModel.selectCategory(it) },
                        onSelectTemplate = { viewModel.applyTemplate(it) }
                    )
                    ShortsToolTab.MEDIA -> ShortsMediaFormatPanel(
                        uiState = uiState,
                        onSelectAspect = { viewModel.selectAspectFormat(it) },
                        onPickPhotos = {
                            multiPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onPickVideo = {
                            videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }
                    )
                    ShortsToolTab.TEXT -> ShortsTextAndGradePanel(
                        uiState = uiState,
                        onHeadlineChange = { viewModel.updateHeadline(it) },
                        onSubheadlineChange = { viewModel.updateSubheadline(it) },
                        onPositionChange = { viewModel.updateOverlayPosition(it) },
                        onColorChange = { viewModel.updateTextColor(it) },
                        onSelectLut = { viewModel.selectLut(it) }
                    )
                    ShortsToolTab.MUSIC -> ShortsMusicAndMotionPanel(
                        uiState = uiState,
                        onSelectTransition = { viewModel.selectTransition(it) },
                        onDurationChange = { viewModel.updateSlideDuration(it) },
                        onSelectBuiltIn = { viewModel.selectBuiltInMusic(it) },
                        onPickCustomMusic = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        onClearCustomMusic = { viewModel.setCustomMusicUri(null) }
                    )
                    ShortsToolTab.EXPORT -> ShortsExportPanel(
                        uiState = uiState,
                        onSelectResolution = { viewModel.selectResolution(it) },
                        onExportClick = {
                            val tag = if (uiState.resolution == VideoExportResolution.FHD_1080P) "1080p" else "720p"
                            exportDocLauncher.launch("ProEdit_Short_${tag}_${System.currentTimeMillis()}.mp4")
                        },
                        onCancelExport = { viewModel.cancelExport() },
                        onDismissStatus = { viewModel.dismissExportStatus() }
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ShortsPreviewStage(
    uiState: ShortsCreatorUiState,
    exoPlayer: ExoPlayer,
    onPickPhotos: () -> Unit,
    onPickVideo: () -> Unit,
    onTogglePlay: () -> Unit
) {
    val zoomScale by animateFloatAsState(
        targetValue = if (uiState.isPreviewPlaying && uiState.transitionStyle != VideoTransitionStyle.NONE) 1.07f else 1.0f,
        animationSpec = tween(durationMillis = 1200),
        label = "shorts_zoom"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(212.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.Black,
        border = BorderStroke(1.dp, StudioOutline)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .padding(10.dp)
                    .aspectRatio(uiState.aspectFormat.ratio, matchHeightConstraintsFirst = uiState.aspectFormat.ratio <= 1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(ElectricViolet.copy(alpha = 0.25f), ObsidianVoid)
                        )
                    )
                    .clickable(enabled = uiState.hasMedia, onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                val activePhoto = uiState.photoSlides.getOrNull(uiState.activeSlideIndex)
                if (uiState.videoUri != null) {
                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(R.layout.video_player_view, FrameLayout(ctx), false) as PlayerView).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                player = exoPlayer
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (activePhoto != null) {
                    AsyncImage(
                        model = activePhoto,
                        contentDescription = "Shorts slide preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                            }
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = ElectricViolet,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Add Photos or Video",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioToolChip(
                                label = "Photos",
                                selected = true,
                                onClick = onPickPhotos,
                                icon = Icons.Rounded.PhotoLibrary,
                                accentColor = ElectricViolet,
                                testTag = "shorts_import_photos_button"
                            )
                            StudioToolChip(
                                label = "Video",
                                selected = false,
                                onClick = onPickVideo,
                                icon = Icons.Rounded.VideoLibrary,
                                accentColor = SapphireBlue,
                                testTag = "shorts_import_video_button"
                            )
                        }
                    }
                }

                // Template Text Overlay Preview
                val headline = uiState.headlineText.trim()
                val sub = uiState.subheadlineText.trim()
                if (headline.isNotEmpty() || sub.isNotEmpty()) {
                    val align = when (uiState.overlayPosition) {
                        OverlayPosition.TOP -> Alignment.TopCenter
                        OverlayPosition.CENTER -> Alignment.Center
                        OverlayPosition.BOTTOM -> Alignment.BottomCenter
                    }
                    Surface(
                        modifier = Modifier
                            .align(align)
                            .padding(10.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianVoid.copy(alpha = 0.72f)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            if (headline.isNotEmpty()) {
                                Text(
                                    text = headline,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(uiState.textColorArgb),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (sub.isNotEmpty()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.hasMedia) {
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .background(ObsidianVoid.copy(alpha = 0.75f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (uiState.isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (uiState.isPreviewPlaying) "Pause preview" else "Play preview",
                        tint = TextPrimary
                    )
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortsTemplatesPanel(
    uiState: ShortsCreatorUiState,
    onSelectCategory: (ShortsCategory) -> Unit,
    onSelectTemplate: (com.example.data.media.ShortsTemplate) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Template Categories", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        StudioBadge(text = EffectTierBadge.FREE_LOCAL.label, accentColor = StudioSuccess)
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ShortsCategory.entries.forEach { category ->
            StudioToolChip(
                label = category.displayName,
                selected = uiState.selectedCategory == category,
                onClick = { onSelectCategory(category) },
                accentColor = ElectricViolet,
                testTag = "shorts_cat_${category.name.lowercase()}"
            )
        }
    }

    val templates = ShortsTemplateCatalog.allTemplates.filter { it.category == uiState.selectedCategory }
    templates.forEach { tpl ->
        val selected = uiState.selectedTemplate.id == tpl.id
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelectTemplate(tpl) }
                .testTag("shorts_template_${tpl.id}"),
            shape = RoundedCornerShape(14.dp),
            color = if (selected) ElectricViolet.copy(alpha = 0.16f) else StudioSurfaceElevated,
            border = BorderStroke(1.dp, if (selected) ElectricViolet else StudioOutlineSubtle)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(tpl.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Text(
                        "${tpl.defaultAspect.label} • ${tpl.lutPreset.displayName} • ${tpl.recommendedMusic.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                StudioBadge(text = "FREE", accentColor = StudioSuccess)
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortsMediaFormatPanel(
    uiState: ShortsCreatorUiState,
    onSelectAspect: (ShortsAspectFormat) -> Unit,
    onPickPhotos: () -> Unit,
    onPickVideo: () -> Unit
) {
    Text("Aspect Format", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ShortsAspectFormat.entries.forEach { format ->
            StudioToolChip(
                label = format.label,
                selected = uiState.aspectFormat == format,
                onClick = { onSelectAspect(format) },
                accentColor = SapphireBlue,
                testTag = "shorts_aspect_${format.name.lowercase()}"
            )
        }
    }

    Text("Import Media via Photo Picker", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StudioToolChip(
            label = "Photo Slideshow (${uiState.photoSlides.size})",
            selected = uiState.photoSlides.isNotEmpty(),
            onClick = onPickPhotos,
            icon = Icons.Rounded.PhotoLibrary,
            accentColor = ElectricViolet,
            modifier = Modifier.weight(1f),
            testTag = "shorts_panel_pick_photos"
        )
        StudioToolChip(
            label = if (uiState.videoUri != null) "Video Loaded" else "Pick Video",
            selected = uiState.videoUri != null,
            onClick = onPickVideo,
            icon = Icons.Rounded.VideoLibrary,
            accentColor = CyanSpark,
            modifier = Modifier.weight(1f),
            testTag = "shorts_panel_pick_video"
        )
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortsTextAndGradePanel(
    uiState: ShortsCreatorUiState,
    onHeadlineChange: (String) -> Unit,
    onSubheadlineChange: (String) -> Unit,
    onPositionChange: (OverlayPosition) -> Unit,
    onColorChange: (Int) -> Unit,
    onSelectLut: (CinematicLutPreset) -> Unit
) {
    Text("Editable Reel Titles", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    OutlinedTextField(
        value = uiState.headlineText,
        onValueChange = onHeadlineChange,
        label = { Text("Main Headline") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricViolet,
            unfocusedBorderColor = StudioOutline,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shorts_headline_input")
    )
    OutlinedTextField(
        value = uiState.subheadlineText,
        onValueChange = onSubheadlineChange,
        label = { Text("Subtitle / Quote") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SapphireBlue,
            unfocusedBorderColor = StudioOutline,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shorts_subheadline_input")
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OverlayPosition.entries.forEach { pos ->
            StudioToolChip(
                label = pos.label,
                selected = uiState.overlayPosition == pos,
                onClick = { onPositionChange(pos) },
                accentColor = ElectricViolet,
                modifier = Modifier.weight(1f)
            )
        }
    }

    val swatches = listOf(Color.White, Color(0xFFC084FC), Color(0xFF38BDF8), Color(0xFFFDE047), Color(0xFFE5B84B))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Text Color", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        swatches.forEach { sw ->
            val selected = uiState.textColorArgb == sw.toArgb()
            Surface(
                shape = CircleShape,
                color = sw,
                border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) CyanSpark else StudioOutline),
                modifier = Modifier
                    .size(32.dp)
                    .clickable { onColorChange(sw.toArgb()) }
            ) {}
        }
    }

    Text("Color LUT Look", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CinematicLutPreset.entries.forEach { lut ->
            StudioToolChip(
                label = lut.displayName,
                selected = uiState.lutPreset == lut,
                onClick = { onSelectLut(lut) },
                accentColor = SapphireBlue
            )
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortsMusicAndMotionPanel(
    uiState: ShortsCreatorUiState,
    onSelectTransition: (VideoTransitionStyle) -> Unit,
    onDurationChange: (Long) -> Unit,
    onSelectBuiltIn: (BuiltInMusicTrack) -> Unit,
    onPickCustomMusic: () -> Unit,
    onClearCustomMusic: () -> Unit
) {
    Text("Slide & Clip Transitions", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VideoTransitionStyle.entries.forEach { tr ->
            StudioToolChip(
                label = tr.displayName,
                selected = uiState.transitionStyle == tr,
                onClick = { onSelectTransition(tr) },
                accentColor = CyanSpark
            )
        }
    }

    if (uiState.videoUri == null) {
        StudioLabeledSlider(
            label = "Duration Per Photo Slide",
            valueText = String.format(Locale.US, "%.1fs", uiState.slideDurationMs / 1000f),
            value = uiState.slideDurationMs.toFloat(),
            valueRange = 1500f..6000f,
            onValueChange = { onDurationChange(it.toLong()) },
            accentColor = ElectricViolet
        )
    }

    Text("Free Music Library", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BuiltInMusicTrack.entries.forEach { track ->
            StudioToolChip(
                label = track.title,
                selected = uiState.builtInMusic == track && uiState.customMusicUri == null,
                onClick = { onSelectBuiltIn(track) },
                icon = Icons.Rounded.MusicNote,
                accentColor = ElectricViolet,
                testTag = "shorts_music_${track.id}"
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (uiState.customMusicUri != null) "Custom audio selected" else "Or import MP3 / WAV from device",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        if (uiState.customMusicUri != null) {
            TextButton(onClick = onClearCustomMusic) {
                Text("Clear", color = StudioError)
            }
        } else {
            StudioToolChip(
                label = "Pick Audio",
                selected = false,
                onClick = onPickCustomMusic,
                accentColor = CyanSpark
            )
        }
    }
}

@Composable
private fun ShortsExportPanel(
    uiState: ShortsCreatorUiState,
    onSelectResolution: (VideoExportResolution) -> Unit,
    onExportClick: () -> Unit,
    onCancelExport: () -> Unit,
    onDismissStatus: () -> Unit
) {
    Text("Export Short / Reel MP4", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        VideoExportResolution.entries.forEach { res ->
            StudioToolChip(
                label = res.label,
                selected = uiState.resolution == res,
                onClick = { onSelectResolution(res) },
                accentColor = ElectricViolet,
                modifier = Modifier.weight(1f),
                testTag = "shorts_res_${res.heightPx}"
            )
        }
    }

    if (!uiState.hasMedia) {
        Text(
            text = "Import at least one photo or video clip first to export an MP4.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }

    when (val state = uiState.exportState) {
        is ShortsExportState.Exporting -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Rendering Shorts MP4… ${state.progressPercent}%", style = MaterialTheme.typography.labelLarge, color = CyanSpark)
                LinearProgressIndicator(
                    progress = { state.progressPercent / 100f },
                    color = ElectricViolet,
                    trackColor = StudioSurfaceHighest,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = onCancelExport, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel Export", color = StudioError)
                }
            }
        }
        is ShortsExportState.Completed -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = StudioSuccess.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StudioSuccess)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioSuccess)
                    Text(
                        "Exported ${formatFileSize(state.bytesWritten)} MP4!",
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
        is ShortsExportState.Error -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = StudioErrorContainer,
                border = BorderStroke(1.dp, StudioError)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StudioError)
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismissStatus) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = TextSecondary)
                    }
                }
            }
        }
        ShortsExportState.Idle -> Unit
    }

    if (uiState.exportState !is ShortsExportState.Exporting) {
        StudioGradientButton(
            text = "Export Short / Reel MP4",
            onClick = onExportClick,
            icon = Icons.Rounded.Download,
            enabled = uiState.hasMedia,
            brush = Brush.horizontalGradient(listOf(ElectricViolet, SapphireBlue)),
            testTag = "shorts_export_button"
        )
    }
}
