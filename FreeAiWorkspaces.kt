package com.example.ui.freeai

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.freeai.FreeAiCatalog
import com.example.data.freeai.FreeAiTierBadge
import com.example.data.freeai.FreeAiWorkspaceRoute
import com.example.data.freeai.ImageGenStyle
import com.example.data.freeai.OpenImageModel
import com.example.data.freeai.OpenWritingLlmModel
import com.example.data.freeai.RoyaltySafeSfx
import com.example.data.freeai.WritingTone
import com.example.data.freeai.WritingToolMode
import com.example.data.media.BuiltInMusicTrack
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioGradientButton
import com.example.ui.components.StudioLabeledSlider
import com.example.ui.components.StudioToolChip
import com.example.ui.photo.PhotoToolTab
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.video.VideoToolTab
import java.io.File
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageGenWorkspace(
    uiState: FreeAiToolsUiState,
    viewModel: FreeAiToolsViewModel,
    onOpenPhotoStudio: (PhotoToolTab) -> Unit
) {
    val context = LocalContext.current
    val savePngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { destUri ->
        val bmp = uiState.generatedImageBitmap ?: return@rememberLauncherForActivityResult
        if (destUri != null) {
            viewModel.saveBitmapToUri(bmp, destUri) { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WorkspaceInfoCard(
            title = "Open-Source Text-to-Image (FLUX.1 Schnell & SDXL)",
            body = "Provider policy notice: Hugging Face Router requires your own HF Access Token and inference credits or PRO quota (unlimited free serverless GPU is no longer provided). Zero API keys are hardcoded in ProEdit Studio.",
            badge = FreeAiTierBadge.REQUIRES_KEY_OR_PAID
        )

        if (!uiState.hasHfToken) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = StudioWarning.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, StudioWarning.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Personal Hugging Face Token Not Configured",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Configure your own HF Access Token to run FLUX.1 Schnell / SDXL remotely, or apply Free On-Device AI Art, Anime & 3D styles to any photo in Photo Studio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.openProviderConfigDialog() },
                            modifier = Modifier.testTag("image_gen_configure_token_btn")
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Configure HF Token")
                        }
                        OutlinedButton(onClick = { onOpenPhotoStudio(PhotoToolTab.EFFECTS) }) {
                            Text("Free Photo Art")
                        }
                    }
                }
            }
        }

        Text("Open-Source Model", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OpenImageModel.entries.forEach { model ->
                StudioToolChip(
                    label = "${model.displayName} (${model.licenseName})",
                    selected = uiState.selectedImageModel == model,
                    onClick = { viewModel.selectImageModel(model) },
                    accentColor = ElectricViolet,
                    testTag = "img_model_${model.name.lowercase()}"
                )
            }
        }

        Text("Visual Style", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ImageGenStyle.entries.forEach { style ->
                StudioToolChip(
                    label = style.displayName,
                    selected = uiState.selectedImageStyle == style,
                    onClick = { viewModel.selectImageStyle(style) },
                    accentColor = CyanSpark,
                    testTag = "img_style_${style.name.lowercase()}"
                )
            }
        }

        OutlinedTextField(
            value = uiState.imagePrompt,
            onValueChange = viewModel::updateImagePrompt,
            label = { Text("Image Prompt") },
            placeholder = { Text("Describe subject, lighting, mood, camera angle...") },
            minLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("image_gen_prompt_input"),
            colors = studioFieldColors()
        )

        OutlinedTextField(
            value = uiState.negativePrompt,
            onValueChange = viewModel::updateNegativePrompt,
            label = { Text("Negative Prompt (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = studioFieldColors()
        )

        StudioGradientButton(
            text = if (uiState.isGeneratingImage) "Generating Image..." else "Generate via Hugging Face",
            onClick = { viewModel.generateOpenSourceImage() },
            enabled = !uiState.isGeneratingImage,
            icon = Icons.Rounded.AutoAwesome,
            brush = Brush.horizontalGradient(listOf(ElectricViolet, SapphireBlue)),
            testTag = "image_gen_submit_button"
        )

        if (uiState.isGeneratingImage) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ElectricViolet, strokeWidth = 2.dp)
                Text(uiState.imageGenStatus ?: "Contacting provider...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        uiState.imageGenError?.let { err ->
            StatusBanner(message = err, isError = true)
        }
        if (!uiState.isGeneratingImage && uiState.imageGenStatus != null && uiState.imageGenError == null) {
            StatusBanner(message = uiState.imageGenStatus, isError = false)
        }

        uiState.generatedImageBitmap?.let { bmp ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioOutline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Generated AI image",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    StudioGradientButton(
                        text = "Save Generated PNG",
                        onClick = { savePngLauncher.launch("proedit_ai_${System.currentTimeMillis()}.png") },
                        icon = Icons.Rounded.Download,
                        brush = Brush.horizontalGradient(listOf(SapphireBlue, CyanSpark))
                    )
                }
            }
        }
    }
}

@Composable
fun PhotoEnhanceRestoreWorkspace(
    uiState: FreeAiToolsUiState,
    viewModel: FreeAiToolsViewModel
) {
    val context = LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.loadPhotoForEnhancement(uri)
        }
    }
    val savePngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { destUri ->
        val bmp = uiState.resultPhotoBitmap ?: return@rememberLauncherForActivityResult
        if (destUri != null) {
            viewModel.saveBitmapToUri(bmp, destUri) { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WorkspaceInfoCard(
            title = "Free On-Device Enhancer, 2x Upscaler & Old Photo Restoration",
            body = "Runs 100% locally on your device using tonal normalization, 3x3 detail sharpening, and outlier dust/scratch despeckling. Zero internet or keys required.",
            badge = FreeAiTierBadge.FREE
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioToolChip(
                label = "Enhance & 2x Upscale",
                selected = uiState.photoActionMode == "enhance",
                onClick = { viewModel.selectPhotoActionMode("enhance") },
                accentColor = StudioSuccess,
                modifier = Modifier.weight(1f),
                testTag = "photo_mode_enhance"
            )
            StudioToolChip(
                label = "Old Photo Restore",
                selected = uiState.photoActionMode == "restore",
                onClick = { viewModel.selectPhotoActionMode("restore") },
                accentColor = CyanSpark,
                modifier = Modifier.weight(1f),
                testTag = "photo_mode_restore"
            )
        }

        StudioGradientButton(
            text = if (uiState.sourcePhotoBitmap == null) "Pick Photo (Android Photo Picker)" else "Pick Different Photo",
            onClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            icon = Icons.Rounded.PhotoLibrary,
            brush = Brush.horizontalGradient(listOf(SapphireBlue, ElectricViolet)),
            testTag = "free_ai_pick_photo_btn"
        )

        if (uiState.photoActionMode == "enhance") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioOutlineSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("2x Resolution Upscale", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Safely caps max edge at 2048px", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = uiState.upscale2x,
                            onCheckedChange = viewModel::toggleUpscale2x
                        )
                    }
                    StudioLabeledSlider(
                        label = "Clarity Sharpening",
                        valueText = "${(uiState.clarityAmount * 100).toInt()}%",
                        value = uiState.clarityAmount,
                        valueRange = 0.1f..1.0f,
                        onValueChange = viewModel::updateClarityAmount,
                        accentColor = StudioSuccess
                    )
                }
            }
        }

        StudioGradientButton(
            text = if (uiState.photoActionMode == "restore") "Restore Old Photo Now" else "Enhance & Upscale Photo",
            onClick = { viewModel.runLocalPhotoProcessing() },
            enabled = uiState.sourcePhotoBitmap != null && !uiState.isProcessingPhoto,
            icon = Icons.Rounded.AutoFixHigh,
            brush = Brush.horizontalGradient(listOf(StudioSuccess, CyanSpark)),
            testTag = "free_ai_run_photo_btn"
        )

        uiState.photoError?.let { StatusBanner(it, isError = true) }
        uiState.photoStatus?.let { StatusBanner(it, isError = false) }

        val displayBmp = if (uiState.showOriginalCompare) {
            uiState.sourcePhotoBitmap
        } else {
            uiState.resultPhotoBitmap ?: uiState.sourcePhotoBitmap
        }
        displayBmp?.let { bmp ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioOutline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioBadge(
                            text = if (uiState.resultPhotoBitmap == null || uiState.showOriginalCompare) "ORIGINAL" else "PROCESSED (${bmp.width}×${bmp.height})",
                            accentColor = if (uiState.showOriginalCompare) StudioWarning else StudioSuccess
                        )
                        if (uiState.resultPhotoBitmap != null) {
                            OutlinedButton(onClick = { viewModel.toggleCompareOriginal() }) {
                                Icon(Icons.Rounded.Compare, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (uiState.showOriginalCompare) "Show Result" else "Before / After")
                            }
                        }
                    }
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    if (uiState.resultPhotoBitmap != null) {
                        StudioGradientButton(
                            text = "Save Processed PNG",
                            onClick = { savePngLauncher.launch("proedit_enhanced_${System.currentTimeMillis()}.png") },
                            icon = Icons.Rounded.Download
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VideoAiAssistantWorkspace(
    onOpenVideoStudio: (VideoToolTab) -> Unit,
    onOpenPhotoStudio: (PhotoToolTab) -> Unit,
    onOpenShortsStudio: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WorkspaceInfoCard(
            title = "Free Video AI Capabilities & Honest Hardware Notice",
            body = "Full per-frame neural video matting requires heavy cloud GPUs or bundled segmentation models not included in offline free mode. ProEdit Studio never fakes video cutouts—instead, here are the real free on-device tools ready now.",
            badge = FreeAiTierBadge.FREE_WITH_LIMITS
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioOutline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Available Free On-Device Video Workflows", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

                StudioGradientButton(
                    text = "Open Cinema LUTs, Slow-Mo & Anime Shaders",
                    onClick = { onOpenVideoStudio(VideoToolTab.CINEMA) },
                    icon = Icons.Rounded.MovieFilter,
                    brush = Brush.horizontalGradient(listOf(SapphireBlue, CyanSpark)),
                    testTag = "video_ai_open_cinema_btn"
                )
                StudioGradientButton(
                    text = "Open Image-to-Video Motion & 8 Shorts Templates",
                    onClick = onOpenShortsStudio,
                    icon = Icons.Rounded.VideoLibrary,
                    brush = Brush.horizontalGradient(listOf(CyanSpark, ElectricViolet)),
                    testTag = "video_ai_open_shorts_btn"
                )
                OutlinedButton(
                    onClick = { onOpenPhotoStudio(PhotoToolTab.EFFECTS) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Use Free On-Device Photo Background Cutout & Changer")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WritingToolsWorkspace(
    uiState: FreeAiToolsUiState,
    viewModel: FreeAiToolsViewModel
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val platforms = listOf("Reels & Shorts", "YouTube", "Instagram", "TikTok", "General")

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WorkspaceInfoCard(
            title = "Free AI Writing & Prompt Studio",
            body = "Built-in Caption, Hashtag, Script, Post Idea, and Image Prompt generation works 100% free offline. Optionally connect Qwen 2.5 7B or Mistral 7B via your HF Token for cloud LLM rewrites.",
            badge = FreeAiTierBadge.FREE
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WritingToolMode.entries.forEach { mode ->
                StudioToolChip(
                    label = mode.title,
                    selected = uiState.writingMode == mode,
                    onClick = { viewModel.selectWritingMode(mode) },
                    accentColor = ElectricViolet,
                    testTag = "writing_mode_${mode.name.lowercase()}"
                )
            }
        }

        OutlinedTextField(
            value = uiState.writingTopic,
            onValueChange = viewModel::updateWritingTopic,
            label = { Text("Topic / Video or Photo Idea") },
            placeholder = { Text(uiState.writingMode.placeholderHint) },
            minLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("writing_topic_input"),
            colors = studioFieldColors()
        )

        Text("Tone", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WritingTone.entries.forEach { tone ->
                StudioToolChip(
                    label = tone.label,
                    selected = uiState.writingTone == tone,
                    onClick = { viewModel.selectWritingTone(tone) },
                    accentColor = CyanSpark
                )
            }
        }

        Text("Target Platform", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            platforms.forEach { plat ->
                StudioToolChip(
                    label = plat,
                    selected = uiState.writingPlatform == plat,
                    onClick = { viewModel.selectWritingPlatform(plat) },
                    accentColor = SapphireBlue
                )
            }
        }

        StudioGradientButton(
            text = "Generate Free (On-Device)",
            onClick = { viewModel.generateWritingLocally() },
            icon = Icons.Rounded.EditNote,
            brush = Brush.horizontalGradient(listOf(StudioSuccess, CyanSpark)),
            testTag = "writing_generate_local_btn"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OpenWritingLlmModel.entries.forEach { llm ->
                StudioToolChip(
                    label = llm.displayName,
                    selected = uiState.selectedLlmModel == llm,
                    onClick = { viewModel.selectWritingLlmModel(llm) },
                    accentColor = ElectricViolet,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        OutlinedButton(
            onClick = { viewModel.generateWritingWithOpenLlm() },
            enabled = !uiState.isGeneratingWriting,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("writing_generate_llm_btn")
        ) {
            Text(
                if (uiState.hasHfToken) {
                    "Boost with ${uiState.selectedLlmModel.displayName} (HF Token)"
                } else {
                    "Cloud LLM Boost (Uses Local Fallback Without HF Token)"
                }
            )
        }

        uiState.writingError?.let { StatusBanner(it, isError = true) }
        uiState.writingStatus?.let { StatusBanner(it, isError = false) }

        if (uiState.writingOutput.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioOutline),
                modifier = Modifier.testTag("writing_output_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = uiState.writingOutput,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(uiState.writingOutput))
                                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                        if (uiState.writingMode == WritingToolMode.IMAGE_PROMPT) {
                            OutlinedButton(
                                onClick = { viewModel.sendPromptToImageGen(uiState.writingOutput) }
                            ) {
                                Text("Use in Image Gen")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioToolsWorkspace(
    uiState: FreeAiToolsUiState,
    viewModel: FreeAiToolsViewModel
) {
    val context = LocalContext.current
    val wavPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.cleanupSelectedWav(uri)
        }
    }

    var pendingExportFile by remember { mutableStateOf<File?>(null) }
    val wavExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/wav")
    ) { destUri ->
        val src = pendingExportFile ?: return@rememberLauncherForActivityResult
        if (destUri != null) {
            viewModel.copyFileToUri(src, destUri) { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioToolChip(
                label = "Text-to-Speech",
                selected = uiState.audioSubTab == "tts",
                onClick = { viewModel.selectAudioSubTab("tts") },
                accentColor = CyanSpark,
                modifier = Modifier.weight(1f),
                testTag = "audio_tab_tts"
            )
            StudioToolChip(
                label = "WAV Cleanup",
                selected = uiState.audioSubTab == "cleanup",
                onClick = { viewModel.selectAudioSubTab("cleanup") },
                accentColor = StudioSuccess,
                modifier = Modifier.weight(1f),
                testTag = "audio_tab_cleanup"
            )
            StudioToolChip(
                label = "SFX & Music",
                selected = uiState.audioSubTab == "sfx",
                onClick = { viewModel.selectAudioSubTab("sfx") },
                accentColor = ElectricViolet,
                modifier = Modifier.weight(1f),
                testTag = "audio_tab_sfx"
            )
        }

        if (uiState.playingPreviewLabel != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CyanSpark.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CyanSpark.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Playing: ${uiState.playingPreviewLabel}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    OutlinedButton(onClick = { viewModel.stopAudioPreview() }) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop")
                    }
                }
            }
        }

        when (uiState.audioSubTab) {
            "tts" -> {
                WorkspaceInfoCard(
                    title = "Android On-Device Text-to-Speech",
                    body = uiState.ttsStatus,
                    badge = FreeAiTierBadge.FREE_WITH_LIMITS
                )
                OutlinedTextField(
                    value = uiState.ttsScript,
                    onValueChange = viewModel::updateTtsScript,
                    label = { Text("Voiceover Script") },
                    placeholder = { Text("Type narration to speak aloud or export as WAV...") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tts_script_input"),
                    colors = studioFieldColors()
                )
                StudioLabeledSlider(
                    label = "Speech Rate",
                    valueText = String.format(Locale.US, "%.2fx", uiState.ttsRate),
                    value = uiState.ttsRate,
                    valueRange = 0.6f..1.6f,
                    onValueChange = viewModel::updateTtsRate
                )
                StudioLabeledSlider(
                    label = "Voice Pitch",
                    valueText = String.format(Locale.US, "%.2fx", uiState.ttsPitch),
                    value = uiState.ttsPitch,
                    valueRange = 0.6f..1.5f,
                    onValueChange = viewModel::updateTtsPitch
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioGradientButton(
                        text = "Speak Aloud",
                        onClick = { viewModel.speakTtsPreview() },
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        modifier = Modifier.weight(1f),
                        testTag = "tts_speak_button"
                    )
                    StudioGradientButton(
                        text = if (uiState.isSynthesizingTts) "Rendering..." else "Render WAV",
                        onClick = { viewModel.synthesizeTtsToWav() },
                        enabled = !uiState.isSynthesizingTts,
                        icon = Icons.Rounded.RecordVoiceOver,
                        brush = Brush.horizontalGradient(listOf(SapphireBlue, CyanSpark)),
                        modifier = Modifier.weight(1f),
                        testTag = "tts_render_wav_button"
                    )
                }
                uiState.ttsSynthesizedWavFile?.takeIf { it.exists() && it.length() > 44L }?.let { wav ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.playLocalFilePreview(wav, "TTS Voiceover") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Play WAV")
                        }
                        OutlinedButton(
                            onClick = {
                                pendingExportFile = wav
                                wavExportLauncher.launch("proedit_tts_${System.currentTimeMillis()}.wav")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export WAV")
                        }
                    }
                }
            }
            "cleanup" -> {
                WorkspaceInfoCard(
                    title = "Voice Enhancement & WAV Cleanup",
                    body = "Applies an on-device high-pass DC/rumble filter, noise gate, and peak normalization to uncompressed 16-bit PCM .wav voice recordings.",
                    badge = FreeAiTierBadge.FREE
                )
                StudioGradientButton(
                    text = if (uiState.isCleaningAudio) "Processing WAV..." else "Select 16-bit .WAV File to Clean",
                    onClick = { wavPickerLauncher.launch(arrayOf("audio/wav", "audio/x-wav", "audio/*")) },
                    enabled = !uiState.isCleaningAudio,
                    icon = Icons.Rounded.CleaningServices,
                    brush = Brush.horizontalGradient(listOf(StudioSuccess, CyanSpark)),
                    testTag = "audio_pick_wav_button"
                )
                uiState.cleanedWavFile?.let { cleaned ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.playLocalFilePreview(cleaned, "Cleaned Voice WAV") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Play Cleaned WAV")
                        }
                        OutlinedButton(
                            onClick = {
                                pendingExportFile = cleaned
                                wavExportLauncher.launch("proedit_cleaned_voice_${System.currentTimeMillis()}.wav")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Export Cleaned WAV")
                        }
                    }
                }
            }
            else -> {
                WorkspaceInfoCard(
                    title = "Royalty-Safe Music & Sound Effects (On-Device WAV)",
                    body = "Synthesized locally in ProEdit Studio with zero copyright restrictions or network downloads.",
                    badge = FreeAiTierBadge.FREE
                )
                RoyaltySafeSfx.entries.forEach { sfx ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StudioSurface,
                        border = BorderStroke(1.dp, StudioOutlineSubtle),
                        modifier = Modifier.testTag("sfx_row_${sfx.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sfx.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(sfx.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { viewModel.playSfxPreview(sfx) }) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play")
                                }
                                OutlinedButton(onClick = {
                                    pendingExportFile = viewModel.getOrCreateSfxFile(sfx)
                                    wavExportLauncher.launch("${sfx.id}.wav")
                                }) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Export ${sfx.title}", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
                Text("Built-In Ambient Backing Tracks", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                BuiltInMusicTrack.entries.filter { it != BuiltInMusicTrack.NONE }.forEach { track ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StudioSurface,
                        border = BorderStroke(1.dp, StudioOutlineSubtle)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${track.mood} • ${track.tempoBpm} BPM", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { viewModel.playMusicTrackPreview(track) }) {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play")
                                }
                                OutlinedButton(onClick = {
                                    val file = viewModel.getOrCreateMusicFile(track)
                                    if (file != null) {
                                        pendingExportFile = file
                                        wavExportLauncher.launch("${track.id}.wav")
                                    }
                                }) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Export ${track.title}", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        uiState.audioError?.let { StatusBanner(it, isError = true) }
        uiState.audioStatus?.let { StatusBanner(it, isError = false) }
    }
}

@Composable
fun OpenModelsDirectoryWorkspace(
    onOpenWorkspace: (FreeAiWorkspaceRoute, String) -> Unit
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WorkspaceInfoCard(
            title = "Audited Open-Source AI Models & License Terms",
            body = "Every model below has verified licensing and honest provider terms. Non-commercial models like FLUX.1-dev are intentionally disabled in generators.",
            badge = FreeAiTierBadge.FREE
        )

        FreeAiCatalog.modelDirectory.forEach { entry ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(
                    1.dp,
                    if (entry.commercialApproved) StudioOutline else StudioError.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("model_dir_${entry.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioBadge(text = entry.tierBadge.label, accentColor = entry.tierBadge.accentColor)
                        StudioBadge(
                            text = entry.licenseName,
                            accentColor = if (entry.commercialApproved) ElectricViolet else StudioError,
                            icon = if (entry.commercialApproved) Icons.Rounded.VerifiedUser else Icons.Rounded.WarningAmber
                        )
                    }
                    Text(entry.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("${entry.modality} • ${entry.repoOrEngine}", style = MaterialTheme.typography.labelSmall, color = CyanSpark)
                    Text("License Terms: ${entry.commercialStatus}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("Provider (${entry.providerName}): ${entry.accessTermsNote}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        entry.workspaceRoute?.let { targetRoute ->
                            OutlinedButton(
                                onClick = {
                                    val sub = if (targetRoute == FreeAiWorkspaceRoute.IMAGE_GEN) entry.repoOrEngine else ""
                                    onOpenWorkspace(targetRoute, sub)
                                }
                            ) {
                                Text("Open in Tool")
                            }
                        }
                        if (entry.officialUrl.startsWith("https://")) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(entry.officialUrl))
                                        context.startActivity(intent)
                                    }.onFailure {
                                        Toast.makeText(context, "No browser available to open official model card.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Official Card")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkspaceInfoCard(
    title: String,
    body: String,
    badge: FreeAiTierBadge
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioOutlineSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = badge.accentColor, modifier = Modifier.size(17.dp))
                    Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f, fill = false))
                }
            }
            StudioBadge(text = badge.label, accentColor = badge.accentColor)
            Text(body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
fun StatusBanner(message: String, isError: Boolean) {
    val accent = if (isError) StudioError else StudioSuccess
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )
        }
    }
}

@Composable
fun studioFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricViolet,
    unfocusedBorderColor = StudioOutline,
    focusedLabelColor = ElectricViolet,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = CyanSpark
)
