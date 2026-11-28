package com.panandafog.launcher

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceTiltTest {
    @Test
    fun smallForwardAndBackwardTiltsRegisterWhileThePhoneIsUpright() {
        val baseline = screenTiltAngles(0f, -1f, 0f)
        val angle = radians(8)
        val forward = tiltRelativeTo(screenTiltAngles(0f, -cos(angle), sin(angle)), baseline)
        val backward = tiltRelativeTo(screenTiltAngles(0f, -cos(angle), -sin(angle)), baseline)

        assertEquals(0f, forward.x, 0.001f)
        assertTrue(forward.y in 0.18f..0.25f)
        assertEquals(-forward.y, backward.y, 0.001f)
    }

    @Test
    fun smallSidewaysTiltsRegisterWhileThePhoneIsUpright() {
        val baseline = screenTiltAngles(0f, -1f, 0f)
        val angle = radians(8)
        val tilted = tiltRelativeTo(screenTiltAngles(sin(angle), -cos(angle), 0f), baseline)

        assertTrue(tilted.x in 0.18f..0.25f)
        assertEquals(0f, tilted.y, 0.001f)
    }

    @Test
    fun pitchWrapsSmoothlyAcrossTheBackOfTheDevice() {
        val angle = radians(179)
        val baseline = screenTiltAngles(0f, sin(angle), cos(angle))
        val tilted = tiltRelativeTo(screenTiltAngles(0f, -sin(angle), cos(angle)), baseline)

        assertTrue(tilted.y in 0.02f..0.04f)
    }

    @Test
    fun calibrationCentersOnTheSettledGripAfterAnInitialMovement() {
        val calibration = TiltCalibration()
        val settled = Offset(radians(16), radians(-20))
        calibration.update(Offset.Zero, 0L)
        for (sample in 1..13) {
            assertEquals(Offset.Zero, calibration.update(settled, sample * 20_000_000L))
        }

        assertTrue(calibration.update(settled, 300_000_000L).getDistance() < 0.001f)
    }

    @Test
    fun responseBuildsGraduallyAndRecentersWhenTheNewGripIsHeld() {
        val calibration = TiltCalibration()
        calibration.update(Offset.Zero, 0L)
        calibration.update(Offset.Zero, 300_000_000L)
        val tilted = Offset(radians(25), 0f)

        val initialResponse = calibration.update(tilted, 320_000_000L)
        assertTrue(initialResponse.x in 0.40f..0.55f)

        var response = initialResponse
        for (sample in 1..1_000) {
            response = calibration.update(tilted, 320_000_000L + sample * 20_000_000L)
        }
        assertTrue(response.x < 0.05f)
    }

    private fun radians(degrees: Int): Float = (degrees * PI / 180).toFloat()
}
