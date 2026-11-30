package com.example.data.media

enum class ShortsCategory(val displayName: String) {
    TRENDING("Trending Shorts"),
    MOTIVATIONAL("Motivational"),
    BIRTHDAY_WEDDING("Birthday & Wedding"),
    TRAVEL_FOOD("Travel & Food"),
    ISLAMIC_REMINDERS("Islamic Reminders"),
    BUSINESS_PROMO("Business Promo"),
    PHOTO_SLIDESHOW("Photo Slideshow"),
    CINEMATIC_STATUS("Cinematic Status")
}

enum class ShortsAspectFormat(
    val label: String,
    val ratio: Float,
    val videoPreset: VideoAspectPreset
) {
    REELS_9_16("9:16 Vertical", 9f / 16f, VideoAspectPreset.PORTRAIT_9_16),
    SQUARE_1_1("1:1 Square", 1f, VideoAspectPreset.SQUARE_1_1),
    WIDE_16_9("16:9 Widescreen", 16f / 9f, VideoAspectPreset.LANDSCAPE_16_9)
}

data class ShortsTemplate(
    val id: String,
    val category: ShortsCategory,
    val name: String,
    val defaultHeadline: String,
    val defaultSubheadline: String,
    val defaultAspect: ShortsAspectFormat,
    val lutPreset: CinematicLutPreset,
    val transition: VideoTransitionStyle,
    val recommendedMusic: BuiltInMusicTrack,
    val slideDurationMs: Long,
    val accentColorArgb: Int,
    val isFree: Boolean = true
)

object ShortsTemplateCatalog {
    val allTemplates: List<ShortsTemplate> = listOf(
        ShortsTemplate(
            id = "trend_neon",
            category = ShortsCategory.TRENDING,
            name = "Neon Hook Cut",
            defaultHeadline = "WAIT FOR THE DROP",
            defaultSubheadline = "Shot & graded in ProEdit",
            defaultAspect = ShortsAspectFormat.REELS_9_16,
            lutPreset = CinematicLutPreset.CYBER_VIOLET,
            transition = VideoTransitionStyle.PULSE_BEAT,
            recommendedMusic = BuiltInMusicTrack.UPBEAT_SHORTS,
            slideDurationMs = 2400L,
            accentColorArgb = 0xFFA855F7.toInt()
        ),
        ShortsTemplate(
            id = "motiv_grit",
            category = ShortsCategory.MOTIVATIONAL,
            name = "Discipline & Focus",
            defaultHeadline = "STAY CONSISTENT",
            defaultSubheadline = "Small steps every single day",
            defaultAspect = ShortsAspectFormat.REELS_9_16,
            lutPreset = CinematicLutPreset.MOODY_NOIR,
            transition = VideoTransitionStyle.ZOOM_IN,
            recommendedMusic = BuiltInMusicTrack.CINEMATIC_PULSE,
            slideDurationMs = 3000L,
            accentColorArgb = 0xFF38BDF8.toInt()
        ),
        ShortsTemplate(
            id = "bday_wedding",
            category = ShortsCategory.BIRTHDAY_WEDDING,
            name = "Golden Celebration",
            defaultHeadline = "FOREVER & ALWAYS",
            defaultSubheadline = "Cherished memories together",
            defaultAspect = ShortsAspectFormat.REELS_9_16,
            lutPreset = CinematicLutPreset.GOLDEN_HOUR,
            transition = VideoTransitionStyle.FADE_BLACK,
            recommendedMusic = BuiltInMusicTrack.WARM_TRAVEL,
            slideDurationMs = 3200L,
            accentColorArgb = 0xFFFDE047.toInt()
        ),
        ShortsTemplate(
            id = "travel_food",
            category = ShortsCategory.TRAVEL_FOOD,
            name = "Wanderlust Reel",
            defaultHeadline = "TASTE THE JOURNEY",
            defaultSubheadline = "Weekend escapes & flavor",
            defaultAspect = ShortsAspectFormat.REELS_9_16,
            lutPreset = CinematicLutPreset.TEAL_ORANGE,
            transition = VideoTransitionStyle.KEN_BURNS,
            recommendedMusic = BuiltInMusicTrack.WARM_TRAVEL,
            slideDurationMs = 2600L,
            accentColorArgb = 0xFF38BDF8.toInt()
        ),
        ShortsTemplate(
            id = "islamic_reminder",
            category = ShortsCategory.ISLAMIC_REMINDERS,
            name = "Jumu'ah Reflection",
            defaultHeadline = "SUBHANALLAH • REMEMBER",
            defaultSubheadline = "Verily, with hardship comes ease",
            defaultAspect = ShortsAspectFormat.REELS_9_16,
            lutPreset = CinematicLutPreset.KODAK_FILM,
            transition = VideoTransitionStyle.FADE_BLACK,
            recommendedMusic = BuiltInMusicTrack.ISLAMIC_SERENE,
            slideDurationMs = 3600L,
            accentColorArgb = 0xFFE5B84B.toInt()
        ),
        ShortsTemplate(
            id = "biz_promo",
            category = ShortsCategory.BUSINESS_PROMO,
            name = "Brand Launch 1:1",
            defaultHeadline = "NEW COLLECTION LIVE",
            defaultSubheadline = "Crafted for modern creators",
            defaultAspect = ShortsAspectFormat.SQUARE_1_1,
            lutPreset = CinematicLutPreset.ARCTIC_STEEL,
            transition = VideoTransitionStyle.ZOOM_IN,
            recommendedMusic = BuiltInMusicTrack.UPBEAT_SHORTS,
            slideDurationMs = 2500L,
            accentColorArgb = 0xFF3B82F6.toInt()
        ),
        ShortsTemplate(
            id = "photo_slide",
            category = ShortsCategory.PHOTO_SLIDESHOW,
            name = "Memory Slideshow",
            defaultHeadline = "HIGHLIGHTS 2026",
            defaultSubheadline = "Captured moments in motion",
            defaultAspect = ShortsAspectFormat.WIDE_16_9,
            lutPreset = CinematicLutPreset.MATTE_FADE,
            transition = VideoTransitionStyle.KEN_BURNS,
            recommendedMusic = BuiltInMusicTrack.WARM_TRAVEL,
            slideDurationMs = 3000L,
            accentColorArgb = 0xFFFFFFFF.toInt()
        ),
        ShortsTemplate(
            id = "cine_status",
            category = ShortsCategory.CINEMATIC_STATUS,
            name = "Midnight Status",
            defaultHeadline = "SILENCE SPEAKS LOUDEST",
            defaultSubheadline = "35mm night status",
            defaultAspect = ShortsAspectFormat.REELS_9_16,
            lutPreset = CinematicLutPreset.KODAK_FILM,
            transition = VideoTransitionStyle.FADE_BLACK,
            recommendedMusic = BuiltInMusicTrack.CINEMATIC_PULSE,
            slideDurationMs = 3400L,
            accentColorArgb = 0xFFC084FC.toInt()
        )
    )
}
