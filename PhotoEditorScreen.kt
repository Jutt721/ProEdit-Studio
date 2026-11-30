package com.example.ui.photo

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.ai.AiEffectStyle
import com.example.data.media.PhotoAspectPreset
import com.example.data.media.PhotoExportFormat
import com.example.ui.components.StudioEmptyStage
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
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PhotoEditorScreen(
    modifier: Modifier = Modifier,
    initialTab: PhotoToolTab? = null,
    onNavigateBack: () -> Unit = {},
    viewModel: PhotoEditorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(initialTab) {
        if (initialTab != null) {
            viewModel.selectTool(initialTab)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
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
            viewModel.onPhotoSelected(uri)
        }
    }

    val customBgPickerLauncher = rememberLauncherForActivityResult(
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
            viewModel.setCustomLocalBgUri(uri)
        }
    }

    val savePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(uiState.exportFormat.mimeType)
    ) { destUri: Uri? ->
        if (destUri != null) {
            viewModel.saveEditedPhoto(destUri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PhotoStudioTopBar(
            hasPhoto = uiState.previewBitmap != null,
            canReset = uiState.adjustments.hasAnyChanges || uiState.hasAiApplied,
            onBackClick = onNavigateBack,
            onImportClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onResetClick = { viewModel.resetAllEdits() }
        )

        if (uiState.loadError != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("photo_error_banner"),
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
                        text = uiState.loadError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Text("Pick Another", color = CyanSpark)
                    }
                }
            }
        }

        if (uiState.previewBitmap == null && !uiState.isLoadingImage) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                StudioEmptyStage(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = stringResource(R.string.photo_empty_title),
                    subtitle = stringResource(R.string.photo_empty_subtitle),
                    actionLabel = stringResource(R.string.action_pick_photo),
                    onActionClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    accentColor = ElectricViolet,
                    testTag = "import_photo_button"
                )
            }
        } else {
            // Photo Preview Canvas
            PhotoPreviewStage(
                uiState = uiState,
                onCompareChanged = { viewModel.setComparingOriginal(it) },
                onTapHealSpot = { xNorm, yNorm -> viewModel.addHealSpot(xNorm, yNorm) }
            )

            // Tool Tab Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PhotoToolTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        PhotoToolTab.ADJUST -> Icons.Rounded.Tune
                        PhotoToolTab.BEAUTY -> Icons.Rounded.FaceRetouchingNatural
                        PhotoToolTab.EFFECTS -> Icons.Rounded.FilterVintage
                        PhotoToolTab.CROP -> Icons.Rounded.Crop
                        PhotoToolTab.BLUR -> Icons.Rounded.BlurOn
                        PhotoToolTab.AI_TOOLS -> Icons.Rounded.AutoAwesome
                        PhotoToolTab.SAVE -> Icons.Rounded.Save
                    }
                    StudioToolChip(
                        label = tab.label,
                        selected = uiState.selectedTool == tab,
                        onClick = { viewModel.selectTool(tab) },
                        icon = icon,
                        accentColor = ElectricViolet,
                        testTag = "photo_tab_${tab.name.lowercase()}"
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
                        PhotoToolTab.ADJUST -> PhotoAdjustPanel(
                            uiState = uiState,
                            onBrightnessChange = { viewModel.updateBrightness(it) },
                            onContrastChange = { viewModel.updateContrast(it) },
                            onSaturationChange = { viewModel.updateSaturation(it) },
                            onTemperatureChange = { viewModel.updateTemperature(it) },
                            onTintChange = { viewModel.updateTint(it) },
                            onMatteFadeChange = { viewModel.updateMatteFade(it) },
                            onResetSliders = { viewModel.resetColorSliders() }
                        )
                        PhotoToolTab.BEAUTY -> PhotoBeautyPanel(
                            uiState = uiState,
                            onToggleNaturalRetouch = { viewModel.toggleNaturalRetouch(it) },
                            onSkinSmoothingChange = { viewModel.updateSkinSmoothing(it) },
                            onToggleAutoBlemish = { viewModel.toggleAutoBlemish(it) },
                            onToggleTapHealMode = { viewModel.toggleBlemishTapMode(it) },
                            onUndoHealSpot = { viewModel.undoHealSpot() },
                            onClearHealSpots = { viewModel.clearHealSpots() },
                            onTeethWhiteningChange = { viewModel.updateTeethWhitening(it) },
                            onEyeEnhancementChange = { viewModel.updateEyeEnhancement(it) },
                            onFaceLightingChange = { viewModel.updateFaceLighting(it) },
                            onReshapeSlimChange = { viewModel.updateReshapeSlim(it) },
                            onSelectMakeup = { viewModel.selectMakeupPreset(it) },
                            onSelectHairColor = { viewModel.selectHairColor(it) }
                        )
                        PhotoToolTab.EFFECTS -> PhotoFreeEffectsPanel(
                            uiState = uiState,
                            onSelectLut = { viewModel.selectLutPreset(it) },
                            onSelectAnime = { viewModel.selectAnimeStyle(it) },
                            onSelectHistorical = { viewModel.selectHistoricalPreset(it) },
                            onHistoricalTitleChange = { viewModel.updateHistoricalTitle(it) },
                            onSelectLocalBg = { viewModel.selectLocalBgPreset(it) },
                            onPickCustomBg = {
                                customBgPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearLocalBg = { viewModel.clearLocalBgReplacement() },
                            onLocalBgSensitivityChange = { viewModel.updateLocalBgSensitivity(it) }
                        )
                        PhotoToolTab.CROP -> PhotoCropPanel(
                            rotationDegrees = uiState.adjustments.rotationDegrees,
                            aspectPreset = uiState.adjustments.aspectPreset,
                            onRotate90 = { viewModel.rotate90() },
                            onSelectAspect = { viewModel.selectAspectPreset(it) }
                        )
                        PhotoToolTab.BLUR -> PhotoBlurPanel(
                            uiState = uiState,
                            onToggleBlur = { viewModel.toggleBlur(it) },
                            onIntensityChange = { viewModel.updateBlurIntensity(it) },
                            onFocusRadiusChange = { viewModel.updateFocusRadius(it) }
                        )
                        PhotoToolTab.AI_TOOLS -> PhotoAiToolsPanel(
                            uiState = uiState,
                            onQueryChange = { viewModel.updateObjectRemovalQuery(it) },
                            onBgQueryChange = { viewModel.updateBgReplacementQuery(it) },
                            onAutoGrade = { viewModel.runSmartAutoGrade() },
                            onRemoveBg = { viewModel.runAiBackgroundRemoval() },
                            onReplaceBg = { viewModel.runAiBackgroundReplacement() },
                            onRemoveObject = { viewModel.runAiObjectRemoval() },
                            onEnhance = { viewModel.runAiEnhance() },
                            onApplyEffect = { viewModel.runAiEffect(it) },
                            onDismissStatus = { viewModel.dismissAiStatus() }
                        )
                        PhotoToolTab.SAVE -> PhotoSavePanel(
                            uiState = uiState,
                            onSelectFormat = { viewModel.selectExportFormat(it) },
                            onSaveClick = {
                                val ext = uiState.exportFormat.extension
                                savePhotoLauncher.launch("ProEdit_${System.currentTimeMillis()}.$ext")
                            },
                            onDismissSave = { viewModel.dismissSaveState() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoStudioTopBar(
    hasPhoto: Boolean,
    canReset: Boolean,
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
                modifier = Modifier.testTag("photo_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Studio",
                    tint = TextPrimary
                )
            }
            Text(
                text = stringResource(R.string.section_photo_editor),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (hasPhoto && canReset) {
                IconButton(
                    onClick = onResetClick,
                    modifier = Modifier.testTag("photo_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset photo edits",
                        tint = TextSecondary
                    )
                }
            }
            OutlinedButton(
                onClick = onImportClick,
                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("change_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = ElectricViolet,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (hasPhoto) "Change" else "Import",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun PhotoPreviewStage(
    uiState: PhotoEditorUiState,
    onCompareChanged: (Boolean) -> Unit,
    onTapHealSpot: (Float, Float) -> Unit
) {
    val displayedBitmap = if (uiState.isComparingOriginal) {
        uiState.originalBitmap ?: uiState.previewBitmap
    } else {
        uiState.previewBitmap
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(236.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.Black,
        border = BorderStroke(
            1.dp,
            if (uiState.isBlemishTapMode) CyanSpark else StudioOutline
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (displayedBitmap != null) {
                Image(
                    bitmap = displayedBitmap.asImageBitmap(),
                    contentDescription = "Edited photo preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (uiState.isBlemishTapMode) {
                                Modifier.pointerInput(displayedBitmap) {
                                    detectTapGestures { offset ->
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        onTapHealSpot(offset.x / w, offset.y / h)
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                )
            }

            if (uiState.isBlemishTapMode) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianVoid.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, CyanSpark),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                ) {
                    Text(
                        text = "Tap any blemish on photo to heal",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanSpark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            if (uiState.isLoadingImage) {
                CircularProgressIndicator(color = ElectricViolet)
            }

            // Hold-to-compare pill
            if (uiState.originalBitmap != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianVoid.copy(alpha = 0.78f),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isComparingOriginal) CyanSpark else StudioOutline
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("photo_compare_button")
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    onCompareChanged(true)
                                    try {
                                        awaitRelease()
                                    } finally {
                                        onCompareChanged(false)
                                    }
                                }
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Compare,
                            contentDescription = "Hold to compare with original",
                            tint = if (uiState.isComparingOriginal) CyanSpark else TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (uiState.isComparingOriginal) "Original" else "Hold Compare",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.isComparingOriginal) CyanSpark else TextPrimary
                        )
                    }
                }
            }

            // Active AI Processing Overlay
            if (uiState.aiState is AiOperationState.Processing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianVoid.copy(alpha = 0.84f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        CircularProgressIndicator(color = ElectricViolet)
                        Text(
                            text = uiState.aiState.taskName,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.photo_ai_processing),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoAdjustPanel(
    uiState: PhotoEditorUiState,
    onBrightnessChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onSaturationChange: (Float) -> Unit,
    onTemperatureChange: (Float) -> Unit,
    onTintChange: (Float) -> Unit,
    onMatteFadeChange: (Float) -> Unit,
    onResetSliders: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Color & Exposure",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        if (uiState.adjustments.hasColorChanges) {
            TextButton(
                onClick = onResetSliders,
                modifier = Modifier.testTag("photo_reset_sliders_button")
            ) {
                Text("Reset Sliders", color = CyanSpark)
            }
        }
    }

    StudioLabeledSlider(
        label = "Brightness",
        valueText = String.format(Locale.US, "%+d", uiState.adjustments.brightness.roundToInt()),
        value = uiState.adjustments.brightness,
        valueRange = -100f..100f,
        onValueChange = onBrightnessChange,
        accentColor = ElectricViolet
    )

    StudioLabeledSlider(
        label = "Contrast",
        valueText = String.format(Locale.US, "%.2fx", uiState.adjustments.contrast),
        value = uiState.adjustments.contrast,
        valueRange = 0.5f..1.8f,
        onValueChange = onContrastChange,
        accentColor = SapphireBlue
    )

    StudioLabeledSlider(
        label = "Saturation",
        valueText = String.format(Locale.US, "%d%%", (uiState.adjustments.saturation * 100f).roundToInt()),
        value = uiState.adjustments.saturation,
        valueRange = 0f..2f,
        onValueChange = onSaturationChange,
        accentColor = CyanSpark
    )

    StudioLabeledSlider(
        label = "Temperature",
        valueText = String.format(Locale.US, "%+.0f%%", uiState.adjustments.temperature * 100f),
        value = uiState.adjustments.temperature,
        valueRange = -1f..1f,
        onValueChange = onTemperatureChange,
        accentColor = ElectricViolet
    )

    StudioLabeledSlider(
        label = "Tint",
        valueText = String.format(Locale.US, "%+.0f%%", uiState.adjustments.tint * 100f),
        value = uiState.adjustments.tint,
        valueRange = -1f..1f,
        onValueChange = onTintChange,
        accentColor = SapphireBlue
    )

    StudioLabeledSlider(
        label = "Matte Fade",
        valueText = String.format(Locale.US, "%d%%", (uiState.adjustments.matteFade * 100f).roundToInt()),
        value = uiState.adjustments.matteFade,
        valueRange = 0f..1f,
        onValueChange = onMatteFadeChange,
        accentColor = CyanSpark
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoCropPanel(
    rotationDegrees: Int,
    aspectPreset: PhotoAspectPreset,
    onRotate90: () -> Unit,
    onSelectAspect: (PhotoAspectPreset) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("Crop & Orientation", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text("Rotation: $rotationDegrees°", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        StudioToolChip(
            label = "Rotate 90°",
            selected = rotationDegrees != 0,
            onClick = onRotate90,
            icon = Icons.AutoMirrored.Rounded.RotateRight,
            accentColor = ElectricViolet,
            testTag = "photo_rotate_button"
        )
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PhotoAspectPreset.entries.forEach { preset ->
            StudioToolChip(
                label = preset.label,
                selected = aspectPreset == preset,
                onClick = { onSelectAspect(preset) },
                accentColor = SapphireBlue,
                testTag = "photo_aspect_${preset.name.lowercase()}"
            )
        }
    }
}

@Composable
private fun PhotoBlurPanel(
    uiState: PhotoEditorUiState,
    onToggleBlur: (Boolean) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onFocusRadiusChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Portrait Background Blur", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text("On-device radial depth bokeh", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = uiState.adjustments.blurEnabled,
            onCheckedChange = onToggleBlur,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricViolet
            ),
            modifier = Modifier.testTag("photo_blur_switch")
        )
    }

    StudioLabeledSlider(
        label = "Blur Intensity",
        valueText = "${(uiState.adjustments.blurIntensity * 100f).roundToInt()}%",
        value = uiState.adjustments.blurIntensity,
        valueRange = 0f..1f,
        onValueChange = onIntensityChange,
        accentColor = ElectricViolet
    )

    StudioLabeledSlider(
        label = "Subject Focus Radius",
        valueText = "${(uiState.adjustments.focusRadius * 100f).roundToInt()}%",
        value = uiState.adjustments.focusRadius,
        valueRange = 0.2f..0.75f,
        onValueChange = onFocusRadiusChange,
        accentColor = CyanSpark
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoAiToolsPanel(
    uiState: PhotoEditorUiState,
    onQueryChange: (String) -> Unit,
    onBgQueryChange: (String) -> Unit,
    onAutoGrade: () -> Unit,
    onRemoveBg: () -> Unit,
    onReplaceBg: () -> Unit,
    onRemoveObject: () -> Unit,
    onEnhance: () -> Unit,
    onApplyEffect: (AiEffectStyle) -> Unit,
    onDismissStatus: () -> Unit
) {
    val isBusy = uiState.aiState is AiOperationState.Processing

    // Clear online & billing tier disclosure
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (uiState.isOnline) ElectricViolet.copy(alpha = 0.45f) else StudioWarning
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (uiState.isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = if (uiState.isOnline) CyanSpark else StudioWarning,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (uiState.isOnline) "Cloud AI Connected" else "No Internet Connection",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Text(
                    text = "AI Auto-Grade runs on Gemini Flash (Free Tier, Internet required). Pixel edits (BG/Object Removal, Enhance, Effects) require Internet & Firebase Blaze Plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }

    when (val aiState = uiState.aiState) {
        is AiOperationState.Success -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = StudioSuccess.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StudioSuccess)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioSuccess)
                    Text(
                        text = aiState.detail ?: "${aiState.taskName} applied successfully.",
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
        is AiOperationState.Error -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = StudioErrorContainer,
                border = BorderStroke(1.dp, StudioError)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StudioError)
                    Text(
                        text = aiState.message,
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
        else -> Unit
    }

    // Free-Tier Smart AI Auto-Grade (uses gemini-3.8-flash, no billing required)
    Text("Smart AI Auto-Grade (Free Tier • Internet)", style = MaterialTheme.typography.titleSmall, color = CyanSpark)
    StudioGradientButton(
        text = "AI Auto-Grade Lighting & Color",
        onClick = onAutoGrade,
        icon = Icons.Rounded.AutoFixHigh,
        enabled = !isBusy && uiState.isOnline,
        brush = Brush.horizontalGradient(listOf(SapphireBlue, CyanSpark)),
        testTag = "ai_auto_grade_button"
    )

    // Generative Pixel AI Tools (requires Firebase Blaze Plan)
    Text("Generative Pixel AI (Requires Firebase Blaze Plan)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudioToolChip(
            label = "Remove BG",
            selected = false,
            onClick = { if (!isBusy) onRemoveBg() },
            icon = Icons.Rounded.LayersClear,
            accentColor = ElectricViolet,
            modifier = Modifier.weight(1f),
            testTag = "ai_remove_bg_button"
        )
        StudioToolChip(
            label = "AI Enhance",
            selected = false,
            onClick = { if (!isBusy) onEnhance() },
            icon = Icons.Rounded.AutoFixHigh,
            accentColor = CyanSpark,
            modifier = Modifier.weight(1f),
            testTag = "ai_enhance_button"
        )
    }

    // Object Removal Section
    Text("AI Object Removal (Blaze Plan)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    OutlinedTextField(
        value = uiState.objectRemovalQuery,
        onValueChange = onQueryChange,
        label = { Text("Describe object to erase") },
        placeholder = { Text("e.g. person in background, power lines") },
        singleLine = true,
        enabled = !isBusy,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricViolet,
            unfocusedBorderColor = StudioOutline,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_object_removal_input")
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("Background person", "Power lines", "Trash & clutter", "Reflections").forEach { preset ->
            StudioToolChip(
                label = preset,
                selected = uiState.objectRemovalQuery == preset,
                onClick = { if (!isBusy) onQueryChange(preset) },
                accentColor = SapphireBlue
            )
        }
    }

    StudioGradientButton(
        text = "Erase Object with AI",
        onClick = onRemoveObject,
        icon = Icons.Rounded.CleaningServices,
        enabled = !isBusy && uiState.isOnline,
        testTag = "ai_object_removal_button"
    )

    // AI Background Replacement Section
    Text("AI Background Replacement (Blaze Plan)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    OutlinedTextField(
        value = uiState.bgReplacementQuery,
        onValueChange = onBgQueryChange,
        label = { Text("Describe new background scene") },
        placeholder = { Text("e.g. Sunset beach, luxury studio") },
        singleLine = true,
        enabled = !isBusy,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SapphireBlue,
            unfocusedBorderColor = StudioOutline,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_bg_replace_input")
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("Luxury marble studio", "Ancient royal palace", "Cherry blossom garden", "Neon city skyline").forEach { scene ->
            StudioToolChip(
                label = scene,
                selected = uiState.bgReplacementQuery == scene,
                onClick = { if (!isBusy) onBgQueryChange(scene) },
                accentColor = ElectricViolet
            )
        }
    }
    StudioGradientButton(
        text = "Replace Background with AI",
        onClick = onReplaceBg,
        icon = Icons.Rounded.Wallpaper,
        enabled = !isBusy && uiState.isOnline,
        brush = Brush.horizontalGradient(listOf(SapphireBlue, ElectricViolet)),
        testTag = "ai_bg_replace_button"
    )

    // AI Artistic & Studio Effects
    Text("AI Transformations (Blaze Plan)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AiEffectStyle.entries.forEach { style ->
            StudioToolChip(
                label = style.displayName,
                selected = false,
                onClick = { if (!isBusy) onApplyEffect(style) },
                icon = Icons.Rounded.AutoAwesome,
                accentColor = ElectricViolet,
                testTag = "ai_effect_${style.name.lowercase()}"
            )
        }
    }
}

@Composable
private fun PhotoSavePanel(
    uiState: PhotoEditorUiState,
    onSelectFormat: (PhotoExportFormat) -> Unit,
    onSaveClick: () -> Unit,
    onDismissSave: () -> Unit
) {
    Text("Export Photo", style = MaterialTheme.typography.titleSmall, color = TextPrimary)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PhotoExportFormat.entries.forEach { format ->
            StudioToolChip(
                label = format.label,
                selected = uiState.exportFormat == format,
                onClick = { onSelectFormat(format) },
                accentColor = ElectricViolet,
                modifier = Modifier.weight(1f),
                testTag = "photo_format_${format.name.lowercase()}"
            )
        }
    }

    when (val saveState = uiState.saveState) {
        is PhotoSaveState.Saved -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = StudioSuccess.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StudioSuccess)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioSuccess)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Photo Saved", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text(
                            "Exported ${formatFileSize(saveState.bytesWritten)} to your chosen folder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismissSave) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = TextSecondary)
                    }
                }
            }
        }
        is PhotoSaveState.Error -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = StudioErrorContainer,
                border = BorderStroke(1.dp, StudioError)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StudioError)
                    Text(saveState.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                }
            }
        }
        else -> Unit
    }

    StudioGradientButton(
        text = if (uiState.saveState is PhotoSaveState.Saving) "Saving…" else stringResource(R.string.photo_save_action),
        onClick = onSaveClick,
        icon = Icons.Rounded.Save,
        enabled = uiState.saveState !is PhotoSaveState.Saving,
        brush = Brush.horizontalGradient(listOf(ElectricViolet, SapphireBlue)),
        testTag = "save_photo_button"
    )
}
