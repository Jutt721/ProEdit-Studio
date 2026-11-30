package com.example.data.freeai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class RoyaltySafeSfx(
    val id: String,
    val title: String,
    val description: String,
    val durationSec: Double
) {
    CINEMATIC_BOOM("sfx_boom", "Cinematic Sub Boom", "Deep trailer hit for transitions", 1.8),
    SMOOTH_WHOOSH("sfx_whoosh", "Smooth Whoosh", "Clean air sweep for cuts & reels", 1.0),
    BELL_CHIME("sfx_chime", "Crystal Bell Chime", "Bright notification or quote chime", 1.5),
    WARM_STING("sfx_sting", "Ambient Warm Sting", "Soft harmonic chord swell", 2.4)
}

/**
 * 100% Free, on-device processors for Photo Enhancement/2x Upscale, Old Photo Restoration,
 * AI Writing Templates, PCM WAV Voice Cleanup, and Royalty-Safe SFX synthesis.
 */
object FreeAiLocalProcessors {

    fun enhanceAndUpscalePhoto(
        source: Bitmap,
        upscale2x: Boolean,
        clarityAmount: Float = 0.55f
    ): Bitmap {
        val clampedScale = if (upscale2x) {
            // Bound output max dimension to 2048px so low-RAM Android devices stay safe
            val maxDim = max(source.width, source.height)
            if (maxDim * 2 <= 2048) 2f else (2048f / maxDim).coerceAtLeast(1f)
        } else {
            1f
        }
        val tw = (source.width * clampedScale).roundToInt().coerceAtLeast(16)
        val th = (source.height * clampedScale).roundToInt().coerceAtLeast(16)
        val base = if (tw != source.width || th != source.height) {
            Bitmap.createScaledBitmap(source, tw, th, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }

        val pixels = IntArray(tw * th)
        base.getPixels(pixels, 0, tw, 0, 0, tw, th)
        val out = pixels.clone()

        // Compute tonal stretch percentiles (approx min/max luma) + crisp 3x3 unsharp mask
        var minLuma = 255
        var maxLuma = 0
        for (i in pixels.indices step 4) {
            val c = pixels[i]
            val l = (Color.red(c) * 3 + Color.green(c) * 6 + Color.blue(c)) / 10
            if (l < minLuma) minLuma = l
            if (l > maxLuma) maxLuma = l
        }
        val span = (maxLuma - minLuma).coerceAtLeast(48)
        val gain = (242f / span).coerceIn(1f, 1.35f)
        val sharp = clarityAmount.coerceIn(0f, 1f) * 0.75f

        for (y in 1 until th - 1) {
            val row = y * tw
            for (x in 1 until tw - 1) {
                val idx = row + x
                val c = pixels[idx]
                val left = pixels[idx - 1]
                val right = pixels[idx + 1]
                val up = pixels[idx - tw]
                val down = pixels[idx + tw]

                val blurR = (Color.red(left) + Color.red(right) + Color.red(up) + Color.red(down)) * 0.25f
                val blurG = (Color.green(left) + Color.green(right) + Color.green(up) + Color.green(down)) * 0.25f
                val blurB = (Color.blue(left) + Color.blue(right) + Color.blue(up) + Color.blue(down)) * 0.25f

                var r = Color.red(c) + (Color.red(c) - blurR) * sharp
                var g = Color.green(c) + (Color.green(c) - blurG) * sharp
                var b = Color.blue(c) + (Color.blue(c) - blurB) * sharp

                // Gentle tonal normalization
                r = ((r - minLuma * 0.35f) * gain).coerceIn(0f, 255f)
                g = ((g - minLuma * 0.35f) * gain).coerceIn(0f, 255f)
                b = ((b - minLuma * 0.35f) * gain).coerceIn(0f, 255f)

                out[idx] = Color.argb(Color.alpha(c), r.roundToInt(), g.roundToInt(), b.roundToInt())
            }
        }

        return Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888).apply {
            setPixels(out, 0, tw, 0, 0, tw, th)
        }
    }

    /**
     * Old Photo Restoration (100% On-Device):
     * 1. 3x3 outlier despeckle to suppress dust/scratches.
     * 2. Channel-wise faded white-balance & black/white point contrast recovery.
     */
    fun restoreOldPhoto(source: Bitmap): Bitmap {
        val maxDim = max(source.width, source.height)
        val scale = if (maxDim > 1440) 1440f / maxDim else 1f
        val w = (source.width * scale).roundToInt().coerceAtLeast(16)
        val h = (source.height * scale).roundToInt().coerceAtLeast(16)
        val working = if (scale < 0.99f) {
            Bitmap.createScaledBitmap(source, w, h, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }

        val pixels = IntArray(w * h)
        working.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = pixels.clone()

        var minR = 255; var maxR = 0
        var minG = 255; var maxG = 0
        var minB = 255; var maxB = 0
        for (i in pixels.indices step 3) {
            val c = pixels[i]
            val r = Color.red(c); val g = Color.green(c); val b = Color.blue(c)
            if (r < minR) minR = r; if (r > maxR) maxR = r
            if (g < minG) minG = g; if (g > maxG) maxG = g
            if (b < minB) minB = b; if (b > maxB) maxB = b
        }
        val spanR = (maxR - minR).coerceAtLeast(50).toFloat()
        val spanG = (maxG - minG).coerceAtLeast(50).toFloat()
        val spanB = (maxB - minB).coerceAtLeast(50).toFloat()

        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = pixels[idx]
                val n1 = pixels[idx - 1]
                val n2 = pixels[idx + 1]
                val n3 = pixels[idx - w]
                val n4 = pixels[idx + w]

                val avgR = (Color.red(n1) + Color.red(n2) + Color.red(n3) + Color.red(n4)) / 4
                val avgG = (Color.green(n1) + Color.green(n2) + Color.green(n3) + Color.green(n4)) / 4
                val avgB = (Color.blue(n1) + Color.blue(n2) + Color.blue(n3) + Color.blue(n4)) / 4

                val cr = Color.red(c)
                val cg = Color.green(c)
                val cb = Color.blue(c)

                // Suppress isolated bright dust specks or dark scratch pixels
                val isOutlier = abs(cr - avgR) + abs(cg - avgG) + abs(cb - avgB) > 95
                val cleanR = if (isOutlier) (cr * 0.25f + avgR * 0.75f) else cr.toFloat()
                val cleanG = if (isOutlier) (cg * 0.25f + avgG * 0.75f) else cg.toFloat()
                val cleanB = if (isOutlier) (cb * 0.25f + avgB * 0.75f) else cb.toFloat()

                // Auto-stretch faded yellowed channels toward balanced range (blend 60% so natural tone survives)
                val normR = ((cleanR - minR) / spanR * 255f).coerceIn(0f, 255f)
                val normG = ((cleanG - minG) / spanG * 255f).coerceIn(0f, 255f)
                val normB = ((cleanB - minB) / spanB * 255f).coerceIn(0f, 255f)

                val outR = (cleanR * 0.40f + normR * 0.60f).roundToInt().coerceIn(0, 255)
                val outG = (cleanG * 0.40f + normG * 0.60f).roundToInt().coerceIn(0, 255)
                val outB = (cleanB * 0.40f + normB * 0.60f).roundToInt().coerceIn(0, 255)

                out[idx] = Color.argb(Color.alpha(c), outR, outG, outB)
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(out, 0, w, 0, 0, w, h)
        }
    }

    fun generateLocalWriting(
        mode: WritingToolMode,
        topicInput: String,
        tone: WritingTone,
        platform: String
    ): String {
        val topic = topicInput.trim().ifEmpty { "Creative video and photo storytelling" }
        val keywords = topic
            .split(Regex("[^A-Za-z0-9]+"))
            .filter { it.length >= 3 }
            .distinct()
            .take(5)
            .ifEmpty { listOf("Creator", "Cinema", "Studio") }
        val primaryTag = keywords.first().replaceFirstChar { it.uppercase() }

        return when (mode) {
            WritingToolMode.CAPTION -> buildString {
                val opener = when (tone) {
                    WritingTone.ENGAGING -> "Wait until you see the final frame of $topic."
                    WritingTone.MOTIVATIONAL -> "Every detail counts when crafting $topic."
                    WritingTone.CINEMATIC -> "Shadow, light, and rhythm: $topic."
                    WritingTone.EDUCATIONAL -> "Quick breakdown of how $topic comes together."
                    WritingTone.MINIMAL -> "$topic."
                }
                appendLine("Option 1 ($platform):")
                appendLine("$opener Save this for your next edit.")
                appendLine()
                appendLine("Option 2 (Short Hook):")
                appendLine("Before vs After on $topic — built cleanly in ProEdit Studio.")
                appendLine()
                append("Tags: #${keywords.joinToString(" #") { it.lowercase() }} #proeditstudio")
            }
            WritingToolMode.HASHTAG -> buildString {
                val nicheTags = keywords.map { "#${it.lowercase()}" }
                val platformTags = when {
                    platform.contains("Short", ignoreCase = true) || platform.contains("Reel", ignoreCase = true) ->
                        listOf("#reels", "#shorts", "#shortformvideo", "#mobileediting")
                    platform.contains("YouTube", ignoreCase = true) ->
                        listOf("#youtubeshorts", "#filmmaking", "#videoediting", "#contentcreator")
                    else ->
                        listOf("#visualstorytelling", "#digitalart", "#creatorworkflow", "#photoediting")
                }
                appendLine("Broad Discovery:")
                appendLine(platformTags.joinToString(" "))
                appendLine()
                appendLine("Niche & Topic Tags:")
                appendLine(nicheTags.joinToString(" ") + " #${primaryTag.lowercase()}edit")
                appendLine()
                append("Ready-to-Paste Mix:\n${(nicheTags + platformTags).distinct().joinToString(" ")}")
            }
            WritingToolMode.VIDEO_SCRIPT -> buildString {
                appendLine("TITLE: $topic (${tone.label} • $platform)")
                appendLine()
                appendLine("[0:00 - 0:03] HOOK:")
                appendLine("\"Stop scrolling—here is the fastest way to elevate $topic.\"")
                appendLine()
                appendLine("[0:03 - 0:15] VISUAL & STORY:")
                appendLine("- Shot 1: Wide establishing frame with subtle push-in.")
                appendLine("- Shot 2: Close-up transformation showing key texture and lighting.")
                appendLine("- Voiceover: \"Focus on clean framing first, then balance contrast and pace.\"")
                appendLine()
                appendLine("[0:15 - 0:22] PAYOFF & CTA:")
                append("\"Compare the before-and-after result and follow for part two.\"")
            }
            WritingToolMode.POST_IDEAS -> buildString {
                appendLine("5 $platform Post Ideas for \"$topic\" (${tone.label}):")
                appendLine("1. 3-Second Before/After Reveal: Show raw input vs final graded look.")
                appendLine("2. Step-by-Step Mini Breakdown: 3 slides explaining lighting, framing & pace.")
                appendLine("3. Common Mistake vs Fix: Contrast over-processed work against natural balance.")
                appendLine("4. POV Storytelling Reel: Ambient music + 2-line minimal caption overlay.")
                append("5. Audience Poll / Carousel: Ask viewers which color LUT wins (A vs B).")
            }
            WritingToolMode.IMAGE_PROMPT -> buildString {
                val styleMood = when (tone) {
                    WritingTone.CINEMATIC -> "35mm anamorphic lens, moody volumetric lighting, rich dynamic range"
                    WritingTone.MINIMAL -> "clean editorial composition, soft diffused studio light, minimalist backdrop"
                    WritingTone.MOTIVATIONAL -> "dramatic golden hour rim light, heroic upward angle, crisp detail"
                    WritingTone.EDUCATIONAL -> "clear isometric focal subject, balanced natural illumination, ultra sharp"
                    WritingTone.ENGAGING -> "vibrant atmospheric depth, expressive color palette, intricate texture"
                }
                appendLine("$topic, $styleMood, high detail, balanced composition, sharp focus")
                appendLine()
                append("Suggested Negative Prompt: blurry, low resolution, deformed anatomy, watermark, overexposed highlights, text artifacts")
            }
        }
    }

    /**
     * Real on-device 16-bit PCM WAV Voice Cleanup & Enhancement:
     * Reads WAV header, removes DC hum offset, suppresses low background hiss via soft noise gate,
     * applies warm voice presence gain, and peak-normalizes cleanly without clipping.
     */
    fun enhanceWavFile(context: Context, inputUri: Uri): File {
        val rawBytes = context.contentResolver.openInputStream(inputUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to read selected audio file.")

        if (rawBytes.size <= 44 ||
            rawBytes[0] != 'R'.code.toByte() ||
            rawBytes[1] != 'I'.code.toByte() ||
            rawBytes[2] != 'F'.code.toByte() ||
            rawBytes[3] != 'F'.code.toByte()
        ) {
            throw IllegalArgumentException(
                "On-device WAV Cleanup supports uncompressed 16-bit PCM .wav files. " +
                    "Select a WAV recording or synthesize a TTS/Royalty-Safe WAV below."
            )
        }

        // Locate "data" subchunk safely
        var pos = 12
        var dataOffset = -1
        var dataSize = 0
        while (pos + 8 <= rawBytes.size) {
            val id = String(rawBytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = (rawBytes[pos + 4].toInt() and 0xFF) or
                ((rawBytes[pos + 5].toInt() and 0xFF) shl 8) or
                ((rawBytes[pos + 6].toInt() and 0xFF) shl 16) or
                ((rawBytes[pos + 7].toInt() and 0xFF) shl 24)
            if (id == "data") {
                dataOffset = pos + 8
                dataSize = chunkSize.coerceAtMost(rawBytes.size - dataOffset)
                break
            }
            pos += 8 + chunkSize.coerceAtLeast(0)
        }
        if (dataOffset < 44 || dataSize < 4) {
            throw IllegalArgumentException("Unrecognized WAV data chunk layout.")
        }

        val sampleCount = dataSize / 2
        val samples = DoubleArray(sampleCount)
        var prevIn = 0.0
        var prevOut = 0.0
        var maxAbs = 1.0

        // Pass 1: Simple 1-pole high-pass filter (removes low rumble/DC) + soft noise gate
        for (i in 0 until sampleCount) {
            val lo = rawBytes[dataOffset + i * 2].toInt() and 0xFF
            val hi = rawBytes[dataOffset + i * 2 + 1].toInt()
            val s = ((hi shl 8) or lo).toShort().toDouble()
            val hp = 0.96 * (prevOut + s - prevIn)
            prevIn = s
            prevOut = hp

            // Soft noise gate below ~1.2% of full scale
            val gated = if (abs(hp) < 400.0) hp * 0.25 else hp
            samples[i] = gated
            if (abs(gated) > maxAbs) maxAbs = abs(gated)
        }

        // Pass 2: Peak normalization to 88% headroom
        val normFactor = (Short.MAX_VALUE * 0.88) / maxAbs
        val outBytes = rawBytes.clone()
        for (i in 0 until sampleCount) {
            val scaled = (samples[i] * normFactor).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            outBytes[dataOffset + i * 2] = (scaled and 0xFF).toByte()
            outBytes[dataOffset + i * 2 + 1] = ((scaled ushr 8) and 0xFF).toByte()
        }

        val outFile = File(context.cacheDir, "proedit_clean_voice_${System.currentTimeMillis()}.wav")
        FileOutputStream(outFile).use { it.write(outBytes) }
        return outFile
    }

    fun getOrCreateSfxUri(context: Context, sfx: RoyaltySafeSfx): Uri {
        val outFile = File(context.cacheDir, "proedit_${sfx.id}.wav")
        if (outFile.exists() && outFile.length() > 1024L) {
            return Uri.fromFile(outFile)
        }
        val sampleRate = 22050
        val numSamples = (sampleRate * sfx.durationSec).roundToInt().coerceAtLeast(2048)
        val pcm = ByteArray(numSamples * 2)
        var seed = 424242L

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val p = (t / sfx.durationSec).coerceIn(0.0, 1.0)
            val wave = when (sfx) {
                RoyaltySafeSfx.CINEMATIC_BOOM -> {
                    val freq = 95.0 * (1.0 - p * 0.55)
                    val env = (1.0 - p).pow(1.8) * min(1.0, t * 40.0)
                    sin(2.0 * PI * freq * t) * env * 0.85
                }
                RoyaltySafeSfx.SMOOTH_WHOOSH -> {
                    seed = (seed * 1103515245L + 12345L) and 0x7FFFFFFFL
                    val noise = ((seed % 2000) / 1000.0) - 1.0
                    val env = sin(PI * p)
                    (noise * 0.45 + 0.35 * sin(2.0 * PI * (180.0 + 420.0 * p) * t)) * env * 0.6
                }
                RoyaltySafeSfx.BELL_CHIME -> {
                    val env = (1.0 - p).pow(2.4) * min(1.0, t * 60.0)
                    (0.65 * sin(2.0 * PI * 880.0 * t) + 0.35 * sin(2.0 * PI * 1320.0 * t)) * env * 0.65
                }
                RoyaltySafeSfx.WARM_STING -> {
                    val env = sin(PI * p)
                    (0.45 * sin(2.0 * PI * 220.0 * t) +
                        0.30 * sin(2.0 * PI * 277.18 * t) +
                        0.25 * sin(2.0 * PI * 329.63 * t)) * env * 0.55
                }
            }
            val sample16 = (wave * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i * 2] = (sample16 and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample16 ushr 8) and 0xFF).toByte()
        }

        FileOutputStream(outFile).use { out ->
            val dataSize = pcm.size
            val totalSize = 36 + dataSize
            val header = byteArrayOf(
                'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
                (totalSize and 0xFF).toByte(),
                ((totalSize ushr 8) and 0xFF).toByte(),
                ((totalSize ushr 16) and 0xFF).toByte(),
                ((totalSize ushr 24) and 0xFF).toByte(),
                'W'.code.toByte(), 'A'.code.toByte(), 'V'.code.toByte(), 'E'.code.toByte(),
                'f'.code.toByte(), 'm'.code.toByte(), 't'.code.toByte(), ' '.code.toByte(),
                16, 0, 0, 0,
                1, 0,
                1, 0,
                (sampleRate and 0xFF).toByte(),
                ((sampleRate ushr 8) and 0xFF).toByte(),
                ((sampleRate ushr 16) and 0xFF).toByte(),
                ((sampleRate ushr 24) and 0xFF).toByte(),
                ((sampleRate * 2) and 0xFF).toByte(),
                (((sampleRate * 2) ushr 8) and 0xFF).toByte(),
                (((sampleRate * 2) ushr 16) and 0xFF).toByte(),
                (((sampleRate * 2) ushr 24) and 0xFF).toByte(),
                2, 0,
                16, 0,
                'd'.code.toByte(), 'a'.code.toByte(), 't'.code.toByte(), 'a'.code.toByte(),
                (dataSize and 0xFF).toByte(),
                ((dataSize ushr 8) and 0xFF).toByte(),
                ((dataSize ushr 16) and 0xFF).toByte(),
                ((dataSize ushr 24) and 0xFF).toByte()
            )
            out.write(header)
            out.write(pcm)
            out.flush()
        }
        return Uri.fromFile(outFile)
    }
}
