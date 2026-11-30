package com.example.data.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class MakeupPreset(
    val displayName: String,
    val cheekTintArgb: Int,
    val cheekAlpha: Float,
    val lipWarmth: Float
) {
    NONE("None", 0, 0f, 0f),
    NATURAL_DEWY("Natural Dewy", 0xFFFF8FA3.toInt(), 0.14f, 0.15f),
    SOFT_ROSE("Soft Rose", 0xFFF472B6.toInt(), 0.22f, 0.28f),
    WARM_BRONZE("Warm Bronze", 0xFFD97706.toInt(), 0.20f, 0.22f),
    EDITORIAL_BERRY("Berry Glam", 0xFFBE185D.toInt(), 0.26f, 0.35f),
    CLASSIC_GLOW("Classic Glow", 0xFFFB7185.toInt(), 0.18f, 0.24f)
}

enum class HairColorPreset(
    val displayName: String,
    val tintColor: Int,
    val strength: Float
) {
    ORIGINAL("Original", 0, 0f),
    ESPRESSO("Espresso", 0xFF3E2723.toInt(), 0.34f),
    AUBURN_COPPER("Auburn", 0xFFB45309.toInt(), 0.42f),
    HONEY_BLONDE("Honey Gold", 0xFFEAB308.toInt(), 0.38f),
    MIDNIGHT_VIOLET("Violet Ink", 0xFF7E22CE.toInt(), 0.42f),
    SILVER_ASH("Silver Ash", 0xFF94A3B8.toInt(), 0.40f)
}

data class HealSpot(
    val xNorm: Float, // 0f..1f
    val yNorm: Float, // 0f..1f
    val radiusNorm: Float = 0.045f
)

data class BeautyAdjustments(
    val skinSmoothing: Float = 0f,     // 0f..1f
    val autoBlemishClean: Boolean = false,
    val healSpots: List<HealSpot> = emptyList(),
    val teethWhitening: Float = 0f,    // 0f..1f
    val eyeEnhancement: Float = 0f,    // 0f..1f
    val makeupPreset: MakeupPreset = MakeupPreset.NONE,
    val hairColorPreset: HairColorPreset = HairColorPreset.ORIGINAL,
    val faceLighting: Float = 0f,      // 0f..1f
    val reshapeSlim: Float = 0f,       // -0.25f..0.25f
    val naturalRetouchActive: Boolean = false
) {
    val hasAnyChanges: Boolean
        get() = skinSmoothing > 0.01f ||
            autoBlemishClean ||
            healSpots.isNotEmpty() ||
            teethWhitening > 0.01f ||
            eyeEnhancement > 0.01f ||
            makeupPreset != MakeupPreset.NONE ||
            hairColorPreset != HairColorPreset.ORIGINAL ||
            faceLighting > 0.01f ||
            abs(reshapeSlim) > 0.01f ||
            naturalRetouchActive
}

/**
 * 100% Free, on-device Portrait & Beauty processor designed to run safely
 * inside bounded mobile RAM budgets without cloud calls or paid SDKs.
 */
object PhotoBeautyProcessor {

    fun applyBeautyEdits(source: Bitmap, beauty: BeautyAdjustments): Bitmap {
        if (!beauty.hasAnyChanges) return source

        var working = source.copy(Bitmap.Config.ARGB_8888, true)

        // 1. Face Reshape / Slim Warp (horizontal subtle contour pinch around portrait center)
        if (abs(beauty.reshapeSlim) > 0.01f) {
            val warped = applyPortraitReshape(working, beauty.reshapeSlim)
            if (warped !== working) {
                working = warped
            }
        }

        // 2. Tap-to-Heal Blemish Removal + Auto Blemish Spot Smoothing
        if (beauty.healSpots.isNotEmpty()) {
            applySpotHealing(working, beauty.healSpots)
        }

        val effectiveSkin = if (beauty.naturalRetouchActive) {
            max(beauty.skinSmoothing, 0.45f)
        } else {
            beauty.skinSmoothing
        }
        val effectiveEyes = if (beauty.naturalRetouchActive) {
            max(beauty.eyeEnhancement, 0.35f)
        } else {
            beauty.eyeEnhancement
        }
        val effectiveTeeth = if (beauty.naturalRetouchActive) {
            max(beauty.teethWhitening, 0.28f)
        } else {
            beauty.teethWhitening
        }
        val effectiveLight = if (beauty.naturalRetouchActive) {
            max(beauty.faceLighting, 0.25f)
        } else {
            beauty.faceLighting
        }

        // 3. Combined Pixel Pass: Skin Smoothing, Auto-Blemish, Teeth Whitening, Eye Clarity, Hair Tint
        val needsPixelPass = effectiveSkin > 0.02f ||
            beauty.autoBlemishClean ||
            effectiveTeeth > 0.02f ||
            effectiveEyes > 0.02f ||
            beauty.hairColorPreset != HairColorPreset.ORIGINAL

        if (needsPixelPass) {
            applyPortraitPixelPass(
                bitmap = working,
                skinSmooth = effectiveSkin,
                autoBlemish = beauty.autoBlemishClean,
                teethWhiten = effectiveTeeth,
                eyeEnhance = effectiveEyes,
                hairPreset = beauty.hairColorPreset
            )
        }

        // 4. Studio Face Lighting & Soft Makeup Glow
        if (effectiveLight > 0.02f) {
            applyFaceKeyLight(working, effectiveLight)
        }
        if (beauty.makeupPreset != MakeupPreset.NONE) {
            applyMakeupPreset(working, beauty.makeupPreset)
        }

        return working
    }

    private fun applyPortraitReshape(source: Bitmap, slimAmount: Float): Bitmap {
        val w = source.width
        val h = source.height
        val srcPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)
        val outPixels = IntArray(w * h)

        val cx = w * 0.5f
        val halfW = (w * 0.5f).coerceAtLeast(1f)
        val strength = slimAmount.coerceIn(-0.28f, 0.28f) * 0.22f

        for (y in 0 until h) {
            val fy = y.toFloat() / h
            val dy = (fy - 0.5f) * 2f
            val yWeight = (1f - dy * dy).coerceIn(0f, 1f)
            val rowOffset = y * w
            for (x in 0 until w) {
                val dxNorm = (x - cx) / halfW
                val edgeTaper = (1f - abs(dxNorm)).coerceIn(0f, 1f)
                // Positive slimAmount slims horizontally -> inverse lookup samples outward
                val srcX = (x + dxNorm * edgeTaper * yWeight * strength * w).coerceIn(0f, (w - 1).toFloat())
                val x0 = srcX.toInt()
                val x1 = (x0 + 1).coerceAtMost(w - 1)
                val frac = srcX - x0

                val c0 = srcPixels[rowOffset + x0]
                val c1 = srcPixels[rowOffset + x1]
                val a = (Color.alpha(c0) * (1f - frac) + Color.alpha(c1) * frac).roundToInt().coerceIn(0, 255)
                val r = (Color.red(c0) * (1f - frac) + Color.red(c1) * frac).roundToInt().coerceIn(0, 255)
                val g = (Color.green(c0) * (1f - frac) + Color.green(c1) * frac).roundToInt().coerceIn(0, 255)
                val b = (Color.blue(c0) * (1f - frac) + Color.blue(c1) * frac).roundToInt().coerceIn(0, 255)
                outPixels[rowOffset + x] = Color.argb(a, r, g, b)
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun applySpotHealing(bitmap: Bitmap, spots: List<HealSpot>) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        for (spot in spots) {
            val sx = (spot.xNorm.coerceIn(0f, 1f) * w).roundToInt()
            val sy = (spot.yNorm.coerceIn(0f, 1f) * h).roundToInt()
            val r = (min(w, h) * spot.radiusNorm.coerceIn(0.015f, 0.12f)).roundToInt().coerceAtLeast(3)
            val outerR = r + max(4, r / 2)

            // Sample clean ring outside the blemish radius
            var sumR = 0L
            var sumG = 0L
            var sumB = 0L
            var ringCount = 0L
            for (py in (sy - outerR).coerceAtLeast(0)..(sy + outerR).coerceAtMost(h - 1)) {
                for (px in (sx - outerR).coerceAtLeast(0)..(sx + outerR).coerceAtMost(w - 1)) {
                    val dist = hypot((px - sx).toDouble(), (py - sy).toDouble())
                    if (dist >= r && dist <= outerR) {
                        val c = pixels[py * w + px]
                        sumR += Color.red(c)
                        sumG += Color.green(c)
                        sumB += Color.blue(c)
                        ringCount++
                    }
                }
            }
            if (ringCount == 0L) continue
            val avgR = (sumR / ringCount).toInt()
            val avgG = (sumG / ringCount).toInt()
            val avgB = (sumB / ringCount).toInt()

            for (py in (sy - r).coerceAtLeast(0)..(sy + r).coerceAtMost(h - 1)) {
                for (px in (sx - r).coerceAtLeast(0)..(sx + r).coerceAtMost(w - 1)) {
                    val dist = hypot((px - sx).toDouble(), (py - sy).toDouble()).toFloat()
                    if (dist <= r) {
                        val weight = ((1f - dist / r) * 0.88f).coerceIn(0f, 1f)
                        val orig = pixels[py * w + px]
                        val nr = (Color.red(orig) * (1f - weight) + avgR * weight).roundToInt().coerceIn(0, 255)
                        val ng = (Color.green(orig) * (1f - weight) + avgG * weight).roundToInt().coerceIn(0, 255)
                        val nb = (Color.blue(orig) * (1f - weight) + avgB * weight).roundToInt().coerceIn(0, 255)
                        pixels[py * w + px] = Color.argb(Color.alpha(orig), nr, ng, nb)
                    }
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun applyPortraitPixelPass(
        bitmap: Bitmap,
        skinSmooth: Float,
        autoBlemish: Boolean,
        teethWhiten: Float,
        eyeEnhance: Float,
        hairPreset: HairColorPreset
    ) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = pixels.clone()

        val smoothBlend = (skinSmooth * 0.72f + if (autoBlemish) 0.24f else 0f).coerceIn(0f, 0.85f)
        val radius = if (skinSmooth > 0.55f) 3 else 2

        val hairR = Color.red(hairPreset.tintColor)
        val hairG = Color.green(hairPreset.tintColor)
        val hairB = Color.blue(hairPreset.tintColor)

        for (y in 1 until h - 1) {
            val yNorm = y.toFloat() / h
            for (x in 1 until w - 1) {
                val xNorm = x.toFloat() / w
                val idx = y * w + x
                val c = pixels[idx]
                val a = Color.alpha(c)
                var r = Color.red(c)
                var g = Color.green(c)
                var b = Color.blue(c)

                val luma = (0.299f * r + 0.587f * g + 0.114f * b)
                val cb = 128f - 0.168736f * r - 0.331264f * g + 0.5f * b
                val cr = 128f + 0.5f * r - 0.418688f * g - 0.081312f * b
                val isSkin = cb in 77f..132f && cr in 132f..178f

                // Skin smoothing / auto-blemish: edge-preserving box average on skin tones only
                if (smoothBlend > 0.01f && isSkin) {
                    var sumR = 0
                    var sumG = 0
                    var sumB = 0
                    var count = 0
                    for (dy in -radius..radius) {
                        val ny = (y + dy).coerceIn(0, h - 1)
                        for (dx in -radius..radius) {
                            val nx = (x + dx).coerceIn(0, w - 1)
                            val nc = pixels[ny * w + nx]
                            val nr = Color.red(nc)
                            val ng = Color.green(nc)
                            val nb = Color.blue(nc)
                            val nluma = 0.299f * nr + 0.587f * ng + 0.114f * nb
                            if (abs(nluma - luma) < 28f) {
                                sumR += nr
                                sumG += ng
                                sumB += nb
                                count++
                            }
                        }
                    }
                    if (count > 0) {
                        val avgR = sumR.toFloat() / count
                        val avgG = sumG.toFloat() / count
                        val avgB = sumB.toFloat() / count
                        r = (r * (1f - smoothBlend) + avgR * smoothBlend).roundToInt().coerceIn(0, 255)
                        g = (g * (1f - smoothBlend) + avgG * smoothBlend).roundToInt().coerceIn(0, 255)
                        b = (b * (1f - smoothBlend) + avgB * smoothBlend).roundToInt().coerceIn(0, 255)
                    }
                }

                // Teeth whitening: target bright warm/yellowish ivory highlights in lower-center face zone
                if (teethWhiten > 0.01f && xNorm in 0.28f..0.72f && yNorm in 0.45f..0.78f) {
                    val isWarmBright = luma > 135f && r >= b - 4 && (r - b) < 75 && !(cr > 152f && g < 140)
                    if (isWarmBright) {
                        val avg = (r + g + b) / 3f
                        val lift = 22f * teethWhiten
                        val desat = 0.55f * teethWhiten
                        r = (r * (1f - desat) + (avg + lift) * desat).roundToInt().coerceIn(0, 255)
                        g = (g * (1f - desat) + (avg + lift) * desat).roundToInt().coerceIn(0, 255)
                        b = (b * (1f - desat) + (avg + lift * 1.15f) * desat).roundToInt().coerceIn(0, 255)
                    }
                }

                // Eye enhancement: crisp micro-contrast & sparkle in upper-center portrait region
                if (eyeEnhance > 0.01f && xNorm in 0.24f..0.76f && yNorm in 0.22f..0.52f && !isSkin) {
                    val left = pixels[y * w + (x - 1)]
                    val right = pixels[y * w + (x + 1)]
                    val avgNeighbor = (
                        (Color.red(left) + Color.green(left) + Color.blue(left)) +
                            (Color.red(right) + Color.green(right) + Color.blue(right))
                        ) / 6f
                    val detail = (luma - avgNeighbor) * (eyeEnhance * 1.45f)
                    val sparkle = if (luma > 165f) eyeEnhance * 18f else 0f
                    r = (r + detail + sparkle).roundToInt().coerceIn(0, 255)
                    g = (g + detail + sparkle).roundToInt().coerceIn(0, 255)
                    b = (b + detail + sparkle).roundToInt().coerceIn(0, 255)
                }

                // Hair color adjustment: non-skin dark/upper-frame strands preserving texture
                if (hairPreset != HairColorPreset.ORIGINAL && !isSkin && yNorm < 0.72f && luma < 155f) {
                    val hairWeight = hairPreset.strength * ((160f - luma) / 160f).coerceIn(0.2f, 1f)
                    r = (r * (1f - hairWeight) + hairR * hairWeight).roundToInt().coerceIn(0, 255)
                    g = (g * (1f - hairWeight) + hairG * hairWeight).roundToInt().coerceIn(0, 255)
                    b = (b * (1f - hairWeight) + hairB * hairWeight).roundToInt().coerceIn(0, 255)
                }

                out[idx] = Color.argb(a, r, g, b)
            }
        }
        bitmap.setPixels(out, 0, w, 0, 0, w, h)
    }

    private fun applyFaceKeyLight(bitmap: Bitmap, intensity: Float) {
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val canvas = Canvas(bitmap)
        val alpha = (intensity.coerceIn(0f, 1f) * 90).roundToInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            shader = RadialGradient(
                w * 0.5f,
                h * 0.42f,
                min(w, h) * 0.52f,
                intArrayOf(
                    Color.argb(alpha, 255, 246, 236),
                    Color.argb(alpha / 2, 255, 240, 230),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    private fun applyMakeupPreset(bitmap: Bitmap, preset: MakeupPreset) {
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val canvas = Canvas(bitmap)
        val tintR = Color.red(preset.cheekTintArgb)
        val tintG = Color.green(preset.cheekTintArgb)
        val tintB = Color.blue(preset.cheekTintArgb)
        val cheekAlpha = (preset.cheekAlpha * 255).roundToInt().coerceIn(0, 95)

        val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        }

        // Left & right soft cheek blush
        listOf(0.37f to 0.52f, 0.63f to 0.52f).forEach { (cxRatio, cyRatio) ->
            blushPaint.shader = RadialGradient(
                w * cxRatio,
                h * cyRatio,
                min(w, h) * 0.14f,
                intArrayOf(
                    Color.argb(cheekAlpha, tintR, tintG, tintB),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(w * cxRatio, h * cyRatio, min(w, h) * 0.14f, blushPaint)
        }

        // Subtle lip warmth glow
        val lipAlpha = (preset.lipWarmth * 165).roundToInt().coerceIn(0, 80)
        blushPaint.shader = RadialGradient(
            w * 0.5f,
            h * 0.63f,
            min(w, h) * 0.10f,
            intArrayOf(
                Color.argb(lipAlpha, tintR, tintG, tintB),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f, h * 0.63f, min(w, h) * 0.10f, blushPaint)
    }
}
