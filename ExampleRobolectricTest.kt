package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.media3.common.util.UnstableApi
import androidx.test.core.app.ApplicationProvider
import com.example.data.freeai.FreeAiCatalog
import com.example.data.freeai.FreeAiCategory
import com.example.data.freeai.FreeAiLocalProcessors
import com.example.data.freeai.FreeAiRemoteResult
import com.example.data.freeai.FreeAiTierBadge
import com.example.data.freeai.HuggingFaceInferenceClient
import com.example.data.freeai.ImageGenStyle
import com.example.data.freeai.OpenImageModel
import com.example.data.freeai.RoyaltySafeSfx
import com.example.data.freeai.SecureProviderConfigStore
import com.example.data.freeai.WritingTone
import com.example.data.freeai.WritingToolMode
import com.example.data.media.AnimeCartoonStyle
import com.example.data.media.BackgroundReplacementConfig
import com.example.data.media.BeautyAdjustments
import com.example.data.media.BuiltInMusicTrack
import com.example.data.media.CinematicLutPreset
import com.example.data.media.HairColorPreset
import com.example.data.media.HealSpot
import com.example.data.media.HistoricalEraPreset
import com.example.data.media.LocalBgPreset
import com.example.data.media.MakeupPreset
import com.example.data.media.PhotoAdjustments
import com.example.data.media.PhotoAspectPreset
import com.example.data.media.PhotoBeautyProcessor
import com.example.data.media.PhotoExportFormat
import com.example.data.media.PhotoProcessor
import com.example.data.media.PhotoStylizeProcessor
import com.example.data.media.ShortsAspectFormat
import com.example.data.media.ShortsCategory
import com.example.data.media.ShortsTemplateCatalog
import com.example.data.media.StudioAudioLibrary
import com.example.data.media.VideoAspectPreset
import com.example.data.media.VideoEditConfig
import com.example.data.media.VideoExportManager
import com.example.data.media.VideoExportResolution
import com.example.data.media.VideoTransitionStyle
import com.example.ui.navigation.ProEditAppNavigation
import com.example.ui.photo.PhotoEditorScreen
import com.example.ui.photo.PhotoEditorViewModel
import com.example.ui.photo.PhotoSaveState
import com.example.ui.photo.PhotoToolTab
import com.example.ui.shorts.ShortsCreatorScreen
import com.example.ui.shorts.ShortsCreatorViewModel
import com.example.ui.shorts.ShortsExportState
import com.example.ui.shorts.ShortsToolTab
import com.example.ui.theme.ProEditStudioTheme
import com.example.ui.video.VideoEditorScreen
import com.example.ui.video.VideoEditorViewModel
import com.example.ui.video.VideoToolTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@kotlin.OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val mainDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `app name matches ProEdit Studio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ProEdit Studio", appName)
    }

    @Test
    fun `navigation opens video editor and photo editor and returns home`() {
        composeTestRule.setContent {
            ProEditStudioTheme {
                ProEditAppNavigation()
            }
        }
        composeTestRule.waitForIdle()

        // Home displays both studio cards
        composeTestRule.onNodeWithTag("open_video_editor_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_photo_editor_button").performScrollTo().assertIsDisplayed()

        // Open Video Editor via CTA button
        composeTestRule.onNodeWithTag("open_video_editor_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("import_video_button").assertIsDisplayed()

        // Back button returns to Home
        composeTestRule.onNodeWithTag("video_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_photo_editor_button").performScrollTo().assertIsDisplayed()

        // Open AI Photo Editor via CTA button
        composeTestRule.onNodeWithTag("open_photo_editor_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("import_photo_button").assertIsDisplayed()

        // Back button returns to Home
        composeTestRule.onNodeWithTag("photo_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_video_editor_button").performScrollTo().assertIsDisplayed()

        // Studio card surface click opens Video Editor
        composeTestRule.onNodeWithTag("open_video_editor_button_card").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("import_video_button").assertIsDisplayed()

        // Bottom navigation switches to AI Photo Editor and back to Home
        composeTestRule.onNodeWithTag("nav_photo").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("import_photo_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_photo_editor_button_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `video viewModel manages trim bounds nudging rotation crop and reset`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = VideoEditorViewModel(app)

        // Simulate Media3 player resolving a 10s 1920x1080 video
        vm.onPlayerMetadataResolved(durationMs = 10_000L, width = 1920, height = 1080)
        var state = vm.uiState.value
        assertEquals(10_000L, state.metadata.durationMs)
        assertEquals(0L, state.editConfig.trimStartMs)
        assertEquals(10_000L, state.editConfig.trimEndMs)

        // Nudge start/end and clamp
        vm.nudgeTrimStart(1_500L)
        vm.nudgeTrimEnd(-2_000L)
        state = vm.uiState.value
        assertEquals(1_500L, state.editConfig.trimStartMs)
        assertEquals(8_000L, state.editConfig.trimEndMs)

        // Set in/out from playhead
        vm.updatePlaybackState(isPlaying = false, positionMs = 3_000L)
        vm.setTrimStartToPlayhead()
        vm.updatePlaybackState(isPlaying = false, positionMs = 7_000L)
        vm.setTrimEndToPlayhead()
        state = vm.uiState.value
        assertEquals(3_000L, state.editConfig.trimStartMs)
        assertEquals(7_000L, state.editConfig.trimEndMs)

        // Rotation, aspect crop, overlay text, resolution
        vm.rotate90()
        vm.rotate90()
        vm.selectAspectPreset(VideoAspectPreset.SQUARE_1_1)
        vm.updateOverlayText("Cinema Cut")
        vm.selectResolution(VideoExportResolution.HD_720P)
        state = vm.uiState.value
        assertEquals(180, state.editConfig.rotationDegrees)
        assertEquals(VideoAspectPreset.SQUARE_1_1, state.editConfig.aspectPreset)
        assertEquals("Cinema Cut", state.editConfig.overlayText)
        assertEquals(VideoExportResolution.HD_720P, state.editConfig.resolution)

        // Reset restores defaults while preserving video duration
        vm.resetEdits()
        state = vm.uiState.value
        assertEquals(0L, state.editConfig.trimStartMs)
        assertEquals(10_000L, state.editConfig.trimEndMs)
        assertEquals(0, state.editConfig.rotationDegrees)
        assertEquals("", state.editConfig.overlayText)
    }

    @OptIn(UnstableApi::class)
    @Test
    fun `video export manager builds Media3 effects for 720p and 1080p`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = VideoExportManager(context)

        val config720 = VideoEditConfig(
            rotationDegrees = 90,
            aspectPreset = VideoAspectPreset.SQUARE_1_1,
            overlayText = "ProEdit",
            resolution = VideoExportResolution.HD_720P
        )
        val effects720 = manager.buildVideoEffects(
            config = config720,
            sourceWidth = 1920,
            sourceHeight = 1080,
            includeResolutionScaling = true
        )
        // Rotate + Crop + Presentation(720p) + OverlayEffect
        assertEquals(4, effects720.size)

        val config1080 = VideoEditConfig(
            rotationDegrees = 0,
            aspectPreset = VideoAspectPreset.ORIGINAL,
            overlayText = "",
            resolution = VideoExportResolution.FHD_1080P
        )
        val effects1080 = manager.buildVideoEffects(
            config = config1080,
            sourceWidth = 1920,
            sourceHeight = 1080,
            includeResolutionScaling = true
        )
        // Only Presentation(1080p)
        assertEquals(1, effects1080.size)

        val configPortraitLongOverlay = VideoEditConfig(
            rotationDegrees = 0,
            aspectPreset = VideoAspectPreset.PORTRAIT_9_16,
            overlayText = "ProEdit Studio Cinema Export Title",
            resolution = VideoExportResolution.HD_720P
        )
        val effectsPortrait = manager.buildVideoEffects(
            config = configPortraitLongOverlay,
            sourceWidth = 1920,
            sourceHeight = 1080,
            includeResolutionScaling = true
        )
        // Crop(9:16) + Presentation(720p) + scaled OverlayEffect
        assertEquals(3, effectsPortrait.size)
    }

    @Test
    fun `photo viewModel imports adjusts resets and exports jpeg and png`(): Unit = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val sourceFile = File(app.cacheDir, "test_photo_input.png")
        val inputBmp = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawColor(Color.rgb(60, 110, 200))
        }
        sourceFile.outputStream().use { inputBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val vm = PhotoEditorViewModel(app)
        vm.onPhotoSelected(Uri.fromFile(sourceFile))
        for (i in 0 until 40) {
            if (!vm.uiState.value.isLoadingImage) break
            delay(50)
        }

        var state = vm.uiState.value
        assertEquals(null, state.loadError)
        assertNotNull(state.originalBitmap)
        assertEquals(120, state.previewBitmap?.width)

        // Apply adjustments + crop + blur
        vm.updateBrightness(25f)
        vm.updateContrast(1.25f)
        vm.updateSaturation(1.4f)
        vm.rotate90()
        vm.selectAspectPreset(PhotoAspectPreset.SQUARE_1_1)
        vm.toggleBlur(true)
        mainDispatcher.scheduler.advanceTimeBy(100)
        mainDispatcher.scheduler.runCurrent()
        for (i in 0 until 60) {
            val bmp = vm.uiState.value.previewBitmap
            if (bmp != null && bmp.width == bmp.height) break
            delay(50)
        }

        state = vm.uiState.value
        assertTrue(state.adjustments.hasAnyChanges)
        val editedBmp = state.previewBitmap!!
        assertEquals(80, editedBmp.width)
        assertEquals(80, editedBmp.height)
        assertTrue(editedBmp !== state.originalBitmap)

        // Reset only color sliders keeps crop/rotation
        vm.resetColorSliders()
        mainDispatcher.scheduler.advanceTimeBy(100)
        mainDispatcher.scheduler.runCurrent()
        for (i in 0 until 60) {
            if (vm.uiState.value.adjustments.brightness == 0f) break
            delay(50)
        }
        state = vm.uiState.value
        assertEquals(0f, state.adjustments.brightness)
        assertEquals(90, state.adjustments.rotationDegrees)

        // Export JPEG
        val outJpg = File(app.cacheDir, "test_photo_output.jpg")
        vm.selectExportFormat(PhotoExportFormat.JPEG)
        vm.saveEditedPhoto(Uri.fromFile(outJpg))
        for (i in 0 until 40) {
            if (vm.uiState.value.saveState !is PhotoSaveState.Saving) break
            delay(50)
        }
        assertTrue(vm.uiState.value.saveState is PhotoSaveState.Saved)
        assertTrue(outJpg.exists() && outJpg.length() > 0L)
        val decodedJpg = BitmapFactory.decodeFile(outJpg.absolutePath)
        assertNotNull(decodedJpg)
        assertEquals(80, decodedJpg.width)
        assertEquals(80, decodedJpg.height)

        // Export PNG
        val outPng = File(app.cacheDir, "test_photo_output.png")
        vm.selectExportFormat(PhotoExportFormat.PNG)
        vm.saveEditedPhoto(Uri.fromFile(outPng))
        for (i in 0 until 40) {
            if (vm.uiState.value.saveState !is PhotoSaveState.Saving) break
            delay(50)
        }
        assertTrue(vm.uiState.value.saveState is PhotoSaveState.Saved)
        assertTrue(outPng.exists() && outPng.length() > 0L)
        val decodedPng = BitmapFactory.decodeFile(outPng.absolutePath)
        assertNotNull(decodedPng)
        assertEquals(80, decodedPng.width)
        assertEquals(80, decodedPng.height)

        sourceFile.delete()
        outJpg.delete()
        outPng.delete()
    }

    @Test
    fun `photo processor crops and rotates bitmap accurately`() = runBlocking {
        val source = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)
        val adjustments = PhotoAdjustments(
            rotationDegrees = 90,
            aspectPreset = PhotoAspectPreset.SQUARE_1_1,
            brightness = 15f,
            blurEnabled = true
        )
        val edited = PhotoProcessor.renderEditedBitmap(source, adjustments)
        assertEquals(edited.width, edited.height)
        assertTrue(edited.width > 0)
    }

    @Test
    fun `photo editor screen tabs and controls update state interactively`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val sourceFile = File(app.cacheDir, "ui_photo_input.png")
        val inputBmp = Bitmap.createBitmap(100, 60, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawColor(Color.rgb(90, 120, 220))
        }
        sourceFile.outputStream().use { inputBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val vm = PhotoEditorViewModel(app)
        vm.onPhotoSelected(Uri.fromFile(sourceFile))
        for (i in 0 until 40) {
            if (!vm.uiState.value.isLoadingImage) break
            delay(50)
        }

        composeTestRule.setContent {
            ProEditStudioTheme {
                PhotoEditorScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        // Crop & Rotate tab
        composeTestRule.onNodeWithTag("photo_tab_crop").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(PhotoToolTab.CROP, vm.uiState.value.selectedTool)
        composeTestRule.onNodeWithTag("photo_rotate_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("photo_aspect_square_1_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(90, vm.uiState.value.adjustments.rotationDegrees)
        assertEquals(PhotoAspectPreset.SQUARE_1_1, vm.uiState.value.adjustments.aspectPreset)

        // Depth Blur tab
        composeTestRule.onNodeWithTag("photo_tab_blur").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("photo_blur_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.uiState.value.adjustments.blurEnabled)

        // AI Tools tab (Free-tier Auto-Grade + Blaze tools visible)
        composeTestRule.onNodeWithTag("photo_tab_ai_tools").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_auto_grade_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_remove_bg_button").performScrollTo().assertIsDisplayed()

        // Save tab
        composeTestRule.onNodeWithTag("photo_tab_save").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("photo_format_png").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(PhotoExportFormat.PNG, vm.uiState.value.exportFormat)
        composeTestRule.onNodeWithTag("save_photo_button").performScrollTo().assertIsDisplayed()

        sourceFile.delete()
        Unit
    }

    @Test
    fun `video editor screen tabs trim rotate and export controls update state interactively`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = VideoEditorViewModel(app)
        vm.onVideoSelected(Uri.parse("content://media/external/video/media/999"))
        vm.onPlayerMetadataResolved(durationMs = 10_000L, width = 1920, height = 1080)

        composeTestRule.setContent {
            ProEditStudioTheme {
                VideoEditorScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        // Trim tab + precision nudge buttons
        composeTestRule.onNodeWithTag("trim_start_plus_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("trim_end_minus_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(500L, vm.uiState.value.editConfig.trimStartMs)
        assertEquals(9_500L, vm.uiState.value.editConfig.trimEndMs)

        // Frame tab (rotate + aspect crop)
        composeTestRule.onNodeWithTag("video_tab_frame").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VideoToolTab.FRAME, vm.uiState.value.selectedTool)
        composeTestRule.onNodeWithTag("video_rotate_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("video_aspect_square_1_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(90, vm.uiState.value.editConfig.rotationDegrees)
        assertEquals(VideoAspectPreset.SQUARE_1_1, vm.uiState.value.editConfig.aspectPreset)

        // Overlay & Audio tabs
        composeTestRule.onNodeWithTag("video_tab_overlay").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_overlay_input").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("video_tab_audio").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_mute_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.uiState.value.editConfig.muteOriginalAudio)

        // Export tab (720p selection + export CTA)
        composeTestRule.onNodeWithTag("video_tab_export").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_res_720").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VideoExportResolution.HD_720P, vm.uiState.value.editConfig.resolution)
        composeTestRule.onNodeWithTag("export_video_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `navigation opens shorts creator and quick-launch studios cleanly`() {
        composeTestRule.setContent {
            ProEditStudioTheme {
                ProEditAppNavigation()
            }
        }
        composeTestRule.waitForIdle()

        // Open Shorts Creator from spotlight card
        composeTestRule.onNodeWithTag("open_shorts_creator_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shorts_import_photos_button").assertIsDisplayed()

        // Back button returns to Home
        composeTestRule.onNodeWithTag("shorts_back_button").performClick()
        composeTestRule.waitForIdle()

        // Quick launch Beauty Studio -> opens Photo Editor
        composeTestRule.onNodeWithTag("quick_beauty_studio").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("import_photo_button").assertIsDisplayed()

        // Switch to Shorts via bottom navigation bar
        composeTestRule.onNodeWithTag("nav_shorts").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shorts_tab_templates").assertIsDisplayed()

        // Return Home and verify Cinematic quick launch -> opens Video Editor
        composeTestRule.onNodeWithTag("nav_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_cinematic_studio").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("import_video_button").assertIsDisplayed()
    }

    @Test
    fun `shorts creator catalog and viewModel manage all 8 template categories and settings`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        assertEquals(8, ShortsCategory.entries.size)
        ShortsCategory.entries.forEach { category ->
            assertTrue(
                "Missing free template for ${category.name}",
                ShortsTemplateCatalog.allTemplates.any { it.category == category && it.isFree }
            )
        }

        val vm = ShortsCreatorViewModel(app)
        vm.selectCategory(ShortsCategory.ISLAMIC_REMINDERS)
        var state = vm.uiState.value
        assertEquals(ShortsCategory.ISLAMIC_REMINDERS, state.selectedCategory)
        assertEquals(BuiltInMusicTrack.ISLAMIC_SERENE, state.builtInMusic)
        assertEquals(ShortsAspectFormat.REELS_9_16, state.aspectFormat)

        vm.selectAspectFormat(ShortsAspectFormat.SQUARE_1_1)
        vm.updateHeadline("RAMADAN REMINDER")
        vm.updateSubheadline("Patience & Gratitude")
        vm.selectTransition(VideoTransitionStyle.KEN_BURNS)
        vm.selectResolution(VideoExportResolution.HD_720P)
        state = vm.uiState.value
        assertEquals(ShortsAspectFormat.SQUARE_1_1, state.aspectFormat)
        assertEquals("RAMADAN REMINDER", state.headlineText)
        assertEquals(VideoTransitionStyle.KEN_BURNS, state.transitionStyle)
        assertEquals(VideoExportResolution.HD_720P, state.resolution)

        val slides = listOf(Uri.parse("content://photo/1"), Uri.parse("content://photo/2"))
        vm.onPhotoSlidesSelected(slides)
        assertEquals(0, vm.uiState.value.activeSlideIndex)
        vm.advancePreviewSlide()
        assertEquals(1, vm.uiState.value.activeSlideIndex)
        vm.advancePreviewSlide()
        assertEquals(0, vm.uiState.value.activeSlideIndex)

        // Exporting with empty media safely remains Idle
        val emptyVm = ShortsCreatorViewModel(app)
        emptyVm.startExport(Uri.parse("content://out/empty.mp4"))
        assertTrue(emptyVm.uiState.value.exportState is ShortsExportState.Idle)
    }

    @Test
    fun `shorts creator screen interactive tabs and templates update viewModel`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = ShortsCreatorViewModel(app)

        composeTestRule.setContent {
            ProEditStudioTheme {
                ShortsCreatorScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("shorts_cat_islamic_reminders").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ShortsCategory.ISLAMIC_REMINDERS, vm.uiState.value.selectedCategory)

        composeTestRule.onNodeWithTag("shorts_tab_media").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ShortsToolTab.MEDIA, vm.uiState.value.selectedTool)
        composeTestRule.onNodeWithTag("shorts_aspect_wide_16_9").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ShortsAspectFormat.WIDE_16_9, vm.uiState.value.aspectFormat)

        composeTestRule.onNodeWithTag("shorts_tab_music").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shorts_music_epic_royal").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(BuiltInMusicTrack.EPIC_ROYAL, vm.uiState.value.builtInMusic)

        composeTestRule.onNodeWithTag("shorts_tab_export").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shorts_res_720").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VideoExportResolution.HD_720P, vm.uiState.value.resolution)
    }

    @OptIn(UnstableApi::class)
    @Test
    fun `video viewModel split merge cinema LUTs slowmo anime and historical build valid Media3 effects`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = VideoEditorViewModel(app)
        vm.onVideoSelected(Uri.parse("content://media/external/video/media/101"))
        vm.onPlayerMetadataResolved(durationMs = 12_000L, width = 1920, height = 1080)

        // Split active clip at 5_000ms playhead
        vm.updatePlaybackState(isPlaying = false, positionMs = 5_000L)
        vm.splitActiveClipAtPlayhead()
        var state = vm.uiState.value
        assertEquals(2, state.editConfig.clips.size)
        assertEquals(0L, state.editConfig.clips[0].trimStartMs)
        assertEquals(5_000L, state.editConfig.clips[0].trimEndMs)
        assertEquals(5_000L, state.editConfig.clips[1].trimStartMs)
        assertEquals(12_000L, state.editConfig.clips[1].trimEndMs)

        // Remove second split segment
        vm.removeClipSegment(1)
        assertEquals(1, vm.uiState.value.editConfig.clips.size)

        // Apply Cinematic LUT, 3D LUT cube, Slow-Mo 0.5x, Fade, Anime & Historical
        vm.selectLutPreset(CinematicLutPreset.TEAL_ORANGE)
        vm.toggle3dLut(true)
        vm.updatePlaybackSpeed(0.5f)
        vm.selectTransition(VideoTransitionStyle.ZOOM_IN)
        vm.toggleFadeInOut(true)
        vm.selectAnimeStyle(AnimeCartoonStyle.ANIME_CEL)
        vm.selectHistoricalPreset(HistoricalEraPreset.ANCIENT_KINGDOM, applyDefaultTitle = true)
        vm.selectBuiltInMusic(BuiltInMusicTrack.EPIC_ROYAL)

        state = vm.uiState.value
        assertEquals(CinematicLutPreset.TEAL_ORANGE, state.editConfig.lutPreset)
        assertEquals(0.5f, state.editConfig.playbackSpeed, 0.001f)
        assertEquals(AnimeCartoonStyle.ANIME_CEL, state.editConfig.animeStyle)
        assertEquals(HistoricalEraPreset.ANCIENT_KINGDOM, state.editConfig.historicalPreset)
        assertEquals("THE ANCIENT KINGDOM", state.editConfig.overlayText)
        assertEquals(BuiltInMusicTrack.EPIC_ROYAL, state.editConfig.builtInMusic)

        // Verify VideoExportManager assembles Zoom + Presentation + 3D LUT + RgbMatrix + OverlayEffect
        val effects = VideoExportManager(app).buildVideoEffects(
            config = state.editConfig,
            sourceWidth = 1920,
            sourceHeight = 1080,
            includeResolutionScaling = true
        )
        assertEquals(5, effects.size)
    }

    @Test
    fun `video studio UI panels switch clips cinema and anime historical tabs`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = VideoEditorViewModel(app)
        vm.onVideoSelected(Uri.parse("content://media/external/video/media/777"))
        vm.onPlayerMetadataResolved(durationMs = 10_000L, width = 1920, height = 1080)
        vm.updatePlaybackState(isPlaying = false, positionMs = 4_000L)

        composeTestRule.setContent {
            ProEditStudioTheme {
                VideoEditorScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        // Split & Merge tab
        composeTestRule.onNodeWithTag("video_tab_clips").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VideoToolTab.CLIPS, vm.uiState.value.selectedTool)
        composeTestRule.onNodeWithTag("video_split_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, vm.uiState.value.editConfig.clips.size)

        // Cinema & LUT tab
        composeTestRule.onNodeWithTag("video_tab_cinema").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_lut_teal_orange").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("video_speed_50").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("video_fade_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(CinematicLutPreset.TEAL_ORANGE, vm.uiState.value.editConfig.lutPreset)
        assertEquals(0.5f, vm.uiState.value.editConfig.playbackSpeed, 0.01f)
        assertTrue(vm.uiState.value.editConfig.fadeInOutEnabled)

        // Anime & Historical tab
        composeTestRule.onNodeWithTag("video_tab_style").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_anime_anime_cel").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("video_history_royal_palace").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(AnimeCartoonStyle.ANIME_CEL, vm.uiState.value.editConfig.animeStyle)
        assertEquals(HistoricalEraPreset.ROYAL_PALACE, vm.uiState.value.editConfig.historicalPreset)
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun `beauty and stylize processors apply real pixel effects and local bg cutout`() {
        // 1. Tap-to-heal blemish spot restores surrounding skin color
        val skinBmp = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888).apply {
            val canvas = Canvas(this)
            canvas.drawColor(Color.rgb(215, 165, 138))
            val blemishPaint = android.graphics.Paint().apply { color = Color.rgb(60, 20, 20) }
            canvas.drawCircle(40f, 40f, 2f, blemishPaint)
        }
        val healed = PhotoBeautyProcessor.applyBeautyEdits(
            source = skinBmp,
            beauty = BeautyAdjustments(
                skinSmoothing = 0.5f,
                autoBlemishClean = true,
                healSpots = listOf(HealSpot(0.5f, 0.5f, radiusNorm = 0.06f)),
                teethWhitening = 0.4f,
                eyeEnhancement = 0.4f,
                makeupPreset = MakeupPreset.SOFT_ROSE,
                hairColorPreset = HairColorPreset.AUBURN_COPPER,
                faceLighting = 0.35f,
                reshapeSlim = 0.12f,
                naturalRetouchActive = true
            )
        )
        assertEquals(80, healed.width)
        assertEquals(80, healed.height)
        assertTrue(Color.red(healed.getPixel(40, 40)) > 150)

        // 2. Manga Ink produces grayscale monochrome output
        val colorSample = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            val canvas = Canvas(this)
            canvas.drawColor(Color.rgb(40, 120, 230))
            val fgPaint = android.graphics.Paint().apply { color = Color.rgb(235, 175, 120) }
            canvas.drawRect(18f, 16f, 46f, 50f, fgPaint)
        }
        val manga = PhotoStylizeProcessor.applyAnimeCartoonStyle(colorSample, AnimeCartoonStyle.MANGA_INK)
        val mp = manga.getPixel(32, 32)
        assertEquals(Color.red(mp), Color.green(mp))
        assertEquals(Color.green(mp), Color.blue(mp))

        // 3. Historical preset + banner & Local BG Cutout produce distinct pixels
        val historical = PhotoStylizeProcessor.applyHistoricalPreset(
            source = colorSample,
            preset = HistoricalEraPreset.ANCIENT_KINGDOM,
            titleText = "THE ANCIENT KINGDOM"
        )
        assertNotEquals(colorSample.getPixel(10, 10), historical.getPixel(10, 10))

        val cutout = PhotoStylizeProcessor.applyLocalBackgroundReplacement(
            source = colorSample,
            config = BackgroundReplacementConfig(preset = LocalBgPreset.STUDIO_OBSIDIAN)
        )
        // Top-left corner matches original blue backdrop and gets replaced with dark obsidian studio tone
        assertTrue(Color.blue(cutout.getPixel(0, 0)) < 80)
    }

    @Test
    fun `photo studio beauty and free effects tabs update state and render preview`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val sourceFile = File(app.cacheDir, "ui_beauty_effects_input.png")
        val inputBmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawColor(Color.rgb(200, 150, 130))
        }
        sourceFile.outputStream().use { inputBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val vm = PhotoEditorViewModel(app)
        vm.onPhotoSelected(Uri.fromFile(sourceFile))
        for (i in 0 until 40) {
            if (!vm.uiState.value.isLoadingImage) break
            delay(50)
        }

        composeTestRule.setContent {
            ProEditStudioTheme {
                PhotoEditorScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        // Beauty tab
        composeTestRule.onNodeWithTag("photo_tab_beauty").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(PhotoToolTab.BEAUTY, vm.uiState.value.selectedTool)
        composeTestRule.onNodeWithTag("beauty_natural_switch").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("beauty_auto_blemish_switch").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("beauty_makeup_soft_rose").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("beauty_hair_auburn_copper").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.uiState.value.adjustments.beauty.naturalRetouchActive)
        assertTrue(vm.uiState.value.adjustments.beauty.autoBlemishClean)
        assertEquals(MakeupPreset.SOFT_ROSE, vm.uiState.value.adjustments.beauty.makeupPreset)
        assertEquals(HairColorPreset.AUBURN_COPPER, vm.uiState.value.adjustments.beauty.hairColorPreset)

        // Free Effects tab
        composeTestRule.onNodeWithTag("photo_tab_effects").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(PhotoToolTab.EFFECTS, vm.uiState.value.selectedTool)
        composeTestRule.onNodeWithTag("photo_lut_kodak_film").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("photo_anime_anime_cel").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("photo_history_royal_palace").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("photo_local_bg_studio_obsidian").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val adj = vm.uiState.value.adjustments
        assertEquals(CinematicLutPreset.KODAK_FILM, adj.lutPreset)
        assertEquals(AnimeCartoonStyle.ANIME_CEL, adj.animeStyle)
        assertEquals(HistoricalEraPreset.ROYAL_PALACE, adj.historicalPreset)
        assertEquals("ROYAL CHRONICLES", adj.historicalTitle)
        assertEquals(LocalBgPreset.STUDIO_OBSIDIAN, adj.backgroundReplacement.preset)

        // AI Magic tab also shows AI Background Replacement input/button
        composeTestRule.onNodeWithTag("photo_tab_ai_tools").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_bg_replace_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_bg_replace_button").performScrollTo().assertIsDisplayed()

        sourceFile.delete()
        Unit
    }

    @Test
    fun `studio audio library writes valid RIFF WAVE backing tracks locally`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(null, StudioAudioLibrary.getOrCreateTrackUri(context, BuiltInMusicTrack.NONE))

        val uri = StudioAudioLibrary.getOrCreateTrackUri(context, BuiltInMusicTrack.CINEMATIC_PULSE, durationSec = 3)
        assertNotNull(uri)
        val wavFile = File(uri!!.path!!)
        assertTrue(wavFile.exists())
        assertTrue(wavFile.length() > 44L)
        val bytes = wavFile.readBytes()
        assertEquals('R'.code.toByte(), bytes[0])
        assertEquals('I'.code.toByte(), bytes[1])
        assertEquals('F'.code.toByte(), bytes[2])
        assertEquals('F'.code.toByte(), bytes[3])
        assertEquals('W'.code.toByte(), bytes[8])
        assertEquals('A'.code.toByte(), bytes[9])
        assertEquals('V'.code.toByte(), bytes[10])
        assertEquals('E'.code.toByte(), bytes[11])
        wavFile.delete()
    }

    @Test
    fun `home free ai tools section navigates categories workspaces and back cleanly`() {
        composeTestRule.setContent {
            ProEditStudioTheme {
                ProEditAppNavigation()
            }
        }
        composeTestRule.waitForIdle()

        // Home displays separate Free AI Tools section and CTA
        composeTestRule.onNodeWithTag("free_ai_tools_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_free_ai_tools_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Hub category switching
        composeTestRule.onNodeWithTag("free_ai_cat_image_gen").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("free_ai_card_tool_flux_image_gen").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("free_ai_cat_photo_edit").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("free_ai_card_tool_photo_enhance_upscale").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("free_ai_cat_writing").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("free_ai_card_tool_write_captions").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Inside Writing Workspace -> generate locally
        composeTestRule.onNodeWithTag("writing_generate_local_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("writing_output_card").performScrollTo().assertIsDisplayed()

        // Back returns to Hub -> switch to Audio & TTS -> open SFX -> back to Hub -> back to Home
        composeTestRule.onNodeWithTag("free_ai_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("free_ai_cat_audio").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("free_ai_card_tool_audio_sfx_music").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sfx_row_sfx_boom").performScrollTo().assertIsDisplayed()

        // Bottom/rail nav returns to Home and can re-enter Free AI directly
        composeTestRule.onNodeWithTag("nav_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_free_ai").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("free_ai_provider_setup_button").assertIsDisplayed()
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun `free ai local processors enhance 2x upscale restore old photos and clean wav audio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Enhance & 2x Upscale doubles dimensions safely
        val sample = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888).apply {
            val canvas = Canvas(this)
            canvas.drawColor(Color.rgb(90, 95, 105))
            val p = android.graphics.Paint().apply { color = Color.rgb(175, 180, 190) }
            canvas.drawRect(16f, 12f, 48f, 36f, p)
        }
        val upscaled = FreeAiLocalProcessors.enhanceAndUpscalePhoto(sample, upscale2x = true, clarityAmount = 0.7f)
        assertEquals(128, upscaled.width)
        assertEquals(96, upscaled.height)

        // 2. Old Photo Restoration suppresses isolated bright dust speck
        val fadedOld = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).apply {
            val canvas = Canvas(this)
            canvas.drawColor(Color.rgb(115, 105, 85))
            setPixel(24, 24, Color.rgb(255, 255, 255))
        }
        val restored = FreeAiLocalProcessors.restoreOldPhoto(fadedOld)
        assertEquals(48, restored.width)
        assertTrue(Color.red(restored.getPixel(24, 24)) < 220)

        // 3. Offline Writing tools produce outputs for all 5 modes
        WritingToolMode.entries.forEach { mode ->
            val out = FreeAiLocalProcessors.generateLocalWriting(
                mode = mode,
                topicInput = "Night street photography reel",
                tone = WritingTone.CINEMATIC,
                platform = "Reels & Shorts"
            )
            assertTrue("Empty writing output for $mode", out.isNotBlank())
        }

        // 4. Royalty-safe SFX & WAV cleanup produce valid RIFF WAVE files
        val sfxUri = FreeAiLocalProcessors.getOrCreateSfxUri(context, RoyaltySafeSfx.SMOOTH_WHOOSH)
        val sfxFile = File(sfxUri.path!!)
        assertTrue(sfxFile.exists() && sfxFile.length() > 44L)
        val cleaned = FreeAiLocalProcessors.enhanceWavFile(context, sfxUri)
        assertTrue(cleaned.exists() && cleaned.length() == sfxFile.length())
        cleaned.delete()
        sfxFile.delete()
    }

    @Test
    fun `free ai provider security and open source model licensing policy checks pass`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SecureProviderConfigStore(context)
        store.clearHuggingFaceToken()
        assertEquals(false, store.hasHuggingFaceToken())

        // Missing token returns NotConfigured — never fake generated image
        val missingRes = HuggingFaceInferenceClient.generateImage(
            model = OpenImageModel.FLUX_SCHNELL,
            prompt = "Mountain sunrise",
            negativePrompt = "",
            style = ImageGenStyle.REALISTIC,
            token = store.getHuggingFaceToken()
        )
        assertTrue(missingRes is FreeAiRemoteResult.NotConfigured)

        store.saveHuggingFaceToken("hf_test_user_token_only")
        assertTrue(store.hasHuggingFaceToken())
        store.clearHuggingFaceToken()
        assertEquals(false, store.hasHuggingFaceToken())

        // All 6 Free AI categories have cards
        listOf(
            FreeAiCategory.IMAGE_GEN,
            FreeAiCategory.PHOTO_EDIT,
            FreeAiCategory.VIDEO,
            FreeAiCategory.WRITING,
            FreeAiCategory.AUDIO,
            FreeAiCategory.MODELS
        ).forEach { cat ->
            assertTrue("Missing cards for $cat", FreeAiCatalog.toolCards.any { it.category == cat })
        }

        // Cloud image gen models are honestly labeled REQUIRES_KEY_OR_PAID, never FREE
        assertTrue(
            FreeAiCatalog.toolCards
                .filter { it.category == FreeAiCategory.IMAGE_GEN }
                .all { it.tierBadge == FreeAiTierBadge.REQUIRES_KEY_OR_PAID }
        )

        // FLUX.1-dev is flagged non-commercial and disabled from launchable generators
        val fluxDevNotice = FreeAiCatalog.modelDirectory.firstOrNull { it.id == "model_flux_dev_warning" }
        assertNotNull(fluxDevNotice)
        assertEquals(false, fluxDevNotice!!.commercialApproved)
        assertEquals(null, fluxDevNotice.workspaceRoute)
    }
}
