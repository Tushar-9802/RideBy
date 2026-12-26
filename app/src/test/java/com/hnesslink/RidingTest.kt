package com.hnesslink

import com.hnesslink.ui.AppScreen
import com.hnesslink.ui.TurnType
import com.hnesslink.ui.splitDistance
import com.hnesslink.ui.splitStreet
import com.hnesslink.ui.turnFor
import org.junit.Assert.assertEquals
import org.junit.Test

class RidingTest {

    @Test
    fun onlyMusicAndCameraWaitForADoublePress() {
        val waiting = AppScreen.entries.filter { it.waitsForDoublePress(recording = false) }
        assertEquals(listOf(AppScreen.MUSIC, AppScreen.CAMERA), waiting)
    }

    @Test
    fun cameraZoomsAtOnceWhileRecording() {
        assertEquals(listOf(AppScreen.MUSIC), AppScreen.entries.filter { it.waitsForDoublePress(recording = true) })
    }

    @Test
    fun streetIsSplitFromTheInstruction() {
        assertEquals("Turn right onto" to "Ring Road", splitStreet("Turn right onto Ring Road"))
        assertEquals("Take the 2nd exit onto" to "NH 9", splitStreet("Take the 2nd exit onto NH 9"))
        assertEquals("" to "MG Road", splitStreet("MG Road"))
        assertEquals("" to "Turn left", splitStreet("Turn left"))
    }

    @Test
    fun streetNameDoesNotChangeTheArrow() {
        assertEquals(TurnType.RIGHT, turnFor("Turn right onto Cleft Road"))
        assertEquals(TurnType.LEFT, turnFor("Turn left onto Bright Street"))
        assertEquals(TurnType.STRAIGHT, turnFor("Continue onto Wright Road"))
        assertEquals(TurnType.LEFT, turnFor("Turn left"))
    }

    @Test
    fun distanceIsSplitIntoNumberAndUnit() {
        assertEquals("350" to "m", splitDistance("350 m"))
        assertEquals("1.2" to "km", splitDistance("1.2km"))
        assertEquals("" to "", splitDistance(""))
    }
}
