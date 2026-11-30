package com.example.data.media

import android.graphics.ColorMatrix

enum class EffectTierBadge(val label: String) {
    FREE_LOCAL("FREE • ON-DEVICE"),
    CLOUD_FREE_TIER("CLOUD AI • FREE TIER"),
    CLOUD_BLAZE_PLAN("CLOUD AI • BLAZE PLAN")
}

enum class CinematicLutPreset(
    val displayName: String,
    val subtitle: String,
    val contrastBoost: Float = 1f,
    val saturationBoost: Float = 1f,
    val brightnessOffset: Float = 0f,
    val temperatureShift: Float = 0f, // -1 cool .. +1 warm
    val tintShift: Float = 0f,        // -1 green .. +1 magenta
    val matteFade: Float = 0f,        // 0..1 lifts blacks
    val vignetteStrength: Float = 0f
) {
    ORIGINAL("Natural", "True camera colors"),
    TEAL_ORANGE("Teal & Orange", "Blockbuster dual-tone cinema LUT", contrastBoost = 1.14f, saturationBoost = 1.15f, temperatureShift = 0.22f, vignetteStrength = 0.28f),
    MOODY_NOIR("Moody Noir", "Deep shadow monochrome", contrastBoost = 1.32f, saturationBoost = 0.12f, brightnessOffset = -8f, matteFade = 0.08f, vignetteStrength = 0.48f),
    GOLDEN_HOUR("Golden Hour", "Warm sun-drenched glow", contrastBoost = 1.08f, saturationBoost = 1.18f, brightnessOffset = 8f, temperatureShift = 0.42f, vignetteStrength = 0.15f),
    KODAK_FILM("Kodak 2383", "Rich print film contrast & fade", contrastBoost = 1.16f, saturationBoost = 1.06f, temperatureShift = 0.12f, matteFade = 0.18f, vignetteStrength = 0.25f),
    VINTAGE_8MM("Vintage 8mm", "Warm faded celluloid", contrastBoost = 0.96f, saturationBoost = 0.78f, temperatureShift = 0.35f, tintShift = 0.08f, matteFade = 0.28f, vignetteStrength = 0.42f),
    CYBER_VIOLET("Cyber Violet", "Obsidian neon purple & blue", contrastBoost = 1.18f, saturationBoost = 1.24f, temperatureShift = -0.25f, tintShift = 0.34f, vignetteStrength = 0.30f),
    ARCTIC_STEEL("Arctic Blue", "Crisp cool desaturated steel", contrastBoost = 1.12f, saturationBoost = 0.76f, temperatureShift = -0.38f, matteFade = 0.10f, vignetteStrength = 0.22f),
    MATTE_FADE("Soft Matte", "Editorial lifted blacks", contrastBoost = 0.92f, saturationBoost = 0.88f, brightnessOffset = 6f, matteFade = 0.32f, vignetteStrength = 0.12f)
}

enum class AnimeCartoonStyle(
    val displayName: String,
    val description: String,
    val supportsVideoShader: Boolean
) {
    NONE("Original", "No cartoon stylization", true),
    ANIME_CEL("Anime Cel", "Clean cel-shaded vibrant anime look", true),
    CLASSIC_CARTOON("Cartoon", "Bold ink outlines & comic colors", true),
    MANGA_INK("Manga Ink", "B&W crisp ink lines & halftone", true),
    ILLUSTRATION("Illustration", "Soft storybook painted wash", true),
    CARTOON_3D("3D Toon", "Smooth sculpted 3D render look", true)
}

enum class HistoricalEraPreset(
    val displayName: String,
    val eraTagline: String,
    val defaultBannerTitle: String,
    val sepiaAmount: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val warmth: Float = 0f,
    val grainAmount: Float = 0f,
    val vignetteAmount: Float = 0f,
    val accentHex: Int = 0xFFD4AF37.toInt()
) {
    NONE("None", "Modern digital frame", ""),
    ANCIENT_KINGDOM(
        displayName = "Ancient Kingdom",
        eraTagline = "Sunlit gold leaf & stone",
        defaultBannerTitle = "THE ANCIENT KINGDOM",
        sepiaAmount = 0.42f,
        contrast = 1.18f,
        saturation = 0.85f,
        warmth = 0.35f,
        grainAmount = 0.22f,
        vignetteAmount = 0.45f,
        accentHex = 0xFFD4AF37.toInt()
    ),
    ROYAL_PALACE(
        displayName = "Royal Dynasty",
        eraTagline = "Regal velvet, gold & deep contrast",
        defaultBannerTitle = "ROYAL CHRONICLES",
        sepiaAmount = 0.18f,
        contrast = 1.24f,
        saturation = 1.12f,
        warmth = 0.20f,
        grainAmount = 0.12f,
        vignetteAmount = 0.50f,
        accentHex = 0xFFE5B84B.toInt()
    ),
    WARRIOR_BRONZE(
        displayName = "Warrior Saga",
        eraTagline = "Gritty bronze, steel & battle contrast",
        defaultBannerTitle = "RISE OF THE WARRIOR",
        sepiaAmount = 0.30f,
        contrast = 1.35f,
        saturation = 0.65f,
        warmth = 0.10f,
        grainAmount = 0.30f,
        vignetteAmount = 0.55f,
        accentHex = 0xFFCD7F32.toInt()
    ),
    VINTAGE_1920S(
        displayName = "1920s Nitrate",
        eraTagline = "Silent cinema silver & flicker grain",
        defaultBannerTitle = "ARCHIVE • ANNO 1924",
        sepiaAmount = 0.72f,
        contrast = 1.28f,
        saturation = 0.18f,
        warmth = 0.25f,
        grainAmount = 0.45f,
        vignetteAmount = 0.65f,
        accentHex = 0xFFE2C992.toInt()
    ),
    HISTORICAL_FILM(
        displayName = "Chronicle Film",
        eraTagline = "Archival 16mm documentary tone",
        defaultBannerTitle = "HISTORICAL ARCHIVE",
        sepiaAmount = 0.28f,
        contrast = 1.10f,
        saturation = 0.72f,
        warmth = 0.15f,
        grainAmount = 0.32f,
        vignetteAmount = 0.38f,
        accentHex = 0xFFCDB38B.toInt()
    ),
    OLD_CAMERA(
        displayName = "Old Camera",
        eraTagline = "Aged lens warm tint & dust",
        defaultBannerTitle = "MEMORY REEL",
        sepiaAmount = 0.55f,
        contrast = 0.98f,
        saturation = 0.65f,
        warmth = 0.38f,
        grainAmount = 0.36f,
        vignetteAmount = 0.52f,
        accentHex = 0xFFF3D5A5.toInt()
    )
}

enum class VideoTransitionStyle(val displayName: String) {
    NONE("Cut"),
    FADE_BLACK("Fade In/Out"),
    ZOOM_IN("Smooth Zoom"),
    KEN_BURNS("Ken Burns Pan"),
    PULSE_BEAT("Beat Zoom")
}

object StudioColorMath {

    /**
     * Builds a 4x5 Android ColorMatrix combining exposure, contrast, saturation,
     * temperature/tint, sepia, and matte black-lift for both Photo and Video grading.
     */
    fun buildGradingMatrix(
        brightness: Float = 0f,
        contrast: Float = 1f,
        saturation: Float = 1f,
        temperature: Float = 0f,
        tint: Float = 0f,
        matteFade: Float = 0f,
        sepiaAmount: Float = 0f
    ): ColorMatrix {
        val result = ColorMatrix()

        // 1. Saturation
        val sat = ColorMatrix().apply { setSaturation(saturation.coerceIn(0f, 2.2f)) }
        result.postConcat(sat)

        // 2. Sepia blend if requested
        if (sepiaAmount > 0.01f) {
            val s = sepiaAmount.coerceIn(0f, 1f)
            val inv = 1f - s
            val sepia = ColorMatrix(
                floatArrayOf(
                    inv + s * 0.393f, s * 0.769f, s * 0.189f, 0f, 0f,
                    s * 0.349f, inv + s * 0.686f, s * 0.168f, 0f, 0f,
                    s * 0.272f, s * 0.534f, inv + s * 0.131f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(sepia)
        }

        // 3. Temperature & Tint + Matte Fade + Contrast + Brightness
        val rScale = contrast * (1f + temperature * 0.20f + tint * 0.08f)
        val gScale = contrast * (1f - tint * 0.14f)
        val bScale = contrast * (1f - temperature * 0.20f + tint * 0.08f)
        val baseTranslate = (-0.5f * contrast + 0.5f) * 255f + brightness * 1.4f + matteFade * 36f
        val rTrans = baseTranslate + temperature * 14f
        val gTrans = baseTranslate - tint * 8f
        val bTrans = baseTranslate - temperature * 14f

        val tone = ColorMatrix(
            floatArrayOf(
                rScale.coerceIn(0.2f, 2.5f), 0f, 0f, 0f, rTrans,
                0f, gScale.coerceIn(0.2f, 2.5f), 0f, 0f, gTrans,
                0f, 0f, bScale.coerceIn(0.2f, 2.5f), 0f, bTrans,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(tone)
        return result
    }

    /**
     * Converts an Android 4x5 ColorMatrix (row-major 0..255 offsets) into a
     * column-major 4x4 OpenGL RGBA matrix (normalized 0..1 offsets) for Media3 RgbMatrix.
     */
    fun toGlMatrix4x4(colorMatrix: ColorMatrix): FloatArray {
        val m = colorMatrix.array
        // Android ColorMatrix is row-major 4x5:
        // R' = m[0]R + m[1]G + m[2]B + m[3]A + m[4]/255
        // OpenGL column-major 4x4:
        return floatArrayOf(
            m[0], m[5], m[10], 0f,
            m[1], m[6], m[11], 0f,
            m[2], m[7], m[12], 0f,
            m[4] / 255f, m[9] / 255f, m[14] / 255f, 1f
        )
    }
}
