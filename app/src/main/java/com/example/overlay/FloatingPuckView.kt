package com.example.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.example.R
import com.example.model.ScreenAngle
import com.example.model.TriggerStyle
import kotlin.math.hypot
import kotlin.math.min

/**
 * Draggable, auto-dimming floating trigger view supporting:
 * - FLOATING_PUCK: free-floating inset circular bubble (avoids Edge Panels & swipe-back)
 * - CORNER_SPOT: minimal translucent dot for quiet corners
 * - EDGE_TAB: compact vertical side tab with gesture exclusion bounds
 */
@SuppressLint("ViewConstructor")
class FloatingPuckView(
    context: Context,
    private val onTap: () -> Unit,
    private val onLongPress: () -> Unit,
    private val onDragMove: (dx: Float, dy: Float) -> Unit,
    private val onDragEnd: () -> Unit
) : View(context) {

    var triggerStyle: TriggerStyle = TriggerStyle.FLOATING_PUCK
        set(value) {
            field = value
            updateGestureExclusion()
            invalidate()
        }

    var activeAngle: ScreenAngle = ScreenAngle.AUTO
        set(value) {
            field = value
            invalidate()
        }

    var idleOpacity: Float = 0.62f
        set(value) {
            field = value.coerceIn(0.20f, 1.0f)
            if (!isPressedOrDragging) {
                animate().alpha(field).setDuration(180L).start()
            }
        }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val arcRect = RectF()
    private val tabRect = RectF()

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val longPressTimeout = 550L
    private val dimDelayMs = 2200L
    private val handler = Handler(Looper.getMainLooper())

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var isDragging = false
    private var isPressedOrDragging = false
    private var longPressTriggered = false

    private val longPressRunnable = Runnable {
        if (!isDragging && isPressedOrDragging) {
            longPressTriggered = true
            onLongPress()
        }
    }

    private val dimRunnable = Runnable {
        if (!isPressedOrDragging) {
            animate().alpha(idleOpacity).setDuration(260L).start()
        }
    }

    init {
        contentDescription = context.getString(R.string.cd_twist_puck)
        isClickable = true
        alpha = idleOpacity
    }

    fun flashAwake() {
        handler.removeCallbacks(dimRunnable)
        animate().alpha(1f).setDuration(120L).start()
        handler.postDelayed(dimRunnable, dimDelayMs)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateGestureExclusion()
    }

    private fun updateGestureExclusion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects = if (triggerStyle == TriggerStyle.EDGE_TAB && width > 0 && height > 0) {
                listOf(Rect(0, 0, width, height))
            } else {
                emptyList()
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val density = resources.displayMetrics.density
        val isLocked = activeAngle.isLocked

        val accentColor = if (isLocked) Color.rgb(245, 158, 11) else Color.rgb(11, 102, 255)
        val surfaceColor = Color.argb(232, 16, 22, 32)

        when (triggerStyle) {
            TriggerStyle.FLOATING_PUCK -> {
                val radius = min(w, h) * 0.44f
                bgPaint.color = surfaceColor
                canvas.drawCircle(cx, cy, radius, bgPaint)

                borderPaint.color = if (isLocked) Color.argb(220, 251, 191, 36) else Color.argb(200, 116, 174, 255)
                borderPaint.strokeWidth = 2f * density
                canvas.drawCircle(cx, cy, radius - density, borderPaint)

                // Crisp two-finger rotation arc motif
                val arcR = radius * 0.56f
                arcRect.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
                glyphPaint.strokeWidth = 2.4f * density
                glyphPaint.color = Color.WHITE
                canvas.drawArc(arcRect, -135f, 110f, false, glyphPaint)
                canvas.drawArc(arcRect, 45f, 110f, false, glyphPaint)

                // Two pivot dots hinting two-finger twist
                dotPaint.color = accentColor
                val dotR = 3.6f * density
                canvas.drawCircle(cx - arcR * 0.7f, cy - arcR * 0.7f, dotR, dotPaint)
                canvas.drawCircle(cx + arcR * 0.7f, cy + arcR * 0.7f, dotR, dotPaint)

                // Center mini indicator dot
                dotPaint.color = Color.argb(220, 255, 255, 255)
                canvas.drawCircle(cx, cy, 2.5f * density, dotPaint)
            }

            TriggerStyle.CORNER_SPOT -> {
                val radius = min(w, h) * 0.30f
                bgPaint.color = Color.argb(180, 16, 22, 32)
                canvas.drawCircle(cx, cy, radius, bgPaint)
                borderPaint.color = if (isLocked) Color.rgb(251, 191, 36) else Color.rgb(116, 174, 255)
                borderPaint.strokeWidth = 2f * density
                canvas.drawCircle(cx, cy, radius, borderPaint)
                dotPaint.color = accentColor
                canvas.drawCircle(cx, cy, radius * 0.42f, dotPaint)
            }

            TriggerStyle.EDGE_TAB -> {
                val tabW = w * 0.65f
                val tabH = h * 0.88f
                tabRect.set(
                    cx - tabW / 2f,
                    cy - tabH / 2f,
                    cx + tabW / 2f,
                    cy + tabH / 2f
                )
                bgPaint.color = surfaceColor
                canvas.drawRoundRect(tabRect, tabW / 2f, tabW / 2f, bgPaint)
                borderPaint.color = accentColor
                borderPaint.strokeWidth = 1.6f * density
                canvas.drawRoundRect(tabRect, tabW / 2f, tabW / 2f, borderPaint)

                dotPaint.color = Color.WHITE
                val r = 2.4f * density
                canvas.drawCircle(cx, cy - 8f * density, r, dotPaint)
                canvas.drawCircle(cx, cy + 8f * density, r, dotPaint)
            }

            TriggerStyle.NONE -> Unit
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isPressedOrDragging = true
                isDragging = false
                longPressTriggered = false
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                handler.removeCallbacks(dimRunnable)
                handler.removeCallbacks(longPressRunnable)
                animate().alpha(1f).scaleX(1.06f).scaleY(1.06f).setDuration(100L).start()
                handler.postDelayed(longPressRunnable, longPressTimeout)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val totalMove = hypot(event.rawX - downRawX, event.rawY - downRawY)
                if (!isDragging && totalMove > touchSlop) {
                    isDragging = true
                    handler.removeCallbacks(longPressRunnable)
                }
                if (isDragging) {
                    val dx = event.rawX - lastRawX
                    val dy = event.rawY - lastRawY
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    onDragMove(dx, dy)
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                isPressedOrDragging = false
                animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                handler.postDelayed(dimRunnable, dimDelayMs)
                if (isDragging) {
                    onDragEnd()
                } else if (!longPressTriggered) {
                    performClick()
                    onTap()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                isPressedOrDragging = false
                animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                handler.postDelayed(dimRunnable, dimDelayMs)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        super.onDetachedFromWindow()
    }
}
