package com.hnesslink

import com.hnesslink.ble.CameraAppProfiles
import com.hnesslink.ble.nextZoom
import com.hnesslink.ble.zoomLevel
import com.hnesslink.util.PhoneCamera
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraAppTest {
    private val steps = listOf(3f, 0.6f, 1f, 2f)

    @Test
    fun zoomMovesOneStepAndStopsAtTheEnds() {
        assertEquals(2f, nextZoom(steps, 1f, zoomIn = true)!!, 0f)
        assertEquals(0.6f, nextZoom(steps, 1f, zoomIn = false)!!, 0f)
        assertNull(nextZoom(steps, 3f, zoomIn = true))
        assertNull(nextZoom(steps, 0.6f, zoomIn = false))
    }

    @Test
    fun zoomStartsFromAnInBetweenLevel() {
        assertEquals(3f, nextZoom(steps, 2.4f, zoomIn = true)!!, 0f)
        assertEquals(2f, nextZoom(steps, 2.4f, zoomIn = false)!!, 0f)
    }

    @Test
    fun readsTheLevelFromTheDescription() {
        assertEquals(0.6f, zoomLevel("Zoom 0.6, Button")!!, 0f)
        assertEquals(3f, zoomLevel("Zoom 3, Button")!!, 0f)
        assertNull(zoomLevel("Switch to front camera"))
    }

    @Test
    fun profileIsPickedByInstalledCameraApp() {
        assertEquals("Samsung camera", CameraAppProfiles.find { it == "com.sec.android.app.camera" }?.label)
        assertNull(CameraAppProfiles.find { it == "com.example.camera" })
    }

    @Test
    fun describesWhatThePhoneReports() {
        val s25 = PhoneCamera(hasBack = true, hasFront = true, photoPixels = 4080L * 3060, videoHeight = 2160, videoFps = 30)
        assertEquals("12 MP photos, 4K video at 30 fps", s25.summary())
        assertNull(PhoneCamera(hasBack = false, hasFront = false).summary())
    }
}
