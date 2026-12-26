package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ScreenAngle
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusLockedAmber
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OrientationDialHero(
    angle: ScreenAngle,
    isServiceActive: Boolean,
    modifier: Modifier = Modifier,
    dialSize: Dp = 188.dp
) {
    val targetRotation = angle.cwDegrees
    val animatedRotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dialRotation"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = when {
        !isServiceActive -> MaterialTheme.colorScheme.outline
        angle.isLocked -> StatusLockedAmber
        else -> StatusActiveGreen
    }
    val surfaceRing = MaterialTheme.colorScheme.surfaceContainerHighest
    val tickInactive = MaterialTheme.colorScheme.outlineVariant
    val tickActive = MaterialTheme.colorScheme.onSurfaceVariant
    val deviceFill = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val deviceStroke = MaterialTheme.colorScheme.onSurface
    val notchColor = MaterialTheme.colorScheme.primary
    val cdText = stringResource(R.string.cd_orientation_dial, angle.displayLabel)

    Box(
        modifier = modifier
            .size(dialSize)
            .semantics { contentDescription = cdText },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = (minOf(w, h) / 2f) - 6.dp.toPx()

            // Subtle radial atmosphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isServiceActive) 0.16f else 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = radius * 1.15f
                ),
                radius = radius * 1.15f,
                center = Offset(cx, cy)
            )

            // Outer hairline track
            drawCircle(
                color = surfaceRing,
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )

            // Protractor ticks every 15°, bold on 90° cardinals
            for (deg in 0 until 360 step 15) {
                val isCardinal = deg % 90 == 0
                val isMid = deg % 45 == 0
                val rad = Math.toRadians((deg - 90).toDouble())
                val outerR = radius - 6.dp.toPx()
                val innerR = when {
                    isCardinal -> radius - 16.dp.toPx()
                    isMid -> radius - 11.dp.toPx()
                    else -> radius - 9.dp.toPx()
                }
                drawLine(
                    color = if (isCardinal) tickActive else tickInactive,
                    start = Offset(
                        cx + (cos(rad) * innerR).toFloat(),
                        cy + (sin(rad) * innerR).toFloat()
                    ),
                    end = Offset(
                        cx + (cos(rad) * outerR).toFloat(),
                        cy + (sin(rad) * outerR).toFloat()
                    ),
                    strokeWidth = if (isCardinal) 2.5.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Active status arc around cardinal direction
            if (isServiceActive) {
                val startDeg = if (angle.isLocked) animatedRotation - 106f else -90f
                val sweepDeg = if (angle.isLocked) 32f else 360f
                drawArc(
                    color = accentColor,
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(cx - radius, cy - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(
                        width = if (angle.isLocked) 4.dp.toPx() else 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                )
            }

            // Rotating device silhouette
            rotate(degrees = animatedRotation, pivot = Offset(cx, cy)) {
                val phoneW = radius * 0.60f
                val phoneH = radius * 1.02f
                val topLeft = Offset(cx - phoneW / 2f, cy - phoneH / 2f)
                drawRoundRect(
                    color = deviceFill,
                    topLeft = topLeft,
                    size = Size(phoneW, phoneH),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
                drawRoundRect(
                    color = deviceStroke,
                    topLeft = topLeft,
                    size = Size(phoneW, phoneH),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                    style = Stroke(width = 2.4.dp.toPx())
                )
                // Top camera dot indicates upright edge unmistakably
                drawCircle(
                    color = if (isServiceActive) accentColor else notchColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(cx, topLeft.y + 10.dp.toPx())
                )
                // Subtle home indicator bar at bottom
                drawLine(
                    color = deviceStroke.copy(alpha = 0.5f),
                    start = Offset(cx - phoneW * 0.22f, topLeft.y + phoneH - 9.dp.toPx()),
                    end = Offset(cx + phoneW * 0.22f, topLeft.y + phoneH - 9.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = angle.shortLabel,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (angle.isLocked) "LOCKED" else "SENSOR",
                style = MaterialTheme.typography.labelSmall,
                color = if (isServiceActive) accentColor else primaryColor
            )
        }
    }
}
