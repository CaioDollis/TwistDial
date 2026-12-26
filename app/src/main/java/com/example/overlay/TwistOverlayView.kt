package com.example.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import com.example.R
import com.example.gesture.PointerPoint
import com.example.gesture.TwistGestureState
import com.example.gesture.TwistMath
import com.example.model.HudStyle
import com.example.model.ScreenAngle
import com.example.util.HapticHelper
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Full-screen translucent gesture capture overlay rendered via TYPE_APPLICATION_OVERLAY.
 * Captures two-finger twist gestures anywhere on top of any app, shows a live precision
 * optical dial, fires haptic detents across 90-degree snaps, and commits on finger lift.
 * Also provides one-tap Auto / Cancel / 0° / 90° / 180° / 270° pills for one-handed use.
 */
@SuppressLint("ViewConstructor")
class TwistOverlayView(
    context: Context,
    private val initialAngle: ScreenAngle,
    private val snapThresholdDegrees: Int,
    private val hapticsEnabled: Boolean,
    private val hudStyle: HudStyle,
    private val onCommitAngle: (ScreenAngle) -> Unit,
    private val onDismiss: () -> Unit
) : View(context) {

    private var gestureState = TwistGestureState(
        baseAngle = if (initialAngle.isLocked) initialAngle else ScreenAngle.PORTRAIT_0,
        candidateAngle = if (initialAngle.isLocked) initialAngle else ScreenAngle.PORTRAIT_0
    )
    private var hadTwoFingerTwist = false
    private var pointerId1 = -1
    private var pointerId2 = -1

    private val density = resources.displayMetrics.density

    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(168, 8, 12, 20)
    }
    private val dialBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(200, 18, 25, 38)
        style = Paint.Style.FILL
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(95, 226, 232, 240)
        strokeWidth = 2f * density
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.rgb(116, 174, 255)
        strokeWidth = 6f * density
    }
    private val caliperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.argb(220, 116, 174, 255)
        strokeWidth = 2.5f * density
        pathEffect = DashPathEffect(floatArrayOf(10f * density, 7f * density), 0f)
    }
    private val fingerOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        color = Color.argb(230, 116, 174, 255)
    }
    private val fingerInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }
    private val phonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f * density
        color = Color.WHITE
    }
    private val phoneFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(50, 116, 174, 255)
    }
    private val chipBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val chipBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(200, 203, 213, 225)
        textAlign = Paint.Align.CENTER
    }

    private val arcRect = RectF()
    private val phoneRect = RectF()
    private val autoBtnRect = RectF()
    private val cancelBtnRect = RectF()
    private val quickAngleRects = mutableMapOf<ScreenAngle, RectF>()

    init {
        contentDescription = context.getString(R.string.cd_twist_canvas)
        isFocusable = true
        isFocusableInTouchMode = true
        requestFocus()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            onDismiss()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h * 0.46f
        val dialRadius = min(w, h) * 0.34f

        // 1. Frosted scrim
        canvas.drawRect(0f, 0f, w, h, scrimPaint)

        // 2. Dial disc & rings
        canvas.drawCircle(cx, cy, dialRadius, dialBgPaint)
        canvas.drawCircle(cx, cy, dialRadius, ringPaint)

        if (hudStyle == HudStyle.PROTRACTOR) {
            for (deg in 0 until 360 step 15) {
                val isCardinal = deg % 90 == 0
                val isMid = deg % 45 == 0
                val rad = Math.toRadians((deg - 90).toDouble())
                val outer = dialRadius - 8f * density
                val inner = when {
                    isCardinal -> dialRadius - 26f * density
                    isMid -> dialRadius - 18f * density
                    else -> dialRadius - 13f * density
                }
                tickPaint.strokeWidth = if (isCardinal) 3f * density else 1.5f * density
                tickPaint.color = if (isCardinal) {
                    Color.argb(230, 255, 255, 255)
                } else {
                    Color.argb(95, 203, 213, 225)
                }
                canvas.drawLine(
                    cx + (cos(rad) * inner).toFloat(),
                    cy + (sin(rad) * inner).toFloat(),
                    cx + (cos(rad) * outer).toFloat(),
                    cy + (sin(rad) * outer).toFloat(),
                    tickPaint
                )
            }
        }

        // 3. Sweep arc showing active twist delta
        val displayAngle = if (gestureState.isActive) gestureState.candidateAngle else initialAngle
        val arcR = dialRadius - 4f * density
        arcRect.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
        if (gestureState.isActive) {
            val startDeg = gestureState.baseAngle.cwDegrees - 90f
            val sweep = gestureState.cumulativeDeltaDeg.coerceIn(-360f, 360f)
            arcPaint.color = Color.rgb(116, 174, 255)
            canvas.drawArc(arcRect, startDeg, sweep, false, arcPaint)
        } else if (displayAngle.isLocked) {
            arcPaint.color = Color.rgb(251, 191, 36)
            canvas.drawArc(arcRect, displayAngle.cwDegrees - 108f, 36f, false, arcPaint)
        }

        // 4. Center rotating phone silhouette
        canvas.save()
        val visualRot = if (gestureState.isActive) {
            gestureState.baseAngle.cwDegrees + gestureState.cumulativeDeltaDeg
        } else {
            displayAngle.cwDegrees
        }
        canvas.rotate(visualRot, cx, cy)
        val pw = dialRadius * 0.42f
        val ph = dialRadius * 0.72f
        phoneRect.set(cx - pw / 2f, cy - ph / 2f, cx + pw / 2f, cy + ph / 2f)
        canvas.drawRoundRect(phoneRect, 12f * density, 12f * density, phoneFillPaint)
        canvas.drawRoundRect(phoneRect, 12f * density, 12f * density, phonePaint)
        // Top camera notch dot to make "top" unmistakable
        canvas.drawCircle(cx, cy - ph / 2f + 10f * density, 3.2f * density, fingerInnerPaint)
        canvas.restore()

        // 5. Two-finger caliper line and nodes
        val p1 = gestureState.finger1
        val p2 = gestureState.finger2
        if (gestureState.isActive && p1 != null && p2 != null) {
            canvas.drawLine(p1.x, p1.y, p2.x, p2.y, caliperPaint)
            canvas.drawCircle(p1.x, p1.y, 26f * density, fingerOuterPaint)
            canvas.drawCircle(p1.x, p1.y, 7f * density, fingerInnerPaint)
            canvas.drawCircle(p2.x, p2.y, 26f * density, fingerOuterPaint)
            canvas.drawCircle(p2.x, p2.y, 7f * density, fingerInnerPaint)
        }

        // 6. Crisp heading readout above dial
        val readoutTop = (cy - dialRadius - 56f * density).coerceAtLeast(48f * density)
        titlePaint.textSize = 26f * density
        canvas.drawText(
            "${displayAngle.displayLabel} · ${displayAngle.shortLabel}",
            cx,
            readoutTop,
            titlePaint
        )
        subtitlePaint.textSize = 14f * density
        val hintText = if (gestureState.isActive) {
            val signedDelta = gestureState.cumulativeDeltaDeg.roundToInt()
            val sign = if (signedDelta > 0) "+" else ""
            "Delta ${sign}${signedDelta}° · release to apply"
        } else {
            "Twist two fingers anywhere · or tap an angle"
        }
        canvas.drawText(hintText, cx, readoutTop + 26f * density, subtitlePaint)

        // 7. Quick one-hand angle pills below dial
        val rowY = (cy + dialRadius + 28f * density).coerceAtMost(h - 150f * density)
        val chipW = min((w - 56f * density) / 4f, 82f * density)
        val chipH = 44f * density
        val gap = 8f * density
        val totalW = chipW * 4f + gap * 3f
        var startX = cx - totalW / 2f

        quickAngleRects.clear()
        ScreenAngle.lockedAngles.forEach { angle ->
            val rect = RectF(startX, rowY, startX + chipW, rowY + chipH)
            quickAngleRects[angle] = rect
            val selected = angle == displayAngle
            chipBgPaint.color = if (selected) Color.rgb(11, 102, 255) else Color.argb(200, 30, 41, 59)
            chipBorderPaint.color = if (selected) Color.rgb(116, 174, 255) else Color.argb(120, 148, 163, 184)
            canvas.drawRoundRect(rect, 14f * density, 14f * density, chipBgPaint)
            canvas.drawRoundRect(rect, 14f * density, 14f * density, chipBorderPaint)
            titlePaint.textSize = 14f * density
            canvas.drawText(angle.shortLabel, rect.centerX(), rect.centerY() + 5f * density, titlePaint)
            startX += chipW + gap
        }

        // 8. Auto-Rotate & Cancel buttons at bottom
        val actionY = (rowY + chipH + 16f * density).coerceAtMost(h - 84f * density)
        val btnW = 124f * density
        val btnH = 44f * density
        val btnGap = 14f * density
        autoBtnRect.set(cx - btnW - btnGap / 2f, actionY, cx - btnGap / 2f, actionY + btnH)
        cancelBtnRect.set(cx + btnGap / 2f, actionY, cx + btnW + btnGap / 2f, actionY + btnH)

        chipBgPaint.color = if (!initialAngle.isLocked) Color.rgb(16, 185, 129) else Color.argb(215, 22, 101, 52)
        chipBorderPaint.color = Color.argb(180, 110, 231, 183)
        canvas.drawRoundRect(autoBtnRect, 22f * density, 22f * density, chipBgPaint)
        canvas.drawRoundRect(autoBtnRect, 22f * density, 22f * density, chipBorderPaint)
        titlePaint.textSize = 13f * density
        canvas.drawText("Auto-Rotate", autoBtnRect.centerX(), autoBtnRect.centerY() + 4.5f * density, titlePaint)

        chipBgPaint.color = Color.argb(200, 30, 41, 59)
        chipBorderPaint.color = Color.argb(140, 148, 163, 184)
        canvas.drawRoundRect(cancelBtnRect, 22f * density, 22f * density, chipBgPaint)
        canvas.drawRoundRect(cancelBtnRect, 22f * density, 22f * density, chipBorderPaint)
        canvas.drawText("Cancel", cancelBtnRect.centerX(), cancelBtnRect.centerY() + 4.5f * density, titlePaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                hadTwoFingerTwist = false
                pointerId1 = event.getPointerId(0)
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                if (event.pointerCount >= 2 && !gestureState.isActive) {
                    pointerId1 = event.getPointerId(0)
                    pointerId2 = event.getPointerId(1)
                    val p1 = PointerPoint(event.getX(0), event.getY(0))
                    val p2 = PointerPoint(event.getX(1), event.getY(1))
                    gestureState = TwistMath.startGesture(p1, p2, initialAngle)
                    hadTwoFingerTwist = true
                    HapticHelper.performDetentTick(context, hapticsEnabled)
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (gestureState.isActive && event.pointerCount >= 2) {
                    val idx1 = event.findPointerIndex(pointerId1).takeIf { it >= 0 } ?: 0
                    val idx2 = event.findPointerIndex(pointerId2).takeIf { it >= 0 } ?: 1
                    val p1 = PointerPoint(event.getX(idx1), event.getY(idx1))
                    val p2 = PointerPoint(event.getX(idx2), event.getY(idx2))
                    val prevTick = gestureState.detentTickCount
                    gestureState = TwistMath.updateGesture(
                        state = gestureState,
                        p1 = p1,
                        p2 = p2,
                        snapThresholdDegrees = snapThresholdDegrees
                    )
                    if (gestureState.detentTickCount > prevTick) {
                        HapticHelper.performDetentTick(context, hapticsEnabled)
                    }
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (gestureState.isActive && event.pointerCount <= 2) {
                    val chosen = gestureState.candidateAngle
                    HapticHelper.performConfirmPulse(context, hapticsEnabled)
                    gestureState = gestureState.copy(isActive = false)
                    onCommitAngle(chosen)
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (!hadTwoFingerTwist) {
                    val x = event.x
                    val y = event.y
                    if (autoBtnRect.contains(x, y)) {
                        HapticHelper.performConfirmPulse(context, hapticsEnabled)
                        onCommitAngle(ScreenAngle.AUTO)
                        return true
                    }
                    if (cancelBtnRect.contains(x, y)) {
                        onDismiss()
                        return true
                    }
                    quickAngleRects.forEach { (angle, rect) ->
                        if (rect.contains(x, y)) {
                            HapticHelper.performConfirmPulse(context, hapticsEnabled)
                            onCommitAngle(angle)
                            return true
                        }
                    }
                    // Tapping outside dismisses cleanly
                    performClick()
                    onDismiss()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                onDismiss()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
