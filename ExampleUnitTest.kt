package com.example

import com.example.data.media.OverlayPosition
import com.example.data.media.PhotoAdjustments
import com.example.data.media.PhotoAspectPreset
import com.example.data.media.PhotoExportFormat
import com.example.data.media.VideoAspectPreset
import com.example.data.media.VideoEditConfig
import com.example.data.media.VideoExportResolution
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatFileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `photo adjustments tracks edit state accurately`() {
        val defaultAdjustments = PhotoAdjustments()
        assertFalse(defaultAdjustments.hasAnyChanges)
        assertFalse(defaultAdjustments.hasColorChanges)

        val edited = defaultAdjustments.copy(
            brightness = 20f,
            aspectPreset = PhotoAspectPreset.PORTRAIT_4_5,
            blurEnabled = true
        )
        assertTrue(edited.hasColorChanges)
        assertTrue(edited.hasAnyChanges)

        val cropOnly = defaultAdjustments.copy(rotationDegrees = 90)
        assertFalse(cropOnly.hasColorChanges)
        assertTrue(cropOnly.hasAnyChanges)
    }

    @Test
    fun `video edit config defaults and presets are valid`() {
        val config = VideoEditConfig()
        assertEquals(VideoAspectPreset.ORIGINAL, config.aspectPreset)
        assertEquals(VideoExportResolution.FHD_1080P, config.resolution)
        assertEquals(720, VideoExportResolution.HD_720P.heightPx)
        assertEquals(1080, VideoExportResolution.FHD_1080P.heightPx)
        assertEquals(OverlayPosition.BOTTOM, config.overlayPosition)
        assertEquals(PhotoExportFormat.JPEG.mimeType, "image/jpeg")
        assertEquals(PhotoExportFormat.PNG.mimeType, "image/png")
    }

    @Test
    fun `formatters output readable durations and sizes`() {
        assertEquals("00:00.0", formatDurationMs(0L))
        assertEquals("01:05.5", formatDurationMs(65_500L))
        assertEquals("512 KB", formatFileSize(512 * 1024L))
        assertEquals("2.00 MB", formatFileSize(2 * 1024 * 1024L))
    }
}
