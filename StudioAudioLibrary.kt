package com.example.data.media

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

enum class BuiltInMusicTrack(
    val id: String,
    val title: String,
    val mood: String,
    val rootFreqHz: Double,
    val tempoBpm: Int
) {
    NONE("none", "No Built-In Track", "Original audio only", 0.0, 0),
    CINEMATIC_PULSE("cinematic_pulse", "Obsidian Horizon", "Cinematic Ambient", 196.0, 84),
    ISLAMIC_SERENE("islamic_serene", "Serene Nasheed Pad", "Peaceful Reflection", 220.0, 72),
    EPIC_ROYAL("epic_royal", "Royal Dynasty", "Historical & Warrior", 146.83, 96),
    UPBEAT_SHORTS("upbeat_shorts", "Violet Beat", "Trending Shorts", 261.63, 120),
    WARM_TRAVEL("warm_travel", "Golden Breeze", "Travel & Slideshow", 246.94, 100)
}

/**
 * Generates clean, royalty-free 16-bit PCM WAV backing audio files directly in cacheDir
 * for Shorts & Reels and Video Editor background mixing—zero external API keys or downloads.
 */
object StudioAudioLibrary {

    fun getOrCreateTrackUri(context: Context, track: BuiltInMusicTrack, durationSec: Int = 15): Uri? {
        if (track == BuiltInMusicTrack.NONE) return null
        val outFile = File(context.cacheDir, "proedit_bgm_${track.id}_${durationSec}s.wav")
        if (outFile.exists() && outFile.length() > 1024L) {
            return Uri.fromFile(outFile)
        }
        writeSynthWav(outFile, track, durationSec)
        return Uri.fromFile(outFile)
    }

    private fun writeSynthWav(file: File, track: BuiltInMusicTrack, durationSec: Int) {
        val sampleRate = 22050
        val numSamples = sampleRate * durationSec.coerceIn(3, 45)
        val pcm = ByteArray(numSamples * 2)
        val beatDurationSec = 60.0 / track.tempoBpm.coerceAtLeast(60)
        val f1 = track.rootFreqHz
        val f2 = f1 * 1.5     // perfect fifth
        val f3 = f1 * 1.25    // warm third

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val beatPos = (t % beatDurationSec) / beatDurationSec
            val env = sin(PI * (t / durationSec.toDouble()).coerceIn(0.0, 1.0))
            val pulse = if (track == BuiltInMusicTrack.UPBEAT_SHORTS || track == BuiltInMusicTrack.EPIC_ROYAL) {
                0.55 + 0.45 * (1.0 - beatPos)
            } else {
                0.78 + 0.22 * sin(2.0 * PI * t / (beatDurationSec * 2.0))
            }
            val wave = (
                0.48 * sin(2.0 * PI * f1 * t) +
                    0.30 * sin(2.0 * PI * f2 * t) +
                    0.22 * sin(2.0 * PI * f3 * t)
                ) * env * pulse * 0.38

            val sample16 = (wave * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i * 2] = (sample16 and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample16 ushr 8) and 0xFF).toByte()
        }

        FileOutputStream(file).use { out ->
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
                16, 0, 0, 0, // PCM chunk size
                1, 0,        // PCM format
                1, 0,        // Mono
                (sampleRate and 0xFF).toByte(),
                ((sampleRate ushr 8) and 0xFF).toByte(),
                ((sampleRate ushr 16) and 0xFF).toByte(),
                ((sampleRate ushr 24) and 0xFF).toByte(),
                ((sampleRate * 2) and 0xFF).toByte(),
                (((sampleRate * 2) ushr 8) and 0xFF).toByte(),
                (((sampleRate * 2) ushr 16) and 0xFF).toByte(),
                (((sampleRate * 2) ushr 24) and 0xFF).toByte(),
                2, 0,        // Block align
                16, 0,       // Bits per sample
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
    }
}
