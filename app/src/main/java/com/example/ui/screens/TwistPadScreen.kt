package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.gesture.PointerPoint
import com.example.gesture.TwistGestureState
import com.example.gesture.TwistMath
import com.example.model.HudStyle
import com.example.model.ScreenAngle
import com.example.ui.MainUiState
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusLockedAmber
import com.example.util.HapticHelper
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TwistPadScreen(
    state: MainUiState,
    onCommitAngleToDevice: (ScreenAngle) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var applyToDevice by remember { mutableStateOf(false) }
    var sandboxAngle by remember(state.settings.activeAngle, applyToDevice) {
        mutableStateOf(
            if (state.settings.activeAngle.isLocked) state.settings.activeAngle else ScreenAngle.PORTRAIT_0
        )
    }
    var gestureState by remember {
        mutableStateOf(TwistGestureState(baseAngle = sandboxAngle, candidateAngle = sandboxAngle))
    }

    val displayAngle = if (gestureState.isActive) gestureState.candidateAngle else sandboxAngle
    val animatedAngle by animateFloatAsState(
        targetValue = if (gestureState.isActive) {
            gestureState.baseAngle.cwDegrees + gestureState.cumulativeDeltaDeg
        } else {
            displayAngle.cwDegrees
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = if (gestureState.isActive) Spring.StiffnessHigh else Spring.StiffnessMediumLow
        ),
        label = "sandboxAngle"
    )

    val cdCanvas = stringResource(R.string.cd_twist_canvas)

    fun stepRotate(deltaSteps: Int) {
        val nextDeg = TwistMath.normalizePositive(sandboxAngle.cwDegrees + deltaSteps * 90f)
        val next = ScreenAngle.fromCwDegrees(nextDeg)
        sandboxAngle = next
        gestureState = TwistGestureState(baseAngle = next, candidateAngle = next)
        HapticHelper.performDetentTick(context, state.settings.hapticsEnabled)
        if (applyToDevice) {
            onCommitAngleToDevice(next)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        val isWide = maxWidth >= 700.dp

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TwistCanvasCard(
                    gestureState = gestureState,
                    displayAngle = displayAngle,
                    visualRotationDeg = animatedAngle,
                    hudStyle = state.settings.hudStyle,
                    snapThreshold = state.settings.snapThresholdDegrees,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    cdCanvas = cdCanvas,
                    onUpdateGesture = { next ->
                        if (next.detentTickCount > gestureState.detentTickCount) {
                            HapticHelper.performDetentTick(context, state.settings.hapticsEnabled)
                        }
                        gestureState = next
                    },
                    onStartGesture = { p1, p2 ->
                        HapticHelper.performDetentTick(context, state.settings.hapticsEnabled)
                        gestureState = TwistMath.startGesture(p1, p2, sandboxAngle)
                    },
                    onEndGesture = { chosen ->
                        sandboxAngle = chosen
                        gestureState = TwistGestureState(baseAngle = chosen, candidateAngle = chosen)
                        HapticHelper.performConfirmPulse(context, state.settings.hapticsEnabled)
                        if (applyToDevice) {
                            onCommitAngleToDevice(chosen)
                        }
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxSize()
                )
                TwistReadoutPanel(
                    displayAngle = displayAngle,
                    gestureState = gestureState,
                    snapThreshold = state.settings.snapThresholdDegrees,
                    applyToDevice = applyToDevice,
                    onToggleApplyToDevice = { applyToDevice = it },
                    onStepRotate = ::stepRotate,
                    onResetAuto = {
                        sandboxAngle = ScreenAngle.PORTRAIT_0
                        gestureState = TwistGestureState(
                            baseAngle = ScreenAngle.PORTRAIT_0,
                            candidateAngle = ScreenAngle.PORTRAIT_0
                        )
                        if (applyToDevice) onCommitAngleToDevice(ScreenAngle.AUTO)
                    },
                    modifier = Modifier.weight(0.9f)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = "Twist Pad",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Place two fingers below and twist to test snaps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TwistCanvasCard(
                    gestureState = gestureState,
                    displayAngle = displayAngle,
                    visualRotationDeg = animatedAngle,
                    hudStyle = state.settings.hudStyle,
                    snapThreshold = state.settings.snapThresholdDegrees,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    cdCanvas = cdCanvas,
                    onUpdateGesture = { next ->
                        if (next.detentTickCount > gestureState.detentTickCount) {
                            HapticHelper.performDetentTick(context, state.settings.hapticsEnabled)
                        }
                        gestureState = next
                    },
                    onStartGesture = { p1, p2 ->
                        HapticHelper.performDetentTick(context, state.settings.hapticsEnabled)
                        gestureState = TwistMath.startGesture(p1, p2, sandboxAngle)
                    },
                    onEndGesture = { chosen ->
                        sandboxAngle = chosen
                        gestureState = TwistGestureState(baseAngle = chosen, candidateAngle = chosen)
                        HapticHelper.performConfirmPulse(context, state.settings.hapticsEnabled)
                        if (applyToDevice) {
                            onCommitAngleToDevice(chosen)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                TwistReadoutPanel(
                    displayAngle = displayAngle,
                    gestureState = gestureState,
                    snapThreshold = state.settings.snapThresholdDegrees,
                    applyToDevice = applyToDevice,
                    onToggleApplyToDevice = { applyToDevice = it },
                    onStepRotate = ::stepRotate,
                    onResetAuto = {
                        sandboxAngle = ScreenAngle.PORTRAIT_0
                        gestureState = TwistGestureState(
                            baseAngle = ScreenAngle.PORTRAIT_0,
                            candidateAngle = ScreenAngle.PORTRAIT_0
                        )
                        if (applyToDevice) onCommitAngleToDevice(ScreenAngle.AUTO)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TwistCanvasCard(
    gestureState: TwistGestureState,
    displayAngle: ScreenAngle,
    visualRotationDeg: Float,
    hudStyle: HudStyle,
    snapThreshold: Int,
    hapticsEnabled: Boolean,
    cdCanvas: String,
    onStartGesture: (PointerPoint, PointerPoint) -> Unit,
    onUpdateGesture: (TwistGestureState) -> Unit,
    onEndGesture: (ScreenAngle) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val containerTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)

    var localState by remember { mutableStateOf(gestureState) }
    localState = gestureState

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = surfaceLow),
        border = BorderStroke(
            width = if (gestureState.isActive) 2.dp else 1.dp,
            color = if (gestureState.isActive) primary else outlineVariant
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(MaterialTheme.shapes.large)
                .background(
                    Brush.radialGradient(
                        colors = listOf(containerTint, surfaceLow)
                    )
                )
                .semantics { contentDescription = cdCanvas }
                .testTag("twist_pad_canvas")
                .pointerInput(snapThreshold, hapticsEnabled) {
                    awaitEachGesture {
                        var active = false
                        var trackedId1: Long? = null
                        var trackedId2: Long? = null

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }

                            if (pressed.size >= 2) {
                                if (!active) {
                                    trackedId1 = pressed[0].id.value
                                    trackedId2 = pressed[1].id.value
                                    val p1 = PointerPoint(pressed[0].position.x, pressed[0].position.y)
                                    val p2 = PointerPoint(pressed[1].position.x, pressed[1].position.y)
                                    active = true
                                    onStartGesture(p1, p2)
                                } else {
                                    val c1 = pressed.firstOrNull { it.id.value == trackedId1 } ?: pressed[0]
                                    val c2 = pressed.firstOrNull { it.id.value == trackedId2 } ?: pressed[1]
                                    val updated = TwistMath.updateGesture(
                                        state = localState,
                                        p1 = PointerPoint(c1.position.x, c1.position.y),
                                        p2 = PointerPoint(c2.position.x, c2.position.y),
                                        snapThresholdDegrees = snapThreshold
                                    )
                                    onUpdateGesture(updated)
                                }
                                pressed.forEach { it.consume() }
                            } else if (active && pressed.size < 2) {
                                onEndGesture(localState.candidateAngle)
                                active = false
                                break
                            } else if (pressed.isEmpty()) {
                                break
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = min(size.width, size.height) * 0.36f

                drawCircle(
                    color = outlineVariant,
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )

                if (hudStyle == HudStyle.PROTRACTOR) {
                    for (deg in 0 until 360 step 15) {
                        val isCardinal = deg % 90 == 0
                        val rad = Math.toRadians((deg - 90).toDouble())
                        val outer = radius - 6.dp.toPx()
                        val inner = if (isCardinal) radius - 18.dp.toPx() else radius - 11.dp.toPx()
                        drawLine(
                            color = if (isCardinal) onSurface.copy(alpha = 0.75f) else outlineVariant,
                            start = Offset(
                                cx + (cos(rad) * inner).toFloat(),
                                cy + (sin(rad) * inner).toFloat()
                            ),
                            end = Offset(
                                cx + (cos(rad) * outer).toFloat(),
                                cy + (sin(rad) * outer).toFloat()
                            ),
                            strokeWidth = if (isCardinal) 2.5.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Sweep arc during active twist
                if (gestureState.isActive) {
                    drawArc(
                        color = primary,
                        startAngle = gestureState.baseAngle.cwDegrees - 90f,
                        sweepAngle = gestureState.cumulativeDeltaDeg.coerceIn(-360f, 360f),
                        useCenter = false,
                        topLeft = Offset(cx - radius, cy - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Rotating preview phone silhouette
                rotate(degrees = visualRotationDeg, pivot = Offset(cx, cy)) {
                    val pw = radius * 0.56f
                    val ph = radius * 0.96f
                    val topLeft = Offset(cx - pw / 2f, cy - ph / 2f)
                    drawRoundRect(
                        color = primary.copy(alpha = 0.14f),
                        topLeft = topLeft,
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    )
                    drawRoundRect(
                        color = if (gestureState.isActive) primary else onSurface,
                        topLeft = topLeft,
                        size = Size(pw, ph),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = if (displayAngle.isLocked) StatusLockedAmber else StatusActiveGreen,
                        radius = 4.dp.toPx(),
                        center = Offset(cx, topLeft.y + 10.dp.toPx())
                    )
                }

                // Two-finger caliper line & glowing touch anchors
                val p1 = gestureState.finger1
                val p2 = gestureState.finger2
                if (gestureState.isActive && p1 != null && p2 != null) {
                    drawLine(
                        color = primary,
                        start = Offset(p1.x, p1.y),
                        end = Offset(p2.x, p2.y),
                        strokeWidth = 2.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                        cap = StrokeCap.Round
                    )
                    listOf(p1, p2).forEach { pt ->
                        drawCircle(
                            color = primary.copy(alpha = 0.25f),
                            radius = 28.dp.toPx(),
                            center = Offset(pt.x, pt.y)
                        )
                        drawCircle(
                            color = primary,
                            radius = 20.dp.toPx(),
                            center = Offset(pt.x, pt.y),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 6.dp.toPx(),
                            center = Offset(pt.x, pt.y)
                        )
                    }
                }
            }

            // Subtle floating pill readout
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, outlineVariant),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
            ) {
                val deltaInt = gestureState.cumulativeDeltaDeg.roundToInt()
                val sign = if (deltaInt > 0) "+" else ""
                Text(
                    text = if (gestureState.isActive) {
                        "${sign}${deltaInt}°  →  ${displayAngle.displayLabel}"
                    } else {
                        "${displayAngle.displayLabel} · ${displayAngle.shortLabel}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun TwistReadoutPanel(
    displayAngle: ScreenAngle,
    gestureState: TwistGestureState,
    snapThreshold: Int,
    applyToDevice: Boolean,
    onToggleApplyToDevice: (Boolean) -> Unit,
    onStepRotate: (Int) -> Unit,
    onResetAuto: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricBox(
                    label = "SNAP",
                    value = displayAngle.shortLabel,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "DELTA",
                    value = "${gestureState.cumulativeDeltaDeg.roundToInt()}°",
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "SENS",
                    value = "${snapThreshold}°",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onStepRotate(-1) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("step_rotate_ccw_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("-90°")
                }
                FilledTonalButton(
                    onClick = { onStepRotate(1) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("step_rotate_cw_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+90°")
                }
                FilledTonalButton(
                    onClick = onResetAuto,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reset_sandbox_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset", modifier = Modifier.size(18.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Apply snaps to device",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (applyToDevice) "Live rotation enabled" else "Sandbox only (safe practice)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = applyToDevice,
                    onCheckedChange = onToggleApplyToDevice,
                    modifier = Modifier.testTag("apply_to_device_switch")
                )
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
