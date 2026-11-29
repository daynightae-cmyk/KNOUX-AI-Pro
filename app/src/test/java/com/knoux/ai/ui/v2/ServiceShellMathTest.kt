package com.knoux.ai.ui.v2

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceShellMathTest {

    @Test
    fun headerHeight_isTheCompactDeckAt360dp() {
        // PHOENIX direction (29 Nov): the service deck is compact by design —
        // identity → K orb → title → tagline → ribbon — instead of the retired
        // ~288dp royal stage. On a 360dp phone the deck is ~198dp and the real
        // work of the service keeps about three quarters of the window.
        val height = serviceHeaderHeight(maxWidth = 360.dp, compact = false)
        assertTrue("360dp deck must stay in the 180..210dp lane, was $height", height in 180.dp..210.dp)
        assertTrue("360dp deck must leave the results screen, was $height", 800.dp - height >= 560.dp)
    }

    @Test
    fun headerHeight_keepsResultsReachableAt320dp() {
        val height = serviceHeaderHeight(maxWidth = 320.dp, compact = false)
        assertTrue("320dp deck clamps to the 180dp minimum, was $height", height >= 180.dp)
        assertTrue("320dp window keeps a usable list", 640.dp - height >= 400.dp)
    }

    @Test
    fun headerHeight_scalesUpOnWidePhones() {
        val height = serviceHeaderHeight(maxWidth = 412.dp, compact = false)
        assertTrue("412dp deck must be capped at 210dp, was $height", height in 200.dp..210.dp)
        assertTrue("412dp deck must never exceed 210dp, was $height", height <= 210.dp)
    }

    @Test
    fun headerHeight_givesTheActionLaneItsOwnRoom() {
        // A service that owns an action orb needs a taller deck than one that
        // has no control to host, so the orb never pushes the title lane out.
        val withAction = serviceHeaderHeight(maxWidth = 360.dp, compact = false, hasAction = true)
        val withoutAction = serviceHeaderHeight(maxWidth = 360.dp, compact = false, hasAction = false)
        assertTrue(
            "the action deck must be taller, was $withAction vs $withoutAction",
            withAction > withoutAction,
        )
        assertTrue(
            "the action deck must stay in the 200..230dp lane, was $withAction",
            withAction in 200.dp..230.dp,
        )
    }

    @Test
    fun headerHeight_usesAShorterLandscapeLane() {
        assertEquals(130.dp, serviceHeaderHeight(maxWidth = 720.dp, compact = true))
        assertTrue(
            "landscape header is shorter than portrait",
            serviceHeaderHeight(maxWidth = 720.dp, compact = true) <
                serviceHeaderHeight(maxWidth = 360.dp, compact = false),
        )
    }

    @Test
    fun stag_scalesWithStageAndStaysInsideTheWidth() {
        // The deck draws the mascot as a QUIET watermark, so the stag scales
        // with the (smaller) deck while still staying inside it and off the
        // title lane. It no longer owns a poster-scale backdrop.
        val header = serviceHeaderHeight(maxWidth = 360.dp, compact = false)
        val stag = serviceStagSize(headerHeight = header, maxWidth = 360.dp)
        assertTrue("stag must scale with the deck, was $stag", stag >= header * .60f)
        assertTrue("stag must not exceed the stage, was $stag", stag <= header)
        assertTrue("stag keeps the title lane open, was $stag", stag <= 360.dp * .65f)
    }

    @Test
    fun titleSize_keepsLongServiceNamesReadableOnTheStage() {
        assertTrue(serviceTitleSize(12) >= 27f)
        assertTrue(serviceTitleSize(24) in 22f..25f)
        assertTrue(serviceTitleSize(40) <= 21f)
        assertTrue(compactServiceTitleSize(40) < serviceTitleSize(40))
    }

    @Test
    fun sonarAngle_rotatesForward() {
        val angle = sonarNextAngle(current = 0f, deltaMs = 1000f, degreesPerMs = .075f)
        assertEquals(75f, angle, 0.001f)
    }

    @Test
    fun sonarAngle_wrapsAtFullTurn() {
        val angle = sonarNextAngle(current = 350f, deltaMs = 1000f, degreesPerMs = .075f)
        assertEquals(65f, angle, 0.001f)
    }

    @Test
    fun sonarAngle_ignoresInvalidFrameDeltas() {
        assertEquals(42f, sonarNextAngle(42f, 0f, .075f), 0.001f)
        assertEquals(42f, sonarNextAngle(42f, Float.NaN, .075f), 0.001f)
        assertEquals(42f, sonarNextAngle(42f, -20f, .075f), 0.001f)
    }

    @Test
    fun blipLightsOnlyWhileSweepIsNearIt() {
        val lit = sonarBlipAlpha(blipAngle = 34f, sweepAngle = 40f, active = true)
        val idle = sonarBlipAlpha(blipAngle = 34f, sweepAngle = 200f, active = true)
        val stopped = sonarBlipAlpha(blipAngle = 34f, sweepAngle = 40f, active = false)
        assertTrue("blip must light when the sweep is close", lit > .8f)
        assertTrue("blip must dim when the sweep is far", idle < .2f)
        assertEquals(.16f, stopped, 0.001f)
    }

    @Test
    fun blipHandlesSweepWrappingPastZero() {
        val justAfterWrap = sonarBlipAlpha(blipAngle = 350f, sweepAngle = 6f, active = true)
        assertTrue("blip at 350 must light just after the sweep wraps", justAfterWrap > .2f)
    }

    @Test
    fun completedStagesReflectsRealState() {
        assertEquals(0, DeepScanUiState.Idle().completedStages())
        assertEquals(3, DeepScanUiState.Cancelled(3, DeviceFacts()).completedStages())
        assertEquals(
            6,
            DeepScanUiState.Completed(DeviceFacts(), completedAt = 1L).completedStages(),
        )
        assertEquals(
            2,
            DeepScanUiState.Running(2, DeepScanStage.PRIVACY, DeviceFacts()).completedStages(),
        )
    }
}
