package com.example

import com.example.gesture.PointerPoint
import com.example.gesture.TwistMath
import com.example.model.ScreenAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TwistMathTest {

    @Test
    fun shortestArcDelta_wrapsAcross180Seam() {
        assertEquals(20f, TwistMath.shortestArcDelta(170f, -170f), 0.01f)
        assertEquals(-20f, TwistMath.shortestArcDelta(-170f, 170f), 0.01f)
        assertEquals(90f, TwistMath.shortestArcDelta(-45f, 45f), 0.01f)
    }

    @Test
    fun clockwiseTwist_snapsToLandscape90WhenPastThresholdAndHysteresis() {
        // Horizontal two-finger start (0 deg)
        val start = TwistMath.startGesture(
            p1 = PointerPoint(100f, 500f),
            p2 = PointerPoint(500f, 500f),
            currentAngle = ScreenAngle.PORTRAIT_0
        )

        // Small jitter (15 deg) stays at Portrait 0
        val small = TwistMath.updateGesture(
            state = start,
            p1 = PointerPoint(100f, 446f),
            p2 = PointerPoint(500f, 554f),
            snapThresholdDegrees = 30
        )
        assertEquals(ScreenAngle.PORTRAIT_0, small.candidateAngle)

        // Strong CW twist (~45 deg) snaps to Landscape 90
        val snap = TwistMath.updateGesture(
            state = small,
            p1 = PointerPoint(150f, 350f),
            p2 = PointerPoint(450f, 650f),
            snapThresholdDegrees = 30
        )
        assertEquals(ScreenAngle.LANDSCAPE_90, snap.candidateAngle)
        assertEquals(1, snap.detentTickCount)
    }

    @Test
    fun counterClockwiseTwist_snapsToLandscape270() {
        val start = TwistMath.startGesture(
            p1 = PointerPoint(100f, 500f),
            p2 = PointerPoint(500f, 500f),
            currentAngle = ScreenAngle.PORTRAIT_0
        )
        val ccw = TwistMath.updateGesture(
            state = start,
            p1 = PointerPoint(150f, 650f),
            p2 = PointerPoint(450f, 350f),
            snapThresholdDegrees = 30
        )
        assertEquals(ScreenAngle.LANDSCAPE_270, ccw.candidateAngle)
    }

    @Test
    fun edgeSafeZone_detectsAndClampsConflicts() {
        assertTrue(TwistMath.isInEdgeConflictZone(0.05f))
        assertTrue(TwistMath.isInEdgeConflictZone(0.95f))
        assertFalse(TwistMath.isInEdgeConflictZone(0.80f))
        assertFalse(TwistMath.isInEdgeConflictZone(0.20f))

        assertEquals(TwistMath.EDGE_SAFE_MARGIN_FRACTION, TwistMath.clampToEdgeSafeZone(0.01f), 0.001f)
        assertEquals(1f - TwistMath.EDGE_SAFE_MARGIN_FRACTION, TwistMath.clampToEdgeSafeZone(0.99f), 0.001f)
    }
}
