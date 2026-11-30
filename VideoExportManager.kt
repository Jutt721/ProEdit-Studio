package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Crop
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.SingleColorLut
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class VideoAspectPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    LANDSCAPE_16_9("16:9", 16f / 9f),
    PORTRAIT_9_16("9:16", 9f / 16f),
    SQUARE_1_1("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f)
}

enum class VideoExportResolution(val label: String, val heightPx: Int) {
    HD_720P("720p HD", 720),
    FHD_1080P("1080p Full HD", 1080)
}

enum class OverlayPosition(val label: String, val anchorY: Float) {
    TOP("Top", 0.72f),
    CENTER("Center", 0f),
    BOTTOM("Bottom", -0.72f)
}

data class VideoMetadata(
    val durationMs: Long,
    val width: Int,
    val height: Int
)

data class VideoClipSegment(
    val id: String,
    val uri: Uri,
    val label: String,
    val durationMs: Long,
    val trimStartMs: Long,
    val trimEndMs: Long
) {
    val activeDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(0L)
}

data class VideoEditConfig(
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val rotationDegrees: Int = 0,
    val aspectPreset: VideoAspectPreset = VideoAspectPreset.ORIGINAL,
    val overlayText: String = "",
    val overlaySubtitle: String = "",
    val overlayPosition: OverlayPosition = OverlayPosition.BOTTOM,
    val overlayColorArgb: Int = 0xFFFFFFFF.toInt(),
    val muteOriginalAudio: Boolean = false,
    val backgroundMusicUri: Uri? = null,
    val builtInMusic: BuiltInMusicTrack = BuiltInMusicTrack.NONE,
    val resolution: VideoExportResolution = VideoExportResolution.FHD_1080P,
    // Cinematic, LUT, Speed, Transition, Anime & Historical extensions
    val playbackSpeed: Float = 1.0f, // 0.25f .. 2.0f
    val lutPreset: CinematicLutPreset = CinematicLutPreset.ORIGINAL,
    val use3dLutCube: Boolean = true,
    val animeStyle: AnimeCartoonStyle = AnimeCartoonStyle.NONE,
    val historicalPreset: HistoricalEraPreset = HistoricalEraPreset.NONE,
    val transitionStyle: VideoTransitionStyle = VideoTransitionStyle.NONE,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val temperature: Float = 0f,
    val matteFade: Float = 0f,
    val fadeInOutEnabled: Boolean = false,
    val clips: List<VideoClipSegment> = emptyList()
)

@OptIn(UnstableApi::class)
class VideoExportManager(private val context: Context) {

    private var activeTransformer: Transformer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var progressRunnable: Runnable? = null
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun extractMetadata(uri: Uri): VideoMetadata {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 1920
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 1080
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            val (w, h) = if (rot == 90 || rot == 270) rawH to rawW else rawW to rawH
            VideoMetadata(durationMs = duration, width = w, height = h)
        } catch (_: Exception) {
            VideoMetadata(durationMs = 0L, width = 1920, height = 1080)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    fun buildVideoEffects(
        config: VideoEditConfig,
        sourceWidth: Int,
        sourceHeight: Int,
        includeResolutionScaling: Boolean,
        clipDurationMs: Long = (config.trimEndMs - config.trimStartMs).coerceAtLeast(1000L)
    ): List<Effect> {
        val effects = mutableListOf<Effect>()

        val normalizedRotation = ((config.rotationDegrees % 360) + 360) % 360
        if (normalizedRotation != 0) {
            val ccwDegrees = (360 - normalizedRotation).toFloat()
            effects += ScaleAndRotateTransformation.Builder()
                .setRotationDegrees(ccwDegrees)
                .build()
        }

        val targetRatio = config.aspectPreset.ratio
        if (targetRatio != null && sourceWidth > 0 && sourceHeight > 0) {
            val rotatedIsSwapped = normalizedRotation == 90 || normalizedRotation == 270
            val effW = (if (rotatedIsSwapped) sourceHeight else sourceWidth).toFloat()
            val effH = (if (rotatedIsSwapped) sourceWidth else sourceHeight).toFloat()
            val currentRatio = effW / effH
            if (abs(currentRatio - targetRatio) > 0.01f) {
                if (currentRatio > targetRatio) {
                    val halfWidth = (targetRatio / currentRatio).coerceIn(0.1f, 1f)
                    effects += Crop(-halfWidth, halfWidth, -1f, 1f)
                } else {
                    val halfHeight = (currentRatio / targetRatio).coerceIn(0.1f, 1f)
                    effects += Crop(-1f, 1f, -halfHeight, halfHeight)
                }
            }
        }

        // Dynamic Transition Motion (Zoom / Ken Burns / Beat Pulse)
        if (config.transitionStyle == VideoTransitionStyle.ZOOM_IN ||
            config.transitionStyle == VideoTransitionStyle.KEN_BURNS ||
            config.transitionStyle == VideoTransitionStyle.PULSE_BEAT
        ) {
            val durUs = max(1_000_000L, clipDurationMs * 1000L)
            effects += MatrixTransformation { presentationTimeUs ->
                val t = (presentationTimeUs.toFloat() / durUs.toFloat()).coerceIn(0f, 1f)
                val matrix = Matrix()
                when (config.transitionStyle) {
                    VideoTransitionStyle.ZOOM_IN -> {
                        val s = 1f + t * 0.16f
                        matrix.postScale(s, s)
                    }
                    VideoTransitionStyle.KEN_BURNS -> {
                        val s = 1.08f + t * 0.12f
                        matrix.postScale(s, s)
                        matrix.postTranslate((t - 0.5f) * 0.08f, (0.5f - t) * 0.05f)
                    }
                    VideoTransitionStyle.PULSE_BEAT -> {
                        val sec = presentationTimeUs / 1_000_000.0
                        val s = 1.04f + 0.04f * abs(sin(sec * Math.PI * 2.0)).toFloat()
                        matrix.postScale(s, s)
                    }
                    else -> Unit
                }
                matrix
            }
        }

        if (includeResolutionScaling) {
            effects += Presentation.createForHeight(config.resolution.heightPx)
        }

        // Color Grading + LUT + Historical + Anime Color Shader + Optional Fade In/Out
        val hasGrading = abs(config.brightness) > 0.5f ||
            abs(config.contrast - 1f) > 0.01f ||
            abs(config.saturation - 1f) > 0.01f ||
            abs(config.temperature) > 0.02f ||
            config.matteFade > 0.02f ||
            config.lutPreset != CinematicLutPreset.ORIGINAL ||
            config.historicalPreset != HistoricalEraPreset.NONE ||
            config.animeStyle != AnimeCartoonStyle.NONE ||
            config.fadeInOutEnabled ||
            config.transitionStyle == VideoTransitionStyle.FADE_BLACK

        if (hasGrading) {
            // Optional procedural 3D LUT cube for Cinematic presets when exporting/previewing
            if (config.use3dLutCube && config.lutPreset != CinematicLutPreset.ORIGINAL) {
                val lutBmp = build3dLutBitmap(config.lutPreset)
                effects += SingleColorLut.createFromBitmap(lutBmp)
            }

            val animeContrast = when (config.animeStyle) {
                AnimeCartoonStyle.ANIME_CEL -> 1.24f
                AnimeCartoonStyle.CLASSIC_CARTOON -> 1.32f
                AnimeCartoonStyle.MANGA_INK -> 1.55f
                AnimeCartoonStyle.ILLUSTRATION -> 1.08f
                AnimeCartoonStyle.CARTOON_3D -> 1.20f
                AnimeCartoonStyle.NONE -> 1f
            }
            val animeSat = when (config.animeStyle) {
                AnimeCartoonStyle.ANIME_CEL -> 1.45f
                AnimeCartoonStyle.CLASSIC_CARTOON -> 1.55f
                AnimeCartoonStyle.MANGA_INK -> 0.0f
                AnimeCartoonStyle.ILLUSTRATION -> 1.22f
                AnimeCartoonStyle.CARTOON_3D -> 1.30f
                AnimeCartoonStyle.NONE -> 1f
            }
            val hist = config.historicalPreset
            val baseMatrix = StudioColorMath.buildGradingMatrix(
                brightness = config.brightness,
                contrast = config.contrast * animeContrast * hist.contrast,
                saturation = config.saturation * animeSat * hist.saturation,
                temperature = (config.temperature + hist.warmth).coerceIn(-1f, 1f),
                matteFade = config.matteFade,
                sepiaAmount = hist.sepiaAmount
            )
            val baseGl = StudioColorMath.toGlMatrix4x4(baseMatrix)
            val doFade = config.fadeInOutEnabled || config.transitionStyle == VideoTransitionStyle.FADE_BLACK
            val fadeDurUs = min(700_000L, max(250_000L, clipDurationMs * 1000L / 4L))
            val totalUs = max(1_000_000L, clipDurationMs * 1000L)

            effects += RgbMatrix { presentationTimeUs, _ ->
                if (!doFade) {
                    baseGl
                } else {
                    val fadeIn = (presentationTimeUs.toFloat() / fadeDurUs.toFloat()).coerceIn(0f, 1f)
                    val remainingUs = (totalUs - presentationTimeUs).coerceAtLeast(0L)
                    val fadeOut = (remainingUs.toFloat() / fadeDurUs.toFloat()).coerceIn(0f, 1f)
                    val gain = min(fadeIn, fadeOut)
                    FloatArray(16) { idx ->
                        if (idx == 15) 1f else baseGl[idx] * gain
                    }
                }
            }
        }

        // Burned-in Title / Subtitle / Historical Frame Overlay
        val text = config.overlayText.trim()
        val subtitle = config.overlaySubtitle.trim()
        val hasHistoricalBanner = config.historicalPreset != HistoricalEraPreset.NONE && text.isNotEmpty()
        if (text.isNotEmpty() || subtitle.isNotEmpty()) {
            val rotatedIsSwapped = normalizedRotation == 90 || normalizedRotation == 270
            val effW = (if (rotatedIsSwapped) sourceHeight else sourceWidth).coerceAtLeast(1).toFloat()
            val effH = (if (rotatedIsSwapped) sourceWidth else sourceHeight).coerceAtLeast(1).toFloat()
            val outRatio = targetRatio ?: (effW / effH)
            val targetOutH = if (includeResolutionScaling) config.resolution.heightPx else effH.toInt()
            val targetOutW = (targetOutH * outRatio).toInt().coerceAtLeast(320)
            val maxOverlayWidthPx = (targetOutW * 0.88f).toInt().coerceIn(240, 1400)

            val overlayBitmap = createTextOverlayBitmap(
                title = text,
                subtitle = subtitle,
                colorArgb = if (hasHistoricalBanner) config.historicalPreset.accentHex else config.overlayColorArgb,
                maxOverlayWidthPx = maxOverlayWidthPx,
                isHistorical = hasHistoricalBanner
            )
            val overlaySettings = StaticOverlaySettings.Builder()
                .setOverlayFrameAnchor(0f, config.overlayPosition.anchorY)
                .build()
            val bitmapOverlay = BitmapOverlay.createStaticBitmapOverlay(overlayBitmap, overlaySettings)
            effects += OverlayEffect(listOf(bitmapOverlay))
        }

        return effects
    }

    fun startExport(
        sourceUri: Uri,
        destinationUri: Uri,
        metadata: VideoMetadata,
        config: VideoEditConfig,
        onProgress: (Int) -> Unit,
        onSuccess: (Long) -> Unit,
        onError: (String) -> Unit
    ) {
        cancel()

        val tempFile = File(context.cacheDir, "proedit_export_${System.currentTimeMillis()}.mp4")
        if (tempFile.exists()) tempFile.delete()

        val segments = if (config.clips.isNotEmpty()) {
            config.clips
        } else {
            listOf(
                VideoClipSegment(
                    id = "primary",
                    uri = sourceUri,
                    label = "Clip 1",
                    durationMs = metadata.durationMs,
                    trimStartMs = config.trimStartMs.coerceAtLeast(0L),
                    trimEndMs = if (config.trimEndMs > config.trimStartMs && metadata.durationMs > 0L) {
                        config.trimEndMs.coerceAtMost(metadata.durationMs)
                    } else {
                        metadata.durationMs
                    }
                )
            )
        }

        val speed = config.playbackSpeed.coerceIn(0.25f, 2.0f)
        val totalActiveDurationMs = segments.sumOf { seg ->
            val raw = (seg.trimEndMs - seg.trimStartMs).coerceAtLeast(500L)
            (raw / speed).toLong().coerceAtLeast(500L)
        }

        val editedItems = segments.map { segment ->
            val clippingBuilder = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(segment.trimStartMs.coerceAtLeast(0L))
            if (segment.trimEndMs > segment.trimStartMs && segment.durationMs > 0L) {
                clippingBuilder.setEndPositionMs(segment.trimEndMs.coerceAtMost(segment.durationMs))
            }
            val item = MediaItem.Builder()
                .setUri(segment.uri)
                .setClippingConfiguration(clippingBuilder.build())
                .build()

            val videoEffects = buildVideoEffects(
                config = config,
                sourceWidth = metadata.width,
                sourceHeight = metadata.height,
                includeResolutionScaling = true,
                clipDurationMs = segment.activeDurationMs.coerceAtLeast(1000L)
            )
            val effects = buildEffectsWithSpeed(videoEffects, speed)

            EditedMediaItem.Builder(item)
                .setRemoveAudio(config.muteOriginalAudio)
                .setEffects(effects)
                .build()
        }

        runTransformerExport(
            videoSequence = EditedMediaItemSequence.Builder(editedItems).build(),
            totalDurationMs = totalActiveDurationMs,
            config = config,
            tempFile = tempFile,
            destinationUri = destinationUri,
            onProgress = onProgress,
            onSuccess = onSuccess,
            onError = onError
        )
    }

    fun startSlideshowExport(
        imageUris: List<Uri>,
        slideDurationMs: Long,
        destinationUri: Uri,
        config: VideoEditConfig,
        onProgress: (Int) -> Unit,
        onSuccess: (Long) -> Unit,
        onError: (String) -> Unit
    ) {
        if (imageUris.isEmpty()) {
            onError("Select at least one photo or clip to export.")
            return
        }
        cancel()

        val tempFile = File(context.cacheDir, "proedit_shorts_${System.currentTimeMillis()}.mp4")
        if (tempFile.exists()) tempFile.delete()

        val safeSlideMs = slideDurationMs.coerceIn(1200L, 10_000L)
        val totalDurationMs = safeSlideMs * imageUris.size
        val targetHeight = config.resolution.heightPx
        val targetRatio = config.aspectPreset.ratio ?: (9f / 16f)
        val targetWidth = (targetHeight * targetRatio).roundToInt().coerceAtLeast(360)

        val editedSlides = imageUris.map { imgUri ->
            val mediaItem = MediaItem.Builder()
                .setUri(imgUri)
                .setImageDurationMs(safeSlideMs)
                .build()
            val slideEffects = buildVideoEffects(
                config = config,
                sourceWidth = targetWidth,
                sourceHeight = targetHeight,
                includeResolutionScaling = true,
                clipDurationMs = safeSlideMs
            )
            EditedMediaItem.Builder(mediaItem)
                .setFrameRate(30)
                .setEffects(Effects(emptyList(), slideEffects))
                .build()
        }

        runTransformerExport(
            videoSequence = EditedMediaItemSequence.Builder(editedSlides).build(),
            totalDurationMs = totalDurationMs,
            config = config,
            tempFile = tempFile,
            destinationUri = destinationUri,
            onProgress = onProgress,
            onSuccess = onSuccess,
            onError = onError
        )
    }

    private fun runTransformerExport(
        videoSequence: EditedMediaItemSequence,
        totalDurationMs: Long,
        config: VideoEditConfig,
        tempFile: File,
        destinationUri: Uri,
        onProgress: (Int) -> Unit,
        onSuccess: (Long) -> Unit,
        onError: (String) -> Unit
    ) {
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    stopProgressPolling()
                    activeTransformer = null
                    ioScope.launch {
                        try {
                            copyFileToContentUri(tempFile, destinationUri)
                            val bytes = tempFile.length()
                            tempFile.delete()
                            withContext(Dispatchers.Main) {
                                onProgress(100)
                                onSuccess(bytes)
                            }
                        } catch (e: Exception) {
                            tempFile.delete()
                            withContext(Dispatchers.Main) {
                                onError(e.localizedMessage ?: "Failed to save exported MP4 to chosen location.")
                            }
                        }
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    stopProgressPolling()
                    activeTransformer = null
                    tempFile.delete()
                    onError(exportException.localizedMessage ?: "Video export failed (${exportException.errorCodeName}).")
                }
            })
            .build()

        activeTransformer = transformer

        try {
            val resolvedMusicUri = config.backgroundMusicUri
                ?: StudioAudioLibrary.getOrCreateTrackUri(context, config.builtInMusic)

            val composition = if (resolvedMusicUri != null) {
                val musicMediaItem = MediaItem.Builder()
                    .setUri(resolvedMusicUri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(0L)
                            .setEndPositionMs(totalDurationMs.coerceAtLeast(1000L))
                            .build()
                    )
                    .build()
                val editedMusicItem = EditedMediaItem.Builder(musicMediaItem)
                    .setRemoveVideo(true)
                    .build()
                val audioSequence = EditedMediaItemSequence.Builder(listOf(editedMusicItem))
                    .setIsLooping(true)
                    .build()
                Composition.Builder(listOf(videoSequence, audioSequence)).build()
            } else {
                Composition.Builder(listOf(videoSequence)).build()
            }

            transformer.start(composition, tempFile.absolutePath)
            startProgressPolling(transformer, onProgress)
        } catch (e: Exception) {
            stopProgressPolling()
            activeTransformer = null
            tempFile.delete()
            onError(e.localizedMessage ?: "Unable to start MP4 export.")
        }
    }

    private fun buildEffectsWithSpeed(videoEffects: List<Effect>, speed: Float): Effects {
        if (abs(speed - 1.0f) < 0.02f) {
            return Effects(emptyList(), videoEffects)
        }
        val speedProvider = object : SpeedProvider {
            override fun getSpeed(timeUs: Long): Float = speed
            override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
        }
        val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
        return Effects(listOf(speedPair.first), videoEffects + speedPair.second)
    }

    /**
     * Generates a compact 16x256 3D HALD/strip LUT bitmap (SingleColorLut format: N x N^2)
     * in memory for real GPU 3D color cube lookup in Media3 Transformer & ExoPlayer.
     */
    fun build3dLutBitmap(preset: CinematicLutPreset): Bitmap {
        val n = 16
        val bmp = Bitmap.createBitmap(n, n * n, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(n * n * n)
        for (b in 0 until n) {
            val bf = b.toFloat() / (n - 1)
            for (g in 0 until n) {
                val gf = g.toFloat() / (n - 1)
                for (r in 0 until n) {
                    val rf = r.toFloat() / (n - 1)
                    val luma = 0.299f * rf + 0.587f * gf + 0.114f * bf
                    var nr = rf
                    var ng = gf
                    var nb = bf
                    when (preset) {
                        CinematicLutPreset.TEAL_ORANGE -> {
                            // Push shadows toward cool teal, highlights toward warm orange
                            val shadowWeight = (1f - luma).coerceIn(0f, 1f)
                            val highlightWeight = luma.coerceIn(0f, 1f)
                            nr = (rf + highlightWeight * 0.11f - shadowWeight * 0.08f)
                            ng = (gf + shadowWeight * 0.04f + highlightWeight * 0.02f)
                            nb = (bf + shadowWeight * 0.13f - highlightWeight * 0.10f)
                        }
                        CinematicLutPreset.KODAK_FILM -> {
                            nr = rf * 1.04f + 0.03f * (1f - luma)
                            ng = gf * 1.01f + 0.02f * (1f - luma)
                            nb = bf * 0.94f + 0.04f * (1f - luma)
                        }
                        CinematicLutPreset.CYBER_VIOLET -> {
                            nr = rf + 0.09f * (1f - gf)
                            ng = gf * 0.92f
                            nb = bf + 0.12f
                        }
                        CinematicLutPreset.GOLDEN_HOUR -> {
                            nr = rf + 0.10f
                            ng = gf + 0.04f
                            nb = bf * 0.86f
                        }
                        else -> Unit
                    }
                    val ir = (nr.coerceIn(0f, 1f) * 255f).roundToInt()
                    val ig = (ng.coerceIn(0f, 1f) * 255f).roundToInt()
                    val ib = (nb.coerceIn(0f, 1f) * 255f).roundToInt()
                    val y = b * n + g
                    pixels[y * n + r] = Color.argb(255, ir, ig, ib)
                }
            }
        }
        bmp.setPixels(pixels, 0, n, 0, 0, n, n * n)
        return bmp
    }

    fun cancel() {
        stopProgressPolling()
        try {
            activeTransformer?.cancel()
        } catch (_: Exception) {
        }
        activeTransformer = null
    }

    private fun startProgressPolling(transformer: Transformer, onProgress: (Int) -> Unit) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val state = transformer.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(holder.progress.coerceIn(0, 99))
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 250L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.post(runnable)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun copyFileToContentUri(source: File, destinationUri: Uri) {
        context.contentResolver.openOutputStream(destinationUri)?.use { output ->
            source.inputStream().use { input ->
                input.copyTo(output)
            }
            output.flush()
        } ?: throw IllegalStateException("Cannot write to selected destination URI.")
    }

    private fun createTextOverlayBitmap(
        title: String,
        subtitle: String,
        colorArgb: Int,
        maxOverlayWidthPx: Int,
        isHistorical: Boolean
    ): Bitmap {
        val primaryText = title.ifEmpty { subtitle }
        val secondaryText = if (title.isNotEmpty() && subtitle.isNotEmpty()) subtitle else ""

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            textSize = if (isHistorical) 42f else 46f
            typeface = Typeface.create(
                if (isHistorical) Typeface.SERIF else Typeface.SANS_SERIF,
                Typeface.BOLD
            )
            if (isHistorical) letterSpacing = 0.12f
            setShadowLayer(6f, 0f, 3f, Color.argb(190, 0, 0, 0))
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 235, 238, 250)
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val paddingH = 34f
        val paddingV = 18f
        val maxTextWidth = (maxOverlayWidthPx - paddingH * 2).coerceAtLeast(120f)

        var measuredTitleW = titlePaint.measureText(primaryText)
        if (measuredTitleW > maxTextWidth && measuredTitleW > 0f) {
            titlePaint.textSize = (titlePaint.textSize * (maxTextWidth / measuredTitleW)).coerceAtLeast(20f)
            measuredTitleW = titlePaint.measureText(primaryText)
        }
        var measuredSubW = if (secondaryText.isNotEmpty()) subPaint.measureText(secondaryText) else 0f
        if (measuredSubW > maxTextWidth && measuredSubW > 0f) {
            subPaint.textSize = (subPaint.textSize * (maxTextWidth / measuredSubW)).coerceAtLeast(16f)
            measuredSubW = subPaint.measureText(secondaryText)
        }

        val contentW = max(measuredTitleW, measuredSubW).coerceAtLeast(48f)
        val fmTitle = titlePaint.fontMetrics
        val titleH = fmTitle.descent - fmTitle.ascent
        val fmSub = subPaint.fontMetrics
        val subH = if (secondaryText.isNotEmpty()) (fmSub.descent - fmSub.ascent + 8f) else 0f

        val bmpW = (contentW + paddingH * 2).toInt().coerceIn(64, maxOverlayWidthPx.coerceAtLeast(128))
        val bmpH = (titleH + subH + paddingV * 2).toInt().coerceIn(48, 360)
        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isHistorical) Color.argb(185, 16, 12, 10) else Color.argb(150, 10, 10, 18)
        }
        val rect = RectF(0f, 0f, bmpW.toFloat(), bmpH.toFloat())
        canvas.drawRoundRect(rect, 20f, 20f, bgPaint)

        if (isHistorical) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = colorArgb
            }
            canvas.drawRoundRect(RectF(2f, 2f, bmpW - 2f, bmpH - 2f), 18f, 18f, borderPaint)
        }

        val titleBaselineY = paddingV - fmTitle.ascent
        val titleX = (bmpW - measuredTitleW) * 0.5f
        canvas.drawText(primaryText, titleX, titleBaselineY, titlePaint)

        if (secondaryText.isNotEmpty()) {
            val subBaselineY = paddingV + titleH + 8f - fmSub.ascent
            val subX = (bmpW - measuredSubW) * 0.5f
            canvas.drawText(secondaryText, subX, subBaselineY, subPaint)
        }
        return bitmap
    }
}
