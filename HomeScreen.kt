package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.NetworkMonitor
import com.example.ui.components.StudioBadge
import com.example.ui.components.StudioGradientButton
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
fun HomeScreen(
    onOpenVideoEditor: () -> Unit,
    onOpenPhotoEditor: () -> Unit,
    onOpenShortsCreator: () -> Unit = {},
    onOpenVideoWithTab: (VideoToolTab) -> Unit = { onOpenVideoEditor() },
    onOpenPhotoWithTab: (PhotoToolTab) -> Unit = { onOpenPhotoEditor() },
    onOpenFreeAiTools: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isOnline by produceState(initialValue = NetworkMonitor.isOnline(context), context) {
        NetworkMonitor.observeConnectivity(context).collect { value = it }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ElectricViolet.copy(alpha = 0.14f),
                            SapphireBlue.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            HomeStudioHeader(isOnline = isOnline)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.home_headline),
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.home_subheadline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            }

            // Flagship Main Modules: Video Editor + AI Photo Editor (preserving original design)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 640.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        StudioModuleCard(
                            title = stringResource(R.string.section_video_editor),
                            subtitle = stringResource(R.string.section_video_subtitle),
                            heroDrawableRes = R.drawable.img_video_studio_hero_1795931430273,
                            badgeText = stringResource(R.string.badge_offline_ready),
                            badgeIcon = Icons.Rounded.OfflineBolt,
                            accentColor = SapphireBlue,
                            buttonBrush = Brush.horizontalGradient(listOf(SapphireBlue, CyanSpark)),
                            capabilities = listOf("Trim & Split", "Merge", "LUT & Slow-Mo", "Historical", "1080p MP4"),
                            ctaLabel = stringResource(R.string.action_open_video_studio),
                            ctaIcon = Icons.Rounded.Movie,
                            testTag = "open_video_editor_button",
                            onClick = onOpenVideoEditor,
                            modifier = Modifier.weight(1f)
                        )
                        StudioModuleCard(
                            title = stringResource(R.string.section_photo_editor),
                            subtitle = stringResource(R.string.section_photo_subtitle),
                            heroDrawableRes = R.drawable.img_photo_studio_hero_1795931430065,
                            badgeText = stringResource(R.string.badge_cloud_ai),
                            badgeIcon = Icons.Rounded.AutoAwesome,
                            accentColor = ElectricViolet,
                            buttonBrush = Brush.horizontalGradient(listOf(ElectricViolet, SapphireBlue)),
                            capabilities = listOf("Beauty 10+", "Anime & Toon", "Free LUTs", "Historical", "AI Magic"),
                            ctaLabel = stringResource(R.string.action_open_photo_studio),
                            ctaIcon = Icons.Rounded.PhotoLibrary,
                            testTag = "open_photo_editor_button",
                            onClick = onOpenPhotoEditor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        StudioModuleCard(
                            title = stringResource(R.string.section_video_editor),
                            subtitle = stringResource(R.string.section_video_subtitle),
                            heroDrawableRes = R.drawable.img_video_studio_hero_1795931430273,
                            badgeText = stringResource(R.string.badge_offline_ready),
                            badgeIcon = Icons.Rounded.OfflineBolt,
                            accentColor = SapphireBlue,
                            buttonBrush = Brush.horizontalGradient(listOf(SapphireBlue, CyanSpark)),
                            capabilities = listOf("Trim & Split", "Merge", "LUT & Slow-Mo", "Historical", "1080p MP4"),
                            ctaLabel = stringResource(R.string.action_open_video_studio),
                            ctaIcon = Icons.Rounded.Movie,
                            testTag = "open_video_editor_button",
                            onClick = onOpenVideoEditor
                        )
                        StudioModuleCard(
                            title = stringResource(R.string.section_photo_editor),
                            subtitle = stringResource(R.string.section_photo_subtitle),
                            heroDrawableRes = R.drawable.img_photo_studio_hero_1795931430065,
                            badgeText = stringResource(R.string.badge_cloud_ai),
                            badgeIcon = Icons.Rounded.AutoAwesome,
                            accentColor = ElectricViolet,
                            buttonBrush = Brush.horizontalGradient(listOf(ElectricViolet, SapphireBlue)),
                            capabilities = listOf("Beauty 10+", "Anime & Toon", "Free LUTs", "Historical", "AI Magic"),
                            ctaLabel = stringResource(R.string.action_open_photo_studio),
                            ctaIcon = Icons.Rounded.PhotoLibrary,
                            testTag = "open_photo_editor_button",
                            onClick = onOpenPhotoEditor
                        )
                    }
                }
            }

            // Completely separate Free AI Tools Home Section
            FreeAiToolsHomeSection(onOpenFreeAiTools = onOpenFreeAiTools)

            // Shorts & Reels Creator Spotlight Card
            ShortsStudioSpotlightCard(onOpenShortsCreator = onOpenShortsCreator)

            // Specialized Studios & Free Effects Quick Launchers
            SpecializedStudiosGrid(
                onOpenCinematicVideo = { onOpenVideoWithTab(VideoToolTab.CINEMA) },
                onOpenHistoricalVideo = { onOpenVideoWithTab(VideoToolTab.STYLE) },
                onOpenBeautyPhoto = { onOpenPhotoWithTab(PhotoToolTab.BEAUTY) },
                onOpenFreeEffects = { onOpenPhotoWithTab(PhotoToolTab.EFFECTS) }
            )

            PrivacyAndAiStatusCard(isOnline = isOnline)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FreeAiToolsHomeSection(onOpenFreeAiTools: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("free_ai_tools_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Free AI Tools",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            StudioBadge(text = "6 CATEGORIES", accentColor = StudioSuccess)
        }

        Surface(
            onClick = onOpenFreeAiTools,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_free_ai_tools_card"),
            shape = RoundedCornerShape(22.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioBadge(
                        text = "FREE + OPEN-SOURCE",
                        accentColor = StudioSuccess,
                        icon = Icons.Rounded.AutoAwesome
                    )
                    StudioBadge(text = "TRANSPARENT LABELS", accentColor = CyanSpark)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Free AI Tools & Open-Source Hub",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "On-device Photo Enhance, 2x Upscale, Old Photo Restore, Writing & Prompts, TTS & WAV Cleanup, Royalty-Safe SFX, plus optional FLUX.1 Schnell & SDXL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Image Gen",
                        "Photo Edit",
                        "Video AI",
                        "Writing & Scripts",
                        "Audio & TTS",
                        "Open Models"
                    ).forEach { cat ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, StudioOutlineSubtle)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                StudioGradientButton(
                    text = "Explore Free AI Tools",
                    onClick = onOpenFreeAiTools,
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    brush = Brush.horizontalGradient(listOf(StudioSuccess, SapphireBlue, ElectricViolet)),
                    testTag = "open_free_ai_tools_button"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortsStudioSpotlightCard(onOpenShortsCreator: () -> Unit) {
    Surface(
        onClick = onOpenShortsCreator,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("open_shorts_creator_card"),
        shape = RoundedCornerShape(22.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, CyanSpark.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioBadge(text = "FREE TEMPLATES", accentColor = StudioSuccess, icon = Icons.Rounded.VideoLibrary)
                StudioBadge(text = "9:16 • 1:1 • 16:9", accentColor = CyanSpark)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Shorts & Reels Creator Studio",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = "8 free template categories: Trending, Motivational, Birthday & Wedding, Travel & Food, Islamic Reminders, Business Promo, Slideshows & Status.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Photo Slideshow", "Islamic Reminders", "Trending", "Royalty-Free Music").forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioSurfaceElevated,
                        border = BorderStroke(1.dp, StudioOutlineSubtle)
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            StudioGradientButton(
                text = "Open Shorts & Reels Studio",
                onClick = onOpenShortsCreator,
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                brush = Brush.horizontalGradient(listOf(CyanSpark, ElectricViolet)),
                testTag = "open_shorts_creator_button"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpecializedStudiosGrid(
    onOpenCinematicVideo: () -> Unit,
    onOpenHistoricalVideo: () -> Unit,
    onOpenBeautyPhoto: () -> Unit,
    onOpenFreeEffects: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Specialized Studios & Free Effects",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 2
        ) {
            MiniStudioLauncherCard(
                title = "Cinematic Video",
                subtitle = "LUTs, Slow-Mo, Fades",
                icon = Icons.Rounded.MovieFilter,
                accentColor = SapphireBlue,
                testTag = "quick_cinematic_studio",
                onClick = onOpenCinematicVideo,
                modifier = Modifier.weight(1f)
            )
            MiniStudioLauncherCard(
                title = "Beauty Portrait",
                subtitle = "10 Free Retouch Tools",
                icon = Icons.Rounded.FaceRetouchingNatural,
                accentColor = ElectricViolet,
                testTag = "quick_beauty_studio",
                onClick = onOpenBeautyPhoto,
                modifier = Modifier.weight(1f)
            )
            MiniStudioLauncherCard(
                title = "Anime & Historical",
                subtitle = "Kingdom, 1920s & Toon",
                icon = Icons.Rounded.FilterVintage,
                accentColor = CyanSpark,
                testTag = "quick_historical_studio",
                onClick = onOpenHistoricalVideo,
                modifier = Modifier.weight(1f)
            )
            MiniStudioLauncherCard(
                title = "Free Effects Pack",
                subtitle = "Anime, LUTs & BG Cutout",
                icon = Icons.Rounded.AutoAwesome,
                accentColor = StudioSuccess,
                testTag = "quick_free_effects",
                onClick = onOpenFreeEffects,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MiniStudioLauncherCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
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
                Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(22.dp))
                StudioBadge(text = "FREE", accentColor = StudioSuccess)
            }
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun HomeStudioHeader(isOnline: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.proedit_app_icon_1795931430599),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.studio_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricViolet
                )
            }
        }

        StudioBadge(
            text = if (isOnline) "AI Online" else "Offline",
            accentColor = if (isOnline) StudioSuccess else StudioWarning,
            icon = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioModuleCard(
    title: String,
    subtitle: String,
    heroDrawableRes: Int,
    badgeText: String,
    badgeIcon: ImageVector,
    accentColor: Color,
    buttonBrush: Brush,
    capabilities: List<String>,
    ctaLabel: String,
    ctaIcon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTag}_card"),
        shape = RoundedCornerShape(24.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
            ) {
                Image(
                    painter = painterResource(id = heroDrawableRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    StudioSurface.copy(alpha = 0.96f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioBadge(
                        text = badgeText,
                        accentColor = accentColor,
                        icon = badgeIcon
                    )
                    Surface(
                        shape = CircleShape,
                        color = StudioSurfaceElevated.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ctaIcon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    capabilities.forEach { cap ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, StudioOutlineSubtle)
                        ) {
                            Text(
                                text = cap,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                StudioGradientButton(
                    text = ctaLabel,
                    onClick = onClick,
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    brush = buttonBrush,
                    testTag = testTag
                )
            }
        }
    }
}

@Composable
private fun PrivacyAndAiStatusCard(isOnline: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutlineSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = ElectricViolet.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = ElectricViolet,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Zero-Login Studio • Minimal Permissions",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.notice_offline_vs_ai) +
                        if (!isOnline) " Currently offline: Cloud AI tools will pause until reconnected." else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
