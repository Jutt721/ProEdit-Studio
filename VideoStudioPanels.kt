package com.example.ui.video

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.media.AnimeCartoonStyle
import com.example.data.media.CinematicLutPreset
import com.example.data.media.EffectTierBadge
import com.example.data.media.HistoricalEraPreset
import com.example.data.media.VideoClipSegment
import com.example.data.media.VideoEditConfig
import com.example.data.media.VideoTransitionStyle
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioLabeledSlider
import com.example.ui.components.StudioToolChip
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun VideoClipsPanel(
    clips: List<VideoClipSegment>,
    activeIndex: Int,
    onSplitAtPlayhead: () -> Unit,
    onAddClipsClick: () -> Unit,
    onSelectClip: (Int) -> Unit,
    onRemoveClip: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Timeline Split & Merge",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        StudioBadge(
            text = "${clips.size} clip${if (clips.size == 1) "" else "s"} • FREE",
            accentColor = StudioSuccess
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudioToolChip(
            label = "Split at Playhead",
            selected = false,
            onClick = onSplitAtPlayhead,
            icon = Icons.Rounded.ContentCut,
            accentColor = ElectricViolet,
            modifier = Modifier.weight(1f),
            testTag = "video_split_button"
        )
        StudioToolChip(
            label = "Add Clips",
            selected = false,
            onClick = onAddClipsClick,
            icon = Icons.Rounded.Add,
            accentColor = SapphireBlue,
            modifier = Modifier.weight(1f),
            testTag = "video_add_clips_button"
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        clips.forEachIndexed { index, clip ->
            val selected = index == activeIndex
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectClip(index) }
                    .testTag("video_clip_item_$index"),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) SapphireBlue.copy(alpha = 0.18f) else StudioSurfaceElevated,
                border = BorderStroke(1.dp, if (selected) SapphireBlue else StudioOutlineSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${index + 1}. ${clip.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${formatDurationMs(clip.trimStartMs)} → ${formatDurationMs(clip.trimEndMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (clips.size > 1) {
                        IconButton(onClick = { onRemoveClip(index) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove clip ${index + 1}",
                                tint = StudioError
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoCinemaPanel(
    config: VideoEditConfig,
    onSelectLut: (CinematicLutPreset) -> Unit,
    onToggle3dLut: (Boolean) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSelectTransition: (VideoTransitionStyle) -> Unit,
    onToggleFade: (Boolean) -> Unit,
    onGradingChange: (brightness: Float, contrast: Float, saturation: Float, temperature: Float, matteFade: Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Cinematic Color & LUTs", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        StudioBadge(text = EffectTierBadge.FREE_LOCAL.label, accentColor = StudioSuccess)
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CinematicLutPreset.entries.forEach { preset ->
            StudioToolChip(
                label = preset.displayName,
                selected = config.lutPreset == preset,
                onClick = { onSelectLut(preset) },
                icon = Icons.Rounded.MovieFilter,
                accentColor = ElectricViolet,
                testTag = "video_lut_${preset.name.lowercase()}"
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("3D LUT Color Cube", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text("GPU 3D cube lookup for cinema presets", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = config.use3dLutCube,
            onCheckedChange = onToggle3dLut,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SapphireBlue),
            modifier = Modifier.testTag("video_3dlut_switch")
        )
    }

    Text("Speed & Slow Motion", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
            val label = if (speed == 1.0f) "1.0x Normal" else "${speed}x"
            val tag = "video_speed_${(speed * 100).roundToInt()}"
            StudioToolChip(
                label = label,
                selected = kotlin.math.abs(config.playbackSpeed - speed) < 0.02f,
                onClick = { onSpeedChange(speed) },
                icon = Icons.Rounded.Speed,
                accentColor = CyanSpark,
                testTag = tag
            )
        }
    }

    Text("Transitions & Fade", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VideoTransitionStyle.entries.forEach { style ->
            StudioToolChip(
                label = style.displayName,
                selected = config.transitionStyle == style,
                onClick = { onSelectTransition(style) },
                accentColor = SapphireBlue,
                testTag = "video_transition_${style.name.lowercase()}"
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Smooth Fade In / Out", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        Switch(
            checked = config.fadeInOutEnabled,
            onCheckedChange = onToggleFade,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ElectricViolet),
            modifier = Modifier.testTag("video_fade_switch")
        )
    }

    StudioLabeledSlider(
        label = "Exposure",
        valueText = String.format(Locale.US, "%+d", config.brightness.roundToInt()),
        value = config.brightness,
        valueRange = -60f..60f,
        onValueChange = { onGradingChange(it, config.contrast, config.saturation, config.temperature, config.matteFade) },
        accentColor = ElectricViolet
    )
    StudioLabeledSlider(
        label = "Contrast",
        valueText = String.format(Locale.US, "%.2fx", config.contrast),
        value = config.contrast,
        valueRange = 0.6f..1.6f,
        onValueChange = { onGradingChange(config.brightness, it, config.saturation, config.temperature, config.matteFade) },
        accentColor = SapphireBlue
    )
    StudioLabeledSlider(
        label = "Saturation",
        valueText = "${(config.saturation * 100f).roundToInt()}%",
        value = config.saturation,
        valueRange = 0f..1.8f,
        onValueChange = { onGradingChange(config.brightness, config.contrast, it, config.temperature, config.matteFade) },
        accentColor = CyanSpark
    )
    StudioLabeledSlider(
        label = "Temperature",
        valueText = String.format(Locale.US, "%+.0f%%", config.temperature * 100f),
        value = config.temperature,
        valueRange = -1f..1f,
        onValueChange = { onGradingChange(config.brightness, config.contrast, config.saturation, it, config.matteFade) },
        accentColor = ElectricViolet
    )
    StudioLabeledSlider(
        label = "Film Matte Fade",
        valueText = "${(config.matteFade * 100f).roundToInt()}%",
        value = config.matteFade,
        valueRange = 0f..1f,
        onValueChange = { onGradingChange(config.brightness, config.contrast, config.saturation, config.temperature, it) },
        accentColor = SapphireBlue
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoAnimeAndHistoricalPanel(
    config: VideoEditConfig,
    onSelectAnime: (AnimeCartoonStyle) -> Unit,
    onSelectHistorical: (HistoricalEraPreset) -> Unit,
    onTitleChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Anime & Cartoon Video Grade", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        StudioBadge(text = EffectTierBadge.FREE_LOCAL.label, accentColor = StudioSuccess)
    }
    Text(
        text = "On-device GPU cel-color & ink contrast shaders for smooth mobile export.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimeCartoonStyle.entries.forEach { style ->
            StudioToolChip(
                label = style.displayName,
                selected = config.animeStyle == style,
                onClick = { onSelectAnime(style) },
                icon = Icons.Rounded.AutoAwesome,
                accentColor = ElectricViolet,
                testTag = "video_anime_${style.name.lowercase()}"
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Historical & Ancient Film Studio", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        StudioBadge(text = EffectTierBadge.FREE_LOCAL.label, accentColor = StudioSuccess)
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HistoricalEraPreset.entries.forEach { era ->
            StudioToolChip(
                label = era.displayName,
                selected = config.historicalPreset == era,
                onClick = { onSelectHistorical(era) },
                icon = Icons.Rounded.FilterVintage,
                accentColor = CyanSpark,
                testTag = "video_history_${era.name.lowercase()}"
            )
        }
    }

    OutlinedTextField(
        value = config.overlayText,
        onValueChange = onTitleChange,
        label = { Text("Editable Era / Royal Title Banner") },
        placeholder = { Text("e.g. THE ANCIENT KINGDOM") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricViolet,
            unfocusedBorderColor = StudioOutline,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_historical_title_input")
    )
}
