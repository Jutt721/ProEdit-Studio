package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PhotoAspectPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    SQUARE_1_1("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    PORTRAIT_3_4("3:4", 3f / 4f),
    LANDSCAPE_16_9("16:9", 16f / 9f)
}

enum class PhotoExportFormat(val label: String, val mimeType: String, val extension: String) {
    JPEG("JPEG (High)", "image/jpeg", "jpg"),
    PNG("PNG (Lossless)", "image/png", "png")
}

data class PhotoAdjustments(
    val brightness: Float = 0f,     // -100f .. +100f
    val contrast: Float = 1f,       // 0.5f .. 1.8f
    val saturation: Float = 1f,     // 0f .. 2f
    val temperature: Float = 0f,    // -1f .. +1f
    val tint: Float = 0f,           // -1f .. +1f
    val matteFade: Float = 0f,      // 0f .. 1f
    val rotationDegrees: Int = 0,   // 0, 90, 180, 270
    val aspectPreset: PhotoAspectPreset = PhotoAspectPreset.ORIGINAL,
    val blurEnabled: Boolean = false,
    val blurIntensity: Float = 0.55f,  // 0f .. 1f
    val focusRadius: Float = 0.42f,    // 0.2f .. 0.75f
    val lutPreset: CinematicLutPreset = CinematicLutPreset.ORIGINAL,
    val animeStyle: AnimeCartoonStyle = AnimeCartoonStyle.NONE,
    val historicalPreset: HistoricalEraPreset = HistoricalEraPreset.NONE,
    val historicalTitle: String = "",
    val beauty: BeautyAdjustments = BeautyAdjustments(),
    val backgroundReplacement: BackgroundReplacementConfig = BackgroundReplacementConfig()
) {
    val hasColorChanges: Boolean
        get() = abs(brightness) > 0.5f ||
            abs(contrast - 1f) > 0.01f ||
            abs(saturation - 1f) > 0.01f ||
            abs(temperature) > 0.02f ||
            abs(tint) > 0.02f ||
            matteFade > 0.02f

    val hasAnyChanges: Boolean
        get() = hasColorChanges ||
            rotationDegrees != 0 ||
            aspectPreset != PhotoAspectPreset.ORIGINAL ||
            blurEnabled ||
            lutPreset != CinematicLutPreset.ORIGINAL ||
            animeStyle != AnimeCartoonStyle.NONE ||
            historicalPreset != HistoricalEraPreset.NONE ||
            historicalTitle.isNotBlank() ||
            beauty.hasAnyChanges ||
            backgroundReplacement.isActive
}

object PhotoProcessor {

    suspend fun loadBitmapFromUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 2048
    ): Bitmap = withContext(Dispatchers.IO) {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val w = info.size.width
                    val h = info.size.height
                    val largest = max(w, h)
                    if (largest > maxDimension && largest > 0) {
                        val scale = maxDimension.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).roundToInt().coerceAtLeast(1),
                            (h * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } catch (_: Exception) {
                decodeWithBitmapFactory(context, uri, maxDimension)
            }
        } else {
            decodeWithBitmapFactory(context, uri, maxDimension)
        }

        if (raw.config != Bitmap.Config.ARGB_8888) {
            raw.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            raw
        }
    }

    private fun decodeWithBitmapFactory(
        context: Context,
        uri: Uri,
        maxDimension: Int
    ): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        var sampleSize = 1
        val largest = max(bounds.outWidth, bounds.outHeight)
        while (largest > 0 && largest / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: throw IllegalStateException("Unable to decode selected photo.")
    }

    suspend fun renderEditedBitmap(
        source: Bitmap,
        adjustments: PhotoAdjustments,
        previewMaxDimension: Int? = null
    ): Bitmap = withContext(Dispatchers.Default) {
        val base = if (previewMaxDimension != null) {
            downscaleBitmap(source, previewMaxDimension)
        } else {
            source
        }

        // 1. Apply rotation
        val rotated = if (adjustments.rotationDegrees % 360 != 0) {
            val matrix = Matrix().apply { postRotate(adjustments.rotationDegrees.toFloat()) }
            Bitmap.createBitmap(base, 0, 0, base.width, base.height, matrix, true)
        } else {
            base
        }

        // 2. Apply aspect crop
        val cropped = cropToAspect(rotated, adjustments.aspectPreset.ratio)

        // 3. Apply free on-device beauty & portrait retouching
        val beautified = PhotoBeautyProcessor.applyBeautyEdits(cropped, adjustments.beauty)

        // 4. Apply free on-device subject cutout & background replacement
        val bgReplaced = PhotoStylizeProcessor.applyLocalBackgroundReplacement(
            source = beautified,
            config = adjustments.backgroundReplacement
        )

        // 5. Apply manual color grading + temperature/tint/matte
        val colorAdjusted = applyColorMatrix(
            bgReplaced,
            brightness = adjustments.brightness,
            contrast = adjustments.contrast,
            saturation = adjustments.saturation,
            temperature = adjustments.temperature,
            tint = adjustments.tint,
            matteFade = adjustments.matteFade
        )

        // 6. Apply Cinematic LUT preset
        val lutApplied = PhotoStylizeProcessor.applyCinematicLut(colorAdjusted, adjustments.lutPreset)

        // 7. Apply Anime / Cartoon / Manga / 3D Toon stylization
        val cartoonApplied = PhotoStylizeProcessor.applyAnimeCartoonStyle(lutApplied, adjustments.animeStyle)

        // 8. Apply Historical era toning, grain, frame, and title banner
        val historicalApplied = PhotoStylizeProcessor.applyHistoricalPreset(
            source = cartoonApplied,
            preset = adjustments.historicalPreset,
            titleText = adjustments.historicalTitle
        )

        // 9. Apply portrait radial background blur if enabled
        if (adjustments.blurEnabled && adjustments.blurIntensity > 0.02f) {
            applyRadialBackgroundBlur(
                source = historicalApplied,
                intensity = adjustments.blurIntensity,
                focusRadiusFraction = adjustments.focusRadius
            )
        } else {
            historicalApplied
        }
    }

    suspend fun saveBitmapToUri(
        context: Context,
        bitmap: Bitmap,
        destinationUri: Uri,
        format: PhotoExportFormat
    ): Long = withContext(Dispatchers.IO) {
        val compressFormat = when (format) {
            PhotoExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            PhotoExportFormat.PNG -> Bitmap.CompressFormat.PNG
        }
        val quality = if (format == PhotoExportFormat.JPEG) 95 else 100
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            val ok = bitmap.compress(compressFormat, quality, out)
            if (!ok) throw IllegalStateException("Failed to encode image output.")
            out.flush()
        } ?: throw IllegalStateException("Unable to open destination file for saving.")

        context.contentResolver.openAssetFileDescriptor(destinationUri, "r")?.use { afd ->
            afd.length
        } ?: 0L
    }

    private fun downscaleBitmap(source: Bitmap, maxDim: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxDim) return source
        val scale = maxDim.toFloat() / largest.toFloat()
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun cropToAspect(source: Bitmap, targetRatio: Float?): Bitmap {
        if (targetRatio == null) return source
        val currentRatio = source.width.toFloat() / source.height.toFloat()
        if (abs(currentRatio - targetRatio) < 0.01f) return source

        val cropW: Int
        val cropH: Int
        if (currentRatio > targetRatio) {
            cropH = source.height
            cropW = (cropH * targetRatio).roundToInt().coerceIn(1, source.width)
        } else {
            cropW = source.width
            cropH = (cropW / targetRatio).roundToInt().coerceIn(1, source.height)
        }
        val left = ((source.width - cropW) / 2).coerceAtLeast(0)
        val top = ((source.height - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(source, left, top, cropW, cropH)
    }

    private fun applyColorMatrix(
        source: Bitmap,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        temperature: Float,
        tint: Float,
        matteFade: Float
    ): Bitmap {
        val hasChange = abs(brightness) > 0.5f ||
            abs(contrast - 1f) > 0.01f ||
            abs(saturation - 1f) > 0.01f ||
            abs(temperature) > 0.02f ||
            abs(tint) > 0.02f ||
            matteFade > 0.02f
        if (!hasChange) return source

        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(
                StudioColorMath.buildGradingMatrix(
                    brightness = brightness,
                    contrast = contrast,
                    saturation = saturation,
                    temperature = temperature,
                    tint = tint,
                    matteFade = matteFade
                )
            )
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }

    private fun applyRadialBackgroundBlur(
        source: Bitmap,
        intensity: Float,
        focusRadiusFraction: Float
    ): Bitmap {
        val w = source.width
        val h = source.height

        // Downscale for fast, creamy bokeh blur across all API levels (24+)
        val scaleFactor = (0.18f - intensity * 0.10f).coerceIn(0.06f, 0.22f)
        val smallW = (w * scaleFactor).roundToInt().coerceIn(16, w)
        val smallH = (h * scaleFactor).roundToInt().coerceIn(16, h)
        val tiny = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val blurredTiny = boxBlur(tiny, radius = (2 + (intensity * 5).roundToInt()).coerceIn(2, 7))
        val blurredFull = Bitmap.createScaledBitmap(blurredTiny, w, h, true)

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        // Draw blurred background first
        canvas.drawBitmap(blurredFull, 0f, 0f, null)

        // Create masked sharp center subject layer
        val sharpMasked = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val maskCanvas = Canvas(sharpMasked)
        maskCanvas.drawBitmap(source, 0f, 0f, null)

        val cx = w * 0.5f
        val cy = h * 0.48f
        val maxR = min(w, h) * focusRadiusFraction.coerceIn(0.2f, 0.85f)
        val outerR = (maxR * 1.65f).coerceAtLeast(maxR + 16f)

        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = RadialGradient(
                cx,
                cy,
                outerR,
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0x00FFFFFF),
                floatArrayOf(0f, (maxR / outerR).coerceIn(0.1f, 0.85f), 1f),
                Shader.TileMode.CLAMP
            )
        }
        maskCanvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), maskPaint)
        canvas.drawBitmap(sharpMasked, 0f, 0f, null)
        return result
    }

    private fun boxBlur(bitmap: Bitmap, radius: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val pix = IntArray(w * h)
        bitmap.getPixels(pix, 0, w, 0, 0, w, h)
        val temp = IntArray(w * h)
        val div = radius * 2 + 1

        // Horizontal pass
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                var r = 0
                var g = 0
                var b = 0
                var a = 0
                for (k in -radius..radius) {
                    val sx = (x + k).coerceIn(0, w - 1)
                    val c = pix[rowOffset + sx]
                    a += (c ushr 24) and 0xFF
                    r += (c ushr 16) and 0xFF
                    g += (c ushr 8) and 0xFF
                    b += c and 0xFF
                }
                temp[rowOffset + x] = ((a / div) shl 24) or ((r / div) shl 16) or ((g / div) shl 8) or (b / div)
            }
        }

        // Vertical pass
        for (x in 0 until w) {
            for (y in 0 until h) {
                var r = 0
                var g = 0
                var b = 0
                var a = 0
                for (k in -radius..radius) {
                    val sy = (y + k).coerceIn(0, h - 1)
                    val c = temp[sy * w + x]
                    a += (c ushr 24) and 0xFF
                    r += (c ushr 16) and 0xFF
                    g += (c ushr 8) and 0xFF
                    b += c and 0xFF
                }
                pix[y * w + x] = ((a / div) shl 24) or ((r / div) shl 16) or ((g / div) shl 8) or (b / div)
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pix, 0, w, 0, 0, w, h)
        return out
    }
}
