package com.example.ui.freeai

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.freeai.FreeAiCatalog
import com.example.data.freeai.FreeAiCategory
import com.example.data.freeai.FreeAiTierBadge
import com.example.data.freeai.FreeAiToolCardItem
import com.example.data.freeai.FreeAiToolDestination
import com.example.data.freeai.FreeAiWorkspaceRoute
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioToolChip
import com.example.ui.photo.PhotoToolTab
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.video.VideoToolTab

@Composable
fun FreeAiToolsScreen(
    onNavigateBack: () -> Unit = {},
    onOpenPhotoStudio: (PhotoToolTab) -> Unit = {},
    onOpenVideoStudio: (VideoToolTab) -> Unit = {},
    onOpenShortsStudio: () -> Unit = {},
    viewModel: FreeAiToolsViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.activeWorkspace != FreeAiWorkspaceRoute.HUB) {
        viewModel.navigateToHub()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            FreeAiTopBar(
                activeWorkspace = uiState.activeWorkspace,
                hasHfToken = uiState.hasHfToken,
                onBackClick = {
                    if (uiState.activeWorkspace == FreeAiWorkspaceRoute.HUB) {
                        onNavigateBack()
                    } else {
                        viewModel.navigateToHub()
                    }
                },
                onProviderConfigClick = { viewModel.openProviderConfigDialog() }
            )

            if (uiState.activeWorkspace == FreeAiWorkspaceRoute.HUB) {
                FreeAiCategoryFilterBar(
                    selectedCategory = uiState.selectedCategory,
                    onSelectCategory = viewModel::selectCategory
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (uiState.activeWorkspace) {
                    FreeAiWorkspaceRoute.HUB -> {
                        FreeAiHubContent(
                            uiState = uiState,
                            onLaunchCard = { item ->
                                when (val dest = item.destination) {
                                    is FreeAiToolDestination.Workspace ->
                                        viewModel.openWorkspace(dest.route, dest.subMode)
                                    is FreeAiToolDestination.PhotoStudio ->
                                        onOpenPhotoStudio(dest.tab)
                                    is FreeAiToolDestination.VideoStudio ->
                                        onOpenVideoStudio(dest.tab)
                                    FreeAiToolDestination.ShortsStudio ->
                                        onOpenShortsStudio()
                                }
                            },
                            onOpenModelsDirectory = {
                                viewModel.openWorkspace(FreeAiWorkspaceRoute.MODEL_DIRECTORY)
                            },
                            onOpenProviderConfig = { viewModel.openProviderConfigDialog() }
                        )
                    }
                    FreeAiWorkspaceRoute.IMAGE_GEN -> {
                        ImageGenWorkspace(
                            uiState = uiState,
                            viewModel = viewModel,
                            onOpenPhotoStudio = onOpenPhotoStudio
                        )
                    }
                    FreeAiWorkspaceRoute.PHOTO_ENHANCE_RESTORE -> {
                        PhotoEnhanceRestoreWorkspace(
                            uiState = uiState,
                            viewModel = viewModel
                        )
                    }
                    FreeAiWorkspaceRoute.VIDEO_ASSISTANT -> {
                        VideoAiAssistantWorkspace(
                            onOpenVideoStudio = onOpenVideoStudio,
                            onOpenPhotoStudio = onOpenPhotoStudio,
                            onOpenShortsStudio = onOpenShortsStudio
                        )
                    }
                    FreeAiWorkspaceRoute.WRITING -> {
                        WritingToolsWorkspace(
                            uiState = uiState,
                            viewModel = viewModel
                        )
                    }
                    FreeAiWorkspaceRoute.AUDIO_STUDIO -> {
                        AudioToolsWorkspace(
                            uiState = uiState,
                            viewModel = viewModel
                        )
                    }
                    FreeAiWorkspaceRoute.MODEL_DIRECTORY -> {
                        OpenModelsDirectoryWorkspace(
                            onOpenWorkspace = { route, sub -> viewModel.openWorkspace(route, sub) }
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    if (uiState.showProviderDialog) {
        ProviderTokenConfigDialog(
            hasExistingToken = uiState.hasHfToken,
            onSaveToken = viewModel::saveHuggingFaceToken,
            onClearToken = viewModel::clearHuggingFaceToken,
            onDismiss = viewModel::dismissProviderConfigDialog
        )
    }
}

@Composable
private fun FreeAiTopBar(
    activeWorkspace: FreeAiWorkspaceRoute,
    hasHfToken: Boolean,
    onBackClick: () -> Unit,
    onProviderConfigClick: () -> Unit
) {
    val title = when (activeWorkspace) {
        FreeAiWorkspaceRoute.HUB -> "Free AI Tools"
        FreeAiWorkspaceRoute.IMAGE_GEN -> "Open-Source Image Gen"
        FreeAiWorkspaceRoute.PHOTO_ENHANCE_RESTORE -> "Photo Enhance & Restore"
        FreeAiWorkspaceRoute.VIDEO_ASSISTANT -> "Video AI Tools"
        FreeAiWorkspaceRoute.WRITING -> "AI Writing & Prompts"
        FreeAiWorkspaceRoute.AUDIO_STUDIO -> "AI Audio, TTS & SFX"
        FreeAiWorkspaceRoute.MODEL_DIRECTORY -> "Open-Source Model Directory"
    }

    Surface(
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutlineSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("free_ai_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = if (activeWorkspace == FreeAiWorkspaceRoute.HUB) {
                            "On-Device + Open-Source AI Hub"
                        } else {
                            "Free AI Tools Workspace"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanSpark
                    )
                }
            }

            Surface(
                onClick = onProviderConfigClick,
                shape = RoundedCornerShape(50),
                color = if (hasHfToken) StudioSuccess.copy(alpha = 0.14f) else StudioSurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (hasHfToken) StudioSuccess.copy(alpha = 0.45f) else StudioOutline
                ),
                modifier = Modifier.testTag("free_ai_provider_setup_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = "Provider Setup",
                        tint = if (hasHfToken) StudioSuccess else StudioWarning,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (hasHfToken) "HF Token Set" else "Provider Key",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun FreeAiCategoryFilterBar(
    selectedCategory: FreeAiCategory,
    onSelectCategory: (FreeAiCategory) -> Unit
) {
    Surface(
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutlineSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FreeAiCategory.entries.forEach { cat ->
                StudioToolChip(
                    label = cat.label,
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    accentColor = when (cat) {
                        FreeAiCategory.IMAGE_GEN -> ElectricViolet
                        FreeAiCategory.PHOTO_EDIT -> StudioSuccess
                        FreeAiCategory.VIDEO -> SapphireBlue
                        FreeAiCategory.WRITING -> CyanSpark
                        FreeAiCategory.AUDIO -> ElectricViolet
                        else -> CyanSpark
                    },
                    testTag = "free_ai_cat_${cat.name.lowercase()}"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FreeAiHubContent(
    uiState: FreeAiToolsUiState,
    onLaunchCard: (FreeAiToolCardItem) -> Unit,
    onOpenModelsDirectory: () -> Unit,
    onOpenProviderConfig: () -> Unit
) {
    // Hero Banner with transparent labeling legend
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ElectricViolet.copy(alpha = 0.18f),
                            SapphireBlue.copy(alpha = 0.14f),
                            CyanSpark.copy(alpha = 0.10f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioBadge(text = "TRANSPARENT AI", accentColor = CyanSpark, icon = Icons.Rounded.Shield)
                    StudioBadge(
                        text = if (uiState.hasHfToken) "HF Token Ready" else "On-Device Active",
                        accentColor = if (uiState.hasHfToken) StudioSuccess else ElectricViolet
                    )
                }
                Text(
                    text = "Creative AI, Honesty First.",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = "Photo enhance, restoration, beauty, LUTs, writing, TTS, WAV cleanup & SFX run locally for free. Cloud diffusion (FLUX.1 Schnell & SDXL) uses your own Hugging Face token cleanly without hidden billing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FreeAiTierBadge.entries.forEach { tier ->
                        StudioBadge(text = tier.label, accentColor = tier.accentColor)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenModelsDirectory) {
                        Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Model Licenses")
                    }
                    OutlinedButton(onClick = onOpenProviderConfig) {
                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (uiState.hasHfToken) "Update HF Token" else "Add HF Token")
                    }
                }
            }
        }
    }

    val filteredTools = remember(uiState.selectedCategory) {
        if (uiState.selectedCategory == FreeAiCategory.ALL) {
            FreeAiCatalog.toolCards
        } else {
            FreeAiCatalog.toolCards.filter { it.category == uiState.selectedCategory }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        filteredTools.forEach { item ->
            FreeAiToolCard(
                item = item,
                onClick = { onLaunchCard(item) }
            )
        }
    }
}

@Composable
private fun FreeAiToolCard(
    item: FreeAiToolCardItem,
    onClick: () -> Unit
) {
    val catAccent: Color = when (item.category) {
        FreeAiCategory.IMAGE_GEN -> ElectricViolet
        FreeAiCategory.PHOTO_EDIT -> StudioSuccess
        FreeAiCategory.VIDEO -> SapphireBlue
        FreeAiCategory.WRITING -> CyanSpark
        FreeAiCategory.AUDIO -> ElectricViolet
        FreeAiCategory.MODELS, FreeAiCategory.ALL -> CyanSpark
    }
    val catIcon: ImageVector = when (item.category) {
        FreeAiCategory.IMAGE_GEN -> Icons.Rounded.AutoAwesome
        FreeAiCategory.PHOTO_EDIT -> Icons.Rounded.PhotoFilter
        FreeAiCategory.VIDEO -> Icons.Rounded.MovieFilter
        FreeAiCategory.WRITING -> Icons.Rounded.Create
        FreeAiCategory.AUDIO -> Icons.Rounded.GraphicEq
        FreeAiCategory.MODELS, FreeAiCategory.ALL -> Icons.Rounded.Hub
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutlineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("free_ai_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = catAccent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, catAccent.copy(alpha = 0.4f)),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(catIcon, contentDescription = null, tint = catAccent, modifier = Modifier.size(22.dp))
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                StudioBadge(text = item.tierBadge.label, accentColor = item.tierBadge.accentColor)
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = item.providerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanSpark
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open ${item.title}",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ProviderTokenConfigDialog(
    hasExistingToken: Boolean,
    onSaveToken: (String) -> Unit,
    onClearToken: () -> Unit,
    onDismiss: () -> Unit
) {
    var tokenInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        title = {
            Text(
                text = "Optional Hugging Face Token",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Only required if you want to run cloud models like FLUX.1 Schnell, SDXL, or Qwen 2.5 via Hugging Face Router. Free On-Device tools work without any token.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "Security: Your token is stored privately on this device only and is never hardcoded in source code or shared.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanSpark
                )
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text(if (hasExistingToken) "Enter New HF Token (hf_...)" else "Hugging Face Access Token (hf_...)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hf_token_input"),
                    colors = studioFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveToken(tokenInput) },
                enabled = tokenInput.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                modifier = Modifier.testTag("hf_token_save_button")
            ) {
                Text("Save Token", color = Color.White)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (hasExistingToken) {
                    TextButton(
                        onClick = onClearToken,
                        modifier = Modifier.testTag("hf_token_clear_button")
                    ) {
                        Text("Clear Token", color = StudioWarning)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        }
    )
}
