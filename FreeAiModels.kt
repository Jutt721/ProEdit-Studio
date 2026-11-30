package com.example.data.freeai

import androidx.compose.ui.graphics.Color
import com.example.ui.photo.PhotoToolTab
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioWarning
import com.example.ui.video.VideoToolTab

enum class FreeAiTierBadge(val label: String, val accentColor: Color) {
    FREE("Free", StudioSuccess),
    FREE_WITH_LIMITS("Free with limits", CyanSpark),
    REQUIRES_KEY_OR_PAID("Requires API key / paid service", StudioWarning)
}

enum class FreeAiCategory(val label: String) {
    ALL("All Tools"),
    IMAGE_GEN("Image Gen"),
    PHOTO_EDIT("Photo Edit"),
    VIDEO("Video AI"),
    WRITING("Writing"),
    AUDIO("Audio & TTS"),
    MODELS("Open Models")
}

enum class ImageGenStyle(val displayName: String, val promptSuffix: String) {
    REALISTIC("Realistic", "photorealistic, ultra detailed, natural studio lighting, sharp focus"),
    AI_ART("AI Art", "digital concept art, rich color harmony, expressive brushwork, gallery quality"),
    ANIME("Anime", "anime film key visual, crisp lineart, vibrant cel shading, atmospheric glow"),
    CARTOON("Cartoon", "bold stylized cartoon illustration, clean outlines, expressive playful colors"),
    RENDER_3D("3D", "stylized 3D octane render, soft subsurface scattering, volumetric studio light"),
    CINEMATIC("Cinematic", "35mm anamorphic cinema frame, dramatic chiaroscuro, rich film grain")
}

enum class OpenImageModel(
    val id: String,
    val displayName: String,
    val licenseName: String,
    val commercialNote: String,
    val tierBadge: FreeAiTierBadge
) {
    FLUX_SCHNELL(
        id = "black-forest-labs/FLUX.1-schnell",
        displayName = "FLUX.1 Schnell",
        licenseName = "Apache 2.0",
        commercialNote = "Commercial use permitted",
        tierBadge = FreeAiTierBadge.REQUIRES_KEY_OR_PAID
    ),
    SDXL_BASE(
        id = "stabilityai/stable-diffusion-xl-base-1.0",
        displayName = "Stable Diffusion XL 1.0",
        licenseName = "CreativeML Open RAIL++-M",
        commercialNote = "Commercial use permitted (ethical terms)",
        tierBadge = FreeAiTierBadge.REQUIRES_KEY_OR_PAID
    ),
    SD_1_5(
        id = "stable-diffusion-v1-5/stable-diffusion-v1-5",
        displayName = "Stable Diffusion v1.5",
        licenseName = "CreativeML Open RAIL-M",
        commercialNote = "Commercial use permitted (ethical terms)",
        tierBadge = FreeAiTierBadge.REQUIRES_KEY_OR_PAID
    )
}

enum class OpenWritingLlmModel(
    val id: String,
    val displayName: String,
    val licenseName: String
) {
    QWEN_2_5_7B("Qwen/Qwen2.5-7B-Instruct", "Qwen 2.5 7B Instruct", "Apache 2.0"),
    MISTRAL_7B("mistralai/Mistral-7B-Instruct-v0.3", "Mistral 7B Instruct", "Apache 2.0")
}

enum class WritingToolMode(val title: String, val placeholderHint: String) {
    CAPTION("Caption Generator", "e.g. Sunset mountain drone reel"),
    HASHTAG("Hashtag Generator", "e.g. Mobile filmmaking & darkroom edits"),
    VIDEO_SCRIPT("Video Script & Story", "e.g. 30-second tutorial on cinematic color grading"),
    POST_IDEAS("Social Media Ideas", "e.g. Travel creator launching weekly edits"),
    IMAGE_PROMPT("Text-to-Image Prompt", "e.g. Ancient royal desert palace at dusk")
}

enum class WritingTone(val label: String) {
    ENGAGING("Engaging"),
    MOTIVATIONAL("Motivational"),
    CINEMATIC("Cinematic"),
    EDUCATIONAL("Educational"),
    MINIMAL("Minimal")
}

enum class FreeAiWorkspaceRoute {
    HUB,
    IMAGE_GEN,
    PHOTO_ENHANCE_RESTORE,
    VIDEO_ASSISTANT,
    WRITING,
    AUDIO_STUDIO,
    MODEL_DIRECTORY
}

sealed interface FreeAiToolDestination {
    data class Workspace(val route: FreeAiWorkspaceRoute, val subMode: String = "") : FreeAiToolDestination
    data class PhotoStudio(val tab: PhotoToolTab) : FreeAiToolDestination
    data class VideoStudio(val tab: VideoToolTab) : FreeAiToolDestination
    data object ShortsStudio : FreeAiToolDestination
}

data class FreeAiToolCardItem(
    val id: String,
    val category: FreeAiCategory,
    val title: String,
    val subtitle: String,
    val providerLabel: String,
    val tierBadge: FreeAiTierBadge,
    val destination: FreeAiToolDestination
)

data class OpenSourceModelEntry(
    val id: String,
    val name: String,
    val modality: String,
    val repoOrEngine: String,
    val licenseName: String,
    val commercialStatus: String,
    val commercialApproved: Boolean,
    val providerName: String,
    val accessTermsNote: String,
    val tierBadge: FreeAiTierBadge,
    val officialUrl: String,
    val workspaceRoute: FreeAiWorkspaceRoute? = null
)

object FreeAiCatalog {

    val toolCards: List<FreeAiToolCardItem> = listOf(
        // 1. Free AI Image Generation
        FreeAiToolCardItem(
            id = "tool_flux_image_gen",
            category = FreeAiCategory.IMAGE_GEN,
            title = "FLUX.1 Schnell Text-to-Image",
            subtitle = "Apache 2.0 fast open-source diffusion (AI Art, Anime, Cartoon, 3D, Cinematic, Realistic).",
            providerLabel = "Hugging Face Router • User HF Token",
            tierBadge = FreeAiTierBadge.REQUIRES_KEY_OR_PAID,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.IMAGE_GEN, OpenImageModel.FLUX_SCHNELL.id)
        ),
        FreeAiToolCardItem(
            id = "tool_sdxl_image_gen",
            category = FreeAiCategory.IMAGE_GEN,
            title = "Stable Diffusion XL & v1.5",
            subtitle = "CreativeML Open RAIL++-M image synthesis with custom negative prompts & style presets.",
            providerLabel = "Hugging Face Router • User HF Token",
            tierBadge = FreeAiTierBadge.REQUIRES_KEY_OR_PAID,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.IMAGE_GEN, OpenImageModel.SDXL_BASE.id)
        ),

        // 2. Free AI Photo Editing
        FreeAiToolCardItem(
            id = "tool_photo_bg_remove_change",
            category = FreeAiCategory.PHOTO_EDIT,
            title = "Background Remover & Changer",
            subtitle = "Instant on-device subject cutout & backdrop replacement with custom photo support.",
            providerLabel = "On-Device Local Processor",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.PhotoStudio(PhotoToolTab.EFFECTS)
        ),
        FreeAiToolCardItem(
            id = "tool_photo_enhance_upscale",
            category = FreeAiCategory.PHOTO_EDIT,
            title = "Photo Enhancer & 2x Upscaler",
            subtitle = "Local clarity sharpening, tonal balance boost, and 2x crisp resolution upscaling.",
            providerLabel = "On-Device DSP Engine",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.PHOTO_ENHANCE_RESTORE, "enhance")
        ),
        FreeAiToolCardItem(
            id = "tool_photo_object_remover",
            category = FreeAiCategory.PHOTO_EDIT,
            title = "Spot & Object Remover",
            subtitle = "Tap-to-heal local spot/object cloning plus auto skin blemish cleanup.",
            providerLabel = "On-Device Healing Engine",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.PhotoStudio(PhotoToolTab.BEAUTY)
        ),
        FreeAiToolCardItem(
            id = "tool_photo_portrait_beauty",
            category = FreeAiCategory.PHOTO_EDIT,
            title = "Portrait Retouch & Beauty",
            subtitle = "10 free on-device portrait tools: skin smooth, teeth, eyes, makeup, hair & reshape.",
            providerLabel = "On-Device Beauty Engine",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.PhotoStudio(PhotoToolTab.BEAUTY)
        ),
        FreeAiToolCardItem(
            id = "tool_photo_old_restore",
            category = FreeAiCategory.PHOTO_EDIT,
            title = "Old Photo Restoration",
            subtitle = "On-device dust/scratch despeckle, faded contrast recovery & color cast balance.",
            providerLabel = "On-Device Restoration DSP",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.PHOTO_ENHANCE_RESTORE, "restore")
        ),
        FreeAiToolCardItem(
            id = "tool_photo_ai_filters",
            category = FreeAiCategory.PHOTO_EDIT,
            title = "Artistic, Anime & LUT Filters",
            subtitle = "Free on-device Anime Cel, Cartoon, Manga Ink, 3D Toon, Historical & Cinema LUTs.",
            providerLabel = "On-Device Stylizer",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.PhotoStudio(PhotoToolTab.EFFECTS)
        ),

        // 3. Free AI Video Tools
        FreeAiToolCardItem(
            id = "tool_video_enhance_fx",
            category = FreeAiCategory.VIDEO,
            title = "Video Enhance, LUTs & Shaders",
            subtitle = "Hardware-accelerated Media3 exposure/contrast grading, 3D LUT cubes & anime shaders.",
            providerLabel = "On-Device Media3 GPU",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.VideoStudio(VideoToolTab.CINEMA)
        ),
        FreeAiToolCardItem(
            id = "tool_video_bg_status",
            category = FreeAiCategory.VIDEO,
            title = "Video Background Removal Guide",
            subtitle = "Honest capability check + safe on-device photo cutout & vignette framing alternatives.",
            providerLabel = "On-Device Alternative Tools",
            tierBadge = FreeAiTierBadge.FREE_WITH_LIMITS,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.VIDEO_ASSISTANT, "bg")
        ),
        FreeAiToolCardItem(
            id = "tool_video_img2vid",
            category = FreeAiCategory.VIDEO,
            title = "Image-to-Video Motion Animator",
            subtitle = "Animate photos into MP4 videos locally via Ken Burns, Smooth Zoom & Beat Pulse motion.",
            providerLabel = "On-Device Media3 Motion",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.ShortsStudio
        ),
        FreeAiToolCardItem(
            id = "tool_video_shorts_templates",
            category = FreeAiCategory.VIDEO,
            title = "Short-Video Creator & Templates",
            subtitle = "8 free 9:16, 1:1 & 16:9 reel template categories with music and MP4 export.",
            providerLabel = "On-Device Shorts Studio",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.ShortsStudio
        ),

        // 4. Free AI Writing Tools
        FreeAiToolCardItem(
            id = "tool_write_captions",
            category = FreeAiCategory.WRITING,
            title = "Caption Generator",
            subtitle = "Generate hooks & social captions offline, or boost with Apache 2.0 HF LLMs.",
            providerLabel = "On-Device + Optional HF LLM",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.WRITING, WritingToolMode.CAPTION.name)
        ),
        FreeAiToolCardItem(
            id = "tool_write_hashtags",
            category = FreeAiCategory.WRITING,
            title = "Hashtag Generator",
            subtitle = "Targeted broad, niche, and format hashtag sets ready to copy for Reels & Shorts.",
            providerLabel = "On-Device Local Engine",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.WRITING, WritingToolMode.HASHTAG.name)
        ),
        FreeAiToolCardItem(
            id = "tool_write_scripts",
            category = FreeAiCategory.WRITING,
            title = "Video Script & Story Generator",
            subtitle = "Structured Hook / Body / CTA video scripts with optional open-source LLM rewrite.",
            providerLabel = "On-Device + Optional HF LLM",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.WRITING, WritingToolMode.VIDEO_SCRIPT.name)
        ),
        FreeAiToolCardItem(
            id = "tool_write_ideas",
            category = FreeAiCategory.WRITING,
            title = "Social Media Post Ideas",
            subtitle = "Actionable content angles tailored to platform, niche, and creator style.",
            providerLabel = "On-Device Local Engine",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.WRITING, WritingToolMode.POST_IDEAS.name)
        ),
        FreeAiToolCardItem(
            id = "tool_write_img_prompts",
            category = FreeAiCategory.WRITING,
            title = "Text-to-Image Prompt Builder",
            subtitle = "Craft detailed diffusion prompts & negative tags and send straight to FLUX / SDXL.",
            providerLabel = "On-Device Prompt Studio",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.WRITING, WritingToolMode.IMAGE_PROMPT.name)
        ),

        // 5. Free AI Audio Tools
        FreeAiToolCardItem(
            id = "tool_audio_tts",
            category = FreeAiCategory.AUDIO,
            title = "Text-to-Speech Voiceover",
            subtitle = "Native Android TextToSpeech playback & WAV voiceover file synthesis on device.",
            providerLabel = "Android Device TTS Engine",
            tierBadge = FreeAiTierBadge.FREE_WITH_LIMITS,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.AUDIO_STUDIO, "tts")
        ),
        FreeAiToolCardItem(
            id = "tool_audio_cleanup",
            category = FreeAiCategory.AUDIO,
            title = "Voice Enhancement & WAV Cleanup",
            subtitle = "On-device high-pass hum filter, adaptive noise gate & peak loudness normalization.",
            providerLabel = "On-Device PCM WAV DSP",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.AUDIO_STUDIO, "cleanup")
        ),
        FreeAiToolCardItem(
            id = "tool_audio_sfx_music",
            category = FreeAiCategory.AUDIO,
            title = "Royalty-Safe Music & Sound FX",
            subtitle = "Locally synthesized ambient music loops & SFX (boom, whoosh, chime, sting) as WAV.",
            providerLabel = "On-Device Synth (CC0 Safe)",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.AUDIO_STUDIO, "sfx")
        ),

        // 6. Open-Source AI Models Directory
        FreeAiToolCardItem(
            id = "tool_model_directory",
            category = FreeAiCategory.MODELS,
            title = "Open-Source Model & License Directory",
            subtitle = "Verified licenses (Apache 2.0, MIT, Open RAIL), commercial rights & provider access terms.",
            providerLabel = "Audited Model Catalog",
            tierBadge = FreeAiTierBadge.FREE,
            destination = FreeAiToolDestination.Workspace(FreeAiWorkspaceRoute.MODEL_DIRECTORY, "")
        )
    )

    val modelDirectory: List<OpenSourceModelEntry> = listOf(
        OpenSourceModelEntry(
            id = "model_flux_schnell",
            name = "FLUX.1 Schnell",
            modality = "Text-to-Image",
            repoOrEngine = "black-forest-labs/FLUX.1-schnell",
            licenseName = "Apache 2.0",
            commercialStatus = "Commercial use allowed",
            commercialApproved = true,
            providerName = "Hugging Face Inference Router",
            accessTermsNote = "Requires your own HF Access Token + inference credits or PRO tier (no unlimited free HF serverless GPU).",
            tierBadge = FreeAiTierBadge.REQUIRES_KEY_OR_PAID,
            officialUrl = "https://huggingface.co/black-forest-labs/FLUX.1-schnell",
            workspaceRoute = FreeAiWorkspaceRoute.IMAGE_GEN
        ),
        OpenSourceModelEntry(
            id = "model_sdxl_1_0",
            name = "Stable Diffusion XL 1.0",
            modality = "Text-to-Image",
            repoOrEngine = "stabilityai/stable-diffusion-xl-base-1.0",
            licenseName = "CreativeML Open RAIL++-M",
            commercialStatus = "Commercial allowed w/ ethical terms",
            commercialApproved = true,
            providerName = "Hugging Face Inference Router",
            accessTermsNote = "Requires your own HF Access Token + inference credits or PRO tier.",
            tierBadge = FreeAiTierBadge.REQUIRES_KEY_OR_PAID,
            officialUrl = "https://huggingface.co/stabilityai/stable-diffusion-xl-base-1.0",
            workspaceRoute = FreeAiWorkspaceRoute.IMAGE_GEN
        ),
        OpenSourceModelEntry(
            id = "model_sd_1_5",
            name = "Stable Diffusion v1.5",
            modality = "Text-to-Image",
            repoOrEngine = "stable-diffusion-v1-5/stable-diffusion-v1-5",
            licenseName = "CreativeML Open RAIL-M",
            commercialStatus = "Commercial allowed w/ ethical terms",
            commercialApproved = true,
            providerName = "Hugging Face Inference Router",
            accessTermsNote = "Requires your own HF Access Token + available provider credits.",
            tierBadge = FreeAiTierBadge.REQUIRES_KEY_OR_PAID,
            officialUrl = "https://huggingface.co/stable-diffusion-v1-5/stable-diffusion-v1-5",
            workspaceRoute = FreeAiWorkspaceRoute.IMAGE_GEN
        ),
        OpenSourceModelEntry(
            id = "model_qwen_25_7b",
            name = "Qwen 2.5 7B Instruct",
            modality = "Writing & Script LLM",
            repoOrEngine = "Qwen/Qwen2.5-7B-Instruct",
            licenseName = "Apache 2.0",
            commercialStatus = "Commercial use allowed",
            commercialApproved = true,
            providerName = "Hugging Face Router (Optional) / Local Fallback",
            accessTermsNote = "Works 100% free via local template engine; optional HF Token upgrades with cloud LLM.",
            tierBadge = FreeAiTierBadge.FREE_WITH_LIMITS,
            officialUrl = "https://huggingface.co/Qwen/Qwen2.5-7B-Instruct",
            workspaceRoute = FreeAiWorkspaceRoute.WRITING
        ),
        OpenSourceModelEntry(
            id = "model_mistral_7b",
            name = "Mistral 7B Instruct v0.3",
            modality = "Writing & Prompt LLM",
            repoOrEngine = "mistralai/Mistral-7B-Instruct-v0.3",
            licenseName = "Apache 2.0",
            commercialStatus = "Commercial use allowed",
            commercialApproved = true,
            providerName = "Hugging Face Router (Optional) / Local Fallback",
            accessTermsNote = "Requires HF Token for cloud calls; built-in local writing tools require no key.",
            tierBadge = FreeAiTierBadge.FREE_WITH_LIMITS,
            officialUrl = "https://huggingface.co/mistralai/Mistral-7B-Instruct-v0.3",
            workspaceRoute = FreeAiWorkspaceRoute.WRITING
        ),
        OpenSourceModelEntry(
            id = "model_android_tts",
            name = "Android On-Device TextToSpeech",
            modality = "Speech Synthesis (TTS)",
            repoOrEngine = "android.speech.tts.TextToSpeech",
            licenseName = "Apache 2.0 (AOSP) / Device Engine",
            commercialStatus = "Free on-device playback & WAV export",
            commercialApproved = true,
            providerName = "Device System TTS",
            accessTermsNote = "Availability depends on voices installed on the user's Android device.",
            tierBadge = FreeAiTierBadge.FREE_WITH_LIMITS,
            officialUrl = "https://developer.android.com/reference/android/speech/tts/TextToSpeech",
            workspaceRoute = FreeAiWorkspaceRoute.AUDIO_STUDIO
        ),
        OpenSourceModelEntry(
            id = "model_proedit_dsp",
            name = "ProEdit Local DSP Suite",
            modality = "Photo Beauty / Enhance / Restore / Audio WAV",
            repoOrEngine = "On-Device Kotlin + Media3 GPU",
            licenseName = "First-Party App DSP",
            commercialStatus = "100% Free & Offline",
            commercialApproved = true,
            providerName = "On-Device Local",
            accessTermsNote = "Zero network calls, zero API keys, zero usage caps.",
            tierBadge = FreeAiTierBadge.FREE,
            officialUrl = "https://developer.android.com/media/media3",
            workspaceRoute = FreeAiWorkspaceRoute.PHOTO_ENHANCE_RESTORE
        ),
        OpenSourceModelEntry(
            id = "model_flux_dev_warning",
            name = "FLUX.1-dev (Reference Notice)",
            modality = "Text-to-Image",
            repoOrEngine = "black-forest-labs/FLUX.1-dev",
            licenseName = "FLUX.1 [dev] Non-Commercial",
            commercialStatus = "Non-Commercial Only — Disabled in app",
            commercialApproved = false,
            providerName = "Not Enabled for Public Commercial Users",
            accessTermsNote = "Excluded from active generators because its license prohibits commercial apps without a BFL license.",
            tierBadge = FreeAiTierBadge.REQUIRES_KEY_OR_PAID,
            officialUrl = "https://huggingface.co/black-forest-labs/FLUX.1-dev",
            workspaceRoute = null
        )
    )
}
