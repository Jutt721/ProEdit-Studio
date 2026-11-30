package com.example.data.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class LocalBgPreset(val displayName: String, val topColor: Int, val bottomColor: Int) {
    NONE("Keep Original", 0, 0),
    STUDIO_OBSIDIAN("Studio Dark", 0xFF1A162B.toInt(), 0xFF07070D.toInt()),
    ELECTRIC_NEON("Violet Cyber", 0xFF581C87.toInt(), 0xFF0F172A.toInt()),
    GOLDEN_PALACE("Royal Gold", 0xFF78350F.toInt(), 0xFF1E1B18.toInt()),
    SUNSET_GRADIENT("Sunset Glow", 0xFFBE185D.toInt(), 0xFFF59E0B.toInt()),
    CLEAN_WHITE("Studio White", 0xFFF8FAFC.toInt(), 0xFFE2E8F0.toInt())
}

data class BackgroundReplacementConfig(
    val preset: LocalBgPreset = LocalBgPreset.NONE,
    val customBgBitmap: Bitmap? = null,
    val subjectScaleRadius: Float = 0.44f, // 0.25f..0.75f
    val edgeSensitivity: Float = 0.36f     // 0.15f..0.70f
) {
    val isActive: Boolean
        get() = preset != LocalBgPreset.NONE || customBgBitmap != null
}

/**
 * 100% Free on-device stylization processor for Cinematic LUTs, Anime/Cartoon/Manga,
 * Historical Presets with editable title plaques, and Local Subject Cutout & Background Replacement.
 */
object PhotoStylizeProcessor {

    fun applyCinematicLut(source: Bitmap, preset: CinematicLutPreset): Bitmap {
        if (preset == CinematicLutPreset.ORIGINAL) return source
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val matrix = StudioColorMath.buildGradingMatrix(
            brightness = preset.brightnessOffset,
            contrast = preset.contrastBoost,
            saturation = preset.saturationBoost,
            temperature = preset.temperatureShift,
            tint = preset.tintShift,
            matteFade = preset.matteFade
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        if (preset.vignetteStrength > 0.01f) {
            drawVignette(canvas, source.width.toFloat(), source.height.toFloat(), preset.vignetteStrength)
        }
        return output
    }

    fun applyAnimeCartoonStyle(source: Bitmap, style: AnimeCartoonStyle): Bitmap {
        if (style == AnimeCartoonStyle.NONE) return source

        val w = source.width
        val h = source.height

        // Downscale slightly for fast edge smoothing on limited-RAM devices
        val workScale = if (max(w, h) > 720) 720f / max(w, h).toFloat() else 1f
        val sw = (w * workScale).roundToInt().coerceAtLeast(32)
        val sh = (h * workScale).roundToInt().coerceAtLeast(32)
        val scaled = if (workScale < 0.99f) {
            Bitmap.createScaledBitmap(source, sw, sh, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }

        val pixels = IntArray(sw * sh)
        scaled.getPixels(pixels, 0, sw, 0, 0, sw, sh)
        val out = IntArray(sw * sh)

        val levels = when (style) {
            AnimeCartoonStyle.ANIME_CEL -> 6
            AnimeCartoonStyle.CLASSIC_CARTOON -> 5
            AnimeCartoonStyle.MANGA_INK -> 4
            AnimeCartoonStyle.ILLUSTRATION -> 8
            AnimeCartoonStyle.CARTOON_3D -> 10
            AnimeCartoonStyle.NONE -> 255
        }
        val step = 255f / (levels - 1).coerceAtLeast(1)

        val edgeThreshold = when (style) {
            AnimeCartoonStyle.MANGA_INK -> 42
            AnimeCartoonStyle.CLASSIC_CARTOON -> 52
            AnimeCartoonStyle.ANIME_CEL -> 68
            AnimeCartoonStyle.ILLUSTRATION -> 78
            AnimeCartoonStyle.CARTOON_3D -> 96
            AnimeCartoonStyle.NONE -> 255
        }

        for (y in 0 until sh) {
            for (x in 0 until sw) {
                val idx = y * sw + x
                val c = pixels[idx]
                var r = Color.red(c)
                var g = Color.green(c)
                var b = Color.blue(c)

                // Simple 4-neighbor Sobel-like luminance edge detection
                val rightC = pixels[y * sw + min(sw - 1, x + 1)]
                val downC = pixels[min(sh - 1, y + 1) * sw + x]
                val luma = (r * 3 + g * 6 + b) / 10
                val lumaR = (Color.red(rightC) * 3 + Color.green(rightC) * 6 + Color.blue(rightC)) / 10
                val lumaD = (Color.red(downC) * 3 + Color.green(downC) * 6 + Color.blue(downC)) / 10
                val edgeMag = abs(luma - lumaR) + abs(luma - lumaD)

                if (edgeMag > edgeThreshold && style != AnimeCartoonStyle.CARTOON_3D) {
                    val ink = if (style == AnimeCartoonStyle.ILLUSTRATION) 46 else 18
                    out[idx] = Color.argb(Color.alpha(c), ink, ink, ink + 6)
                    continue
                }

                if (style == AnimeCartoonStyle.MANGA_INK) {
                    var q = ((luma / step).roundToInt() * step).roundToInt().coerceIn(0, 255)
                    // Subtle manga halftone dot pattern in mid-tones
                    if (q in 70..190 && (x % 4 == 0 && y % 4 == 0)) {
                        q = (q - 45).coerceAtLeast(15)
                    }
                    out[idx] = Color.argb(Color.alpha(c), q, q, q)
                } else {
                    // Vibrancy / cel-shading boost before quantization
                    val avg = (r + g + b) / 3f
                    val boost = when (style) {
                        AnimeCartoonStyle.ANIME_CEL -> 1.32f
                        AnimeCartoonStyle.CLASSIC_CARTOON -> 1.38f
                        AnimeCartoonStyle.CARTOON_3D -> 1.24f
                        AnimeCartoonStyle.ILLUSTRATION -> 1.15f
                        else -> 1f
                    }
                    r = (avg + (r - avg) * boost).roundToInt().coerceIn(0, 255)
                    g = (avg + (g - avg) * boost).roundToInt().coerceIn(0, 255)
                    b = (avg + (b - avg) * boost).roundToInt().coerceIn(0, 255)

                    val qr = ((r / step).roundToInt() * step).roundToInt().coerceIn(0, 255)
                    val qg = ((g / step).roundToInt() * step).roundToInt().coerceIn(0, 255)
                    val qb = ((b / step).roundToInt() * step).roundToInt().coerceIn(0, 255)

                    if (style == AnimeCartoonStyle.CARTOON_3D) {
                        // Smooth sculpted blend between original smooth tone & quantized cel shade
                        val sr = ((r * 0.55f + qr * 0.45f) * 1.04f).roundToInt().coerceIn(0, 255)
                        val sg = ((g * 0.55f + qg * 0.45f) * 1.04f).roundToInt().coerceIn(0, 255)
                        val sb = ((b * 0.55f + qb * 0.45f) * 1.06f).roundToInt().coerceIn(0, 255)
                        out[idx] = Color.argb(Color.alpha(c), sr, sg, sb)
                    } else {
                        out[idx] = Color.argb(Color.alpha(c), qr, qg, qb)
                    }
                }
            }
        }

        val styledSmall = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
        styledSmall.setPixels(out, 0, sw, 0, 0, sw, sh)
        return if (sw != w || sh != h) {
            Bitmap.createScaledBitmap(styledSmall, w, h, true)
        } else {
            styledSmall
        }
    }

    fun applyHistoricalPreset(
        source: Bitmap,
        preset: HistoricalEraPreset,
        titleText: String
    ): Bitmap {
        if (preset == HistoricalEraPreset.NONE && titleText.isBlank()) return source

        val w = source.width
        val h = source.height
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        if (preset != HistoricalEraPreset.NONE) {
            val matrix = StudioColorMath.buildGradingMatrix(
                contrast = preset.contrast,
                saturation = preset.saturation,
                temperature = preset.warmth,
                sepiaAmount = preset.sepiaAmount
            )
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(matrix)
            }
            canvas.drawBitmap(source, 0f, 0f, paint)

            if (preset.grainAmount > 0.02f) {
                drawDeterministicFilmGrain(canvas, w, h, preset.grainAmount)
            }
            if (preset.vignetteAmount > 0.02f) {
                drawVignette(canvas, w.toFloat(), h.toFloat(), preset.vignetteAmount)
            }

            // Subtle historical ornate hairline frame
            val inset = min(w, h) * 0.032f
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(2f, min(w, h) * 0.004f)
                color = Color.argb(145, Color.red(preset.accentHex), Color.green(preset.accentHex), Color.blue(preset.accentHex))
            }
            canvas.drawRect(inset, inset, w - inset, h - inset, framePaint)
        } else {
            canvas.drawBitmap(source, 0f, 0f, null)
        }

        // Burned-in Historical Title Plaque
        val cleanTitle = titleText.trim()
        if (cleanTitle.isNotEmpty()) {
            drawHistoricalBannerTitle(
                canvas = canvas,
                w = w.toFloat(),
                h = h.toFloat(),
                title = cleanTitle,
                accentColor = if (preset != HistoricalEraPreset.NONE) preset.accentHex else 0xFFD4AF37.toInt()
            )
        }
        return output
    }

    /**
     * Free On-Device Subject Cutout & Background Replacement.
     * Uses corner-sampled backdrop distance + center subject prior with soft alpha feathering.
     */
    fun applyLocalBackgroundReplacement(
        source: Bitmap,
        config: BackgroundReplacementConfig
    ): Bitmap {
        if (!config.isActive) return source

        val w = source.width
        val h = source.height
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(output)

        // 1. Draw chosen replacement backdrop
        val customBg = config.customBgBitmap
        if (customBg != null) {
            val scale = max(w.toFloat() / customBg.width, h.toFloat() / customBg.height)
            val dw = customBg.width * scale
            val dh = customBg.height * scale
            val left = (w - dw) / 2f
            val top = (h - dh) / 2f
            outCanvas.drawBitmap(customBg, null, RectF(left, top, left + dw, top + dh), Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    config.preset.topColor,
                    config.preset.bottomColor,
                    Shader.TileMode.CLAMP
                )
            }
            outCanvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        }

        // 2. Estimate backdrop color from border corners & compute feathered foreground mask
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val corners = listOf(
            pixels[0],
            pixels[w - 1],
            pixels[(h - 1) * w],
            pixels[(h - 1) * w + (w - 1)],
            pixels[(h / 2) * w],
            pixels[(h / 2) * w + (w - 1)]
        )
        val bgR = corners.map { Color.red(it) }.average().toFloat()
        val bgG = corners.map { Color.green(it) }.average().toFloat()
        val bgB = corners.map { Color.blue(it) }.average().toFloat()

        val threshold = (config.edgeSensitivity * 180f).coerceIn(24f, 140f)
        val cx = w * 0.5f
        val cy = h * 0.48f
        val subjectRx = w * config.subjectScaleRadius.coerceIn(0.22f, 0.75f)
        val subjectRy = h * (config.subjectScaleRadius * 1.15f).coerceIn(0.25f, 0.85f)

        val fgPixels = IntArray(w * h)
        for (y in 0 until h) {
            val dy = (y - cy) / subjectRy
            for (x in 0 until w) {
                val dx = (x - cx) / subjectRx
                val ellipseDist = dx * dx + dy * dy
                val idx = y * w + x
                val c = pixels[idx]
                val dr = Color.red(c) - bgR
                val dg = Color.green(c) - bgG
                val db = Color.blue(c) - bgB
                val colorDist = kotlin.math.sqrt(dr * dr + dg * dg + db * db)

                val centerPrior = when {
                    ellipseDist < 0.65f -> 1f
                    ellipseDist < 1.25f -> (1.25f - ellipseDist) / 0.60f
                    else -> 0f
                }
                val colorScore = ((colorDist - threshold * 0.55f) / (threshold * 0.7f)).coerceIn(0f, 1f)
                val alphaFactor = max(centerPrior * 0.92f, colorScore).coerceIn(0f, 1f)
                val outAlpha = (Color.alpha(c) * alphaFactor).roundToInt().coerceIn(0, 255)
                fgPixels[idx] = Color.argb(outAlpha, Color.red(c), Color.green(c), Color.blue(c))
            }
        }

        val fgBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        fgBitmap.setPixels(fgPixels, 0, w, 0, 0, w, h)
        outCanvas.drawBitmap(fgBitmap, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
        return output
    }

    private fun drawVignette(canvas: Canvas, w: Float, h: Float, strength: Float) {
        val alpha = (strength.coerceIn(0f, 1f) * 210).roundToInt()
        val radius = max(w, h) * 0.68f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f,
                h * 0.5f,
                radius,
                intArrayOf(Color.TRANSPARENT, Color.argb(alpha / 3, 8, 6, 12), Color.argb(alpha, 5, 4, 8)),
                floatArrayOf(0.42f, 0.78f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    private fun drawDeterministicFilmGrain(canvas: Canvas, w: Int, h: Int, amount: Float) {
        val speckAlpha = (amount.coerceIn(0f, 1f) * 55).roundToInt()
        val lightPaint = Paint().apply { color = Color.argb(speckAlpha, 255, 244, 224) }
        val darkPaint = Paint().apply { color = Color.argb(speckAlpha, 18, 12, 8) }
        var seed = 1337L
        val count = ((w * h) / 280).coerceIn(120, 2600)
        for (i in 0 until count) {
            seed = (seed * 1103515245L + 12345L) and 0x7FFFFFFFL
            val px = (seed % w).toFloat()
            seed = (seed * 1103515245L + 12345L) and 0x7FFFFFFFL
            val py = (seed % h).toFloat()
            val p = if (i % 2 == 0) lightPaint else darkPaint
            canvas.drawRect(px, py, px + 2f, py + 2f, p)
        }
    }

    private fun drawHistoricalBannerTitle(
        canvas: Canvas,
        w: Float,
        h: Float,
        title: String,
        accentColor: Int
    ) {
        val textSize = (min(w, h) * 0.052f).coerceIn(22f, 64f)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            this.textSize = textSize
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
            setShadowLayer(6f, 0f, 3f, Color.argb(200, 0, 0, 0))
        }

        val bandH = textSize * 2.1f
        val top = h - bandH - min(w, h) * 0.06f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 12, 10, 14)
        }
        val boxW = (textPaint.measureText(title) + textSize * 2.2f).coerceAtMost(w * 0.88f)
        val left = (w - boxW) * 0.5f
        val rect = RectF(left, top, left + boxW, top + bandH)
        canvas.drawRoundRect(rect, 14f, 14f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = accentColor
        }
        canvas.drawRoundRect(rect, 14f, 14f, borderPaint)

        val fm = textPaint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(title, rect.centerX(), baseline, textPaint)
    }
}
