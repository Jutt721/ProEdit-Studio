package com.example.ui.photo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.media.AnimeCartoonStyle
import com.example.data.media.CinematicLutPreset
import com.example.data.media.EffectTierBadge
import com.example.data.media.HairColorPreset
import com.example.data.media.HistoricalEraPreset
import com.example.data.media.LocalBgPreset
import com.example.data.media.MakeupPreset
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioLabeledSlider
import com.example.ui.components.StudioToolChip
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoBeautyPanel(
    uiState: PhotoEditorUiState,
    onToggleNaturalRetouch: (Boolean) -> Unit,
    onSkinSmoothingChange: (Float) -> Unit,
    onToggleAutoBlemish: (Boolean) -> Unit,
    onToggleTapHealMode: (Boolean) -> Unit,
    onUndoHealSpot: () -> Unit,
    onClearHealSpots: () -> Unit,
    onTeethWhiteningChange: (Float) -> Unit,
    onEyeEnhancementChange: (Float) -> Unit,
    onFaceLightingChange: (Float) -> Unit,
    onReshapeSlimChange: (Float) -> Unit,
    onSelectMakeup: (MakeupPreset) -> Unit,
    onSelectHairColor: (HairColorPreset) -> Unit
) {
    val beauty = uiState.adjustments.beauty

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Professional Beauty Studio", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        StudioBadge(text = EffectTierBadge.FREE_LOCAL.label, accentColor = StudioSuccess)
    }

    // Natural Portrait Retouching one-tap toggle
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Natural Portrait Retouch", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text("Balanced skin glow, eyes, teeth & soft light", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = beauty.naturalRetouchActive,
            onCheckedChange = onToggleNaturalRetouch,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ElectricViolet),
            modifier = Modifier.testTag("beauty_natural_switch")
        )
    }

    StudioLabeledSlider(
        label = "Skin Smoothing",
        valueText = "${(beauty.skinSmoothing * 100f).roundToInt()}%",
        value = beauty.skinSmoothing,
        valueRange = 0f..1f,
        onValueChange = onSkinSmoothingChange,
        accentColor = ElectricViolet
    )

    // Blemish Removal: Auto Clean + Tap-to-Heal
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Auto Blemish Clean", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text("Softens minor skin spots automatically", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = beauty.autoBlemishClean,
            onCheckedChange = onToggleAutoBlemish,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = CyanSpark),
            modifier = Modifier.testTag("beauty_auto_blemish_switch")
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StudioToolChip(
            label = if (uiState.isBlemishTapMode) "Tap Photo Active" else "Tap-to-Heal Spot",
            selected = uiState.isBlemishTapMode,
            onClick = { onToggleTapHealMode(!uiState.isBlemishTapMode) },
            icon = Icons.Rounded.Healing,
            accentColor = CyanSpark,
            modifier = Modifier.weight(1f),
            testTag = "beauty_tap_heal_button"
        )
        if (beauty.healSpots.isNotEmpty()) {
            StudioToolChip(
                label = "Undo (${beauty.healSpots.size})",
                selected = false,
                onClick = onUndoHealSpot,
                icon = Icons.AutoMirrored.Rounded.Undo,
                accentColor = SapphireBlue,
                testTag = "beauty_undo_heal_button"
            )
            TextButton(onClick = onClearHealSpots) {
                Text("Clear", color = StudioError)
            }
        }
    }

    StudioLabeledSlider(
        label = "Teeth Whitening",
        valueText = "${(beauty.teethWhitening * 100f).roundToInt()}%",
        value = beauty.teethWhitening,
        valueRange = 0f..1f,
        onValueChange = onTeethWhiteningChange,
        accentColor = CyanSpark
    )

    StudioLabeledSlider(
        label = "Eye Enhancement",
        valueText = "${(beauty.eyeEnhancement * 100f).roundToInt()}%",
        value = beauty.eyeEnhancement,
        valueRange = 0f..1f,
        onValueChange = onEyeEnhancementChange,
        accentColor = SapphireBlue
    )

    StudioLabeledSlider(
        label = "Face Lighting",
        valueText = "${(beauty.faceLighting * 100f).roundToInt()}%",
        value = beauty.faceLighting,
        valueRange = 0f..1f,
        onValueChange = onFaceLightingChange,
        accentColor = ElectricViolet
    )

    StudioLabeledSlider(
        label = "Face Contour Reshape",
        valueText = "${(beauty.reshapeSlim * 100f).roundToInt()}%",
        value = beauty.reshapeSlim,
        valueRange = -0.25f..0.25f,
        onValueChange = onReshapeSlimChange,
        accentColor = SapphireBlue
    )

    Text("Makeup Presets", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MakeupPreset.entries.forEach { preset ->
            StudioToolChip(
                label = preset.displayName,
                selected = beauty.makeupPreset == preset,
                onClick = { onSelectMakeup(preset) },
                icon = Icons.Rounded.FaceRetouchingNatural,
                accentColor = ElectricViolet,
                testTag = "beauty_makeup_${preset.name.lowercase()}"
            )
        }
    }

    Text("Hair Color Adjustments", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HairColorPreset.entries.forEach { hair ->
            StudioToolChip(
                label = hair.displayName,
                selected = beauty.hairColorPreset == hair,
                onClick = { onSelectHairColor(hair) },
                accentColor = CyanSpark,
                testTag = "beauty_hair_${hair.name.lowercase()}"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoFreeEffectsPanel(
    uiState: PhotoEditorUiState,
    onSelectLut: (CinematicLutPreset) -> Unit,
    onSelectAnime: (AnimeCartoonStyle) -> Unit,
    onSelectHistorical: (HistoricalEraPreset) -> Unit,
    onHistoricalTitleChange: (String) -> Unit,
    onSelectLocalBg: (LocalBgPreset) -> Unit,
    onPickCustomBg: () -> Unit,
    onClearLocalBg: () -> Unit,
    onLocalBgSensitivityChange: (Float) -> Unit
) {
    val adj = uiState.adjustments

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Free Effects Library", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        StudioBadge(text = EffectTierBadge.FREE_LOCAL.label, accentColor = StudioSuccess)
    }

    Text("Cinematic Film LUTs", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CinematicLutPreset.entries.forEach { lut ->
            StudioToolChip(
                label = lut.displayName,
                selected = adj.lutPreset == lut,
                onClick = { onSelectLut(lut) },
                icon = Icons.Rounded.MovieFilter,
                accentColor = SapphireBlue,
                testTag = "photo_lut_${lut.name.lowercase()}"
            )
        }
    }

    Text("Anime, Cartoon & Manga Studio (Free On-Device)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimeCartoonStyle.entries.forEach { style ->
            StudioToolChip(
                label = style.displayName,
                selected = adj.animeStyle == style,
                onClick = { onSelectAnime(style) },
                icon = Icons.Rounded.AutoAwesome,
                accentColor = ElectricViolet,
                testTag = "photo_anime_${style.name.lowercase()}"
            )
        }
    }

    Text("Historical & Royal Studio (Free On-Device)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HistoricalEraPreset.entries.forEach { era ->
            StudioToolChip(
                label = era.displayName,
                selected = adj.historicalPreset == era,
                onClick = { onSelectHistorical(era) },
                icon = Icons.Rounded.FilterVintage,
                accentColor = CyanSpark,
                testTag = "photo_history_${era.name.lowercase()}"
            )
        }
    }

    OutlinedTextField(
        value = adj.historicalTitle,
        onValueChange = onHistoricalTitleChange,
        label = { Text("Historical / Vintage Title Banner") },
        placeholder = { Text("e.g. ROYAL CHRONICLES") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricViolet,
            unfocusedBorderColor = StudioOutline,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("photo_historical_title_input")
    )

    Text("Free On-Device Background Replace", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    Text(
        text = "Best on clean or studio backdrops. For complex scenes use AI Magic.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LocalBgPreset.entries.forEach { bg ->
            StudioToolChip(
                label = bg.displayName,
                selected = adj.backgroundReplacement.preset == bg && adj.backgroundReplacement.customBgBitmap == null,
                onClick = { onSelectLocalBg(bg) },
                icon = Icons.Rounded.Wallpaper,
                accentColor = SapphireBlue,
                testTag = "photo_local_bg_${bg.name.lowercase()}"
            )
        }
        StudioToolChip(
            label = "Custom Photo BG",
            selected = adj.backgroundReplacement.customBgBitmap != null,
            onClick = onPickCustomBg,
            icon = Icons.Rounded.Image,
            accentColor = CyanSpark,
            testTag = "photo_local_bg_custom"
        )
    }

    if (adj.backgroundReplacement.isActive) {
        StudioLabeledSlider(
            label = "Cutout Edge Sensitivity",
            valueText = "${(adj.backgroundReplacement.edgeSensitivity * 100f).roundToInt()}%",
            value = adj.backgroundReplacement.edgeSensitivity,
            valueRange = 0.15f..0.70f,
            onValueChange = onLocalBgSensitivityChange,
            accentColor = CyanSpark
        )
        TextButton(onClick = onClearLocalBg) {
            Text("Restore Original Backdrop", color = StudioError)
        }
    }
}
