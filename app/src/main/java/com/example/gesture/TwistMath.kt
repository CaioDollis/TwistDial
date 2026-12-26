package com.example.gesture

import com.example.model.ScreenAngle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.round

data class PointerPoint(val x: Float, val y: Float)

data class TwistGestureState(
    val isActive: Boolean = false,
    val finger1: PointerPoint? = null,
    val finger2: PointerPoint? = null,
    val baseAngle: ScreenAngle = ScreenAngle.PORTRAIT_0,
    val lastRawAngleDeg: Float = 0f,
    val cumulativeDeltaDeg: Float = 0f,
    val candidateAngle: ScreenAngle = ScreenAngle.PORTRAIT_0,
    val detentTickCount: Int = 0
)

/**
 * Pure two-finger vector rotation tracker with shortest-arc unwrapping
 * and configurable detent threshold + hysteresis to prevent jitter.
 */
object TwistMath {

    private const val HYSTERESIS_DEG = 6f
    const val EDGE_SAFE_MARGIN_FRACTION = 0.14f

    fun angleDegrees(p1: PointerPoint, p2: PointerPoint): Float {
        val rad = atan2((p2.y - p1.y).toDouble(), (p2.x - p1.x).toDouble())
        return (rad * 180.0 / PI).toFloat()
    }

    /** Normalizes any degree delta into (-180, 180]. */
    fun shortestArcDelta(fromDeg: Float, toDeg: Float): Float {
        var delta = (toDeg - fromDeg) % 360f
        if (delta > 180f) delta -= 360f
        if (delta <= -180f) delta += 360f
        return delta
    }

    fun normalizePositive(degrees: Float): Float {
        return ((degrees % 360f) + 360f) % 360f
    }

    fun startGesture(
        p1: PointerPoint,
        p2: PointerPoint,
        currentAngle: ScreenAngle
    ): TwistGestureState {
        val resolvedBase = if (currentAngle.isLocked) currentAngle else ScreenAngle.PORTRAIT_0
        return TwistGestureState(
            isActive = true,
            finger1 = p1,
            finger2 = p2,
            baseAngle = resolvedBase,
            lastRawAngleDeg = angleDegrees(p1, p2),
            cumulativeDeltaDeg = 0f,
            candidateAngle = resolvedBase,
            detentTickCount = 0
        )
    }

    fun updateGesture(
        state: TwistGestureState,
        p1: PointerPoint,
        p2: PointerPoint,
        snapThresholdDegrees: Int
    ): TwistGestureState {
        val rawNow = angleDegrees(p1, p2)
        if (!state.isActive) {
            return startGesture(p1, p2, state.baseAngle)
        }
        val step = shortestArcDelta(state.lastRawAngleDeg, rawNow)
        val totalDelta = state.cumulativeDeltaDeg + step

        val threshold = snapThresholdDegrees.coerceIn(15, 60).toFloat()
        val effectiveBase = state.baseAngle.cwDegrees
        val targetCw = effectiveBase + totalDelta

        // Determine candidate snap with threshold & hysteresis relative to current candidate.
        val nextCandidate = resolveCandidateAngle(
            baseAngle = state.baseAngle,
            currentCandidate = state.candidateAngle,
            cumulativeDelta = totalDelta,
            thresholdDeg = threshold
        )

        val tickIncrement = if (nextCandidate != state.candidateAngle) 1 else 0
        return state.copy(
            finger1 = p1,
            finger2 = p2,
            lastRawAngleDeg = rawNow,
            cumulativeDeltaDeg = totalDelta,
            candidateAngle = nextCandidate,
            detentTickCount = state.detentTickCount + tickIncrement
        ).also {
            // Keep targetCw readable in debug if needed
            normalizePositive(targetCw)
        }
    }

    private fun resolveCandidateAngle(
        baseAngle: ScreenAngle,
        currentCandidate: ScreenAngle,
        cumulativeDelta: Float,
        thresholdDeg: Float
    ): ScreenAngle {
        // Compute signed quarter-turns from base using thresholded dead zone.
        val currentSteps = round(
            shortestArcDelta(baseAngle.cwDegrees, currentCandidate.cwDegrees) / 90f
        ).toInt()

        val rawQuarters = cumulativeDelta / 90f
        val baseSteps = if (cumulativeDelta >= 0f) {
            val whole = cumulativeDelta.toInt() / 90
            val remainder = cumulativeDelta - (whole * 90f)
            if (remainder >= thresholdDeg) whole + 1 else whole
        } else {
            val absDelta = abs(cumulativeDelta)
            val whole = absDelta.toInt() / 90
            val remainder = absDelta - (whole * 90f)
            if (remainder >= thresholdDeg) -(whole + 1) else -whole
        }

        // Apply slight hysteresis against flickering back over a boundary.
        val candidateSteps = if (baseSteps == currentSteps) {
            currentSteps
        } else {
            val direction = if (baseSteps > currentSteps) 1f else -1f
            val boundaryDeg = if (direction > 0f) {
                currentSteps * 90f + thresholdDeg
            } else {
                currentSteps * 90f - (90f - thresholdDeg)
            }
            val passedWithHysteresis = if (direction > 0f) {
                cumulativeDelta >= boundaryDeg + HYSTERESIS_DEG || rawQuarters > currentSteps + 0.85f
            } else {
                cumulativeDelta <= (currentSteps * 90f - thresholdDeg) - HYSTERESIS_DEG || rawQuarters < currentSteps - 0.85f
            }
            if (passedWithHysteresis || abs(cumulativeDelta - currentSteps * 90f) > 90f) {
                baseSteps
            } else {
                currentSteps
            }
        }

        val targetDegrees = normalizePositive(baseAngle.cwDegrees + candidateSteps * 90f)
        return ScreenAngle.fromCwDegrees(targetDegrees)
    }

    /** Returns true when an X fraction overlaps Android's typical edge back-swipe / Edge Panel strip. */
    fun isInEdgeConflictZone(xFraction: Float): Boolean {
        return xFraction < EDGE_SAFE_MARGIN_FRACTION || xFraction > (1f - EDGE_SAFE_MARGIN_FRACTION)
    }

    /** Clamps X fraction gently inside the conflict-free inner screen zone. */
    fun clampToEdgeSafeZone(xFraction: Float): Float {
        return xFraction.coerceIn(EDGE_SAFE_MARGIN_FRACTION, 1f - EDGE_SAFE_MARGIN_FRACTION)
    }
}
