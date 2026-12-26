package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.gesture.TwistMath
import com.example.model.PlacementPreset
import com.example.model.TriggerStyle
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusLockedAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SafePlacementMap(
    xFraction: Float,
    yFraction: Float,
    triggerStyle: TriggerStyle,
    respectEdgeSafeZone: Boolean,
    onPositionChange: (Float, Float) -> Unit,
    onPresetSelected: (PlacementPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    var localX by remember(xFraction) { mutableFloatStateOf(xFraction) }
    var localY by remember(yFraction) { mutableFloatStateOf(yFraction) }

    val inConflict = triggerStyle != TriggerStyle.NONE && TwistMath.isInEdgeConflictZone(localX)
    val primaryColor = MaterialTheme.colorScheme.primary
    val safeBg = MaterialTheme.colorScheme.surfaceContainerLow
    val borderColor = MaterialTheme.colorScheme.outline
    val dangerZoneColor = StatusLockedAmber.copy(alpha = 0.16f)
    val dangerStrokeColor = StatusLockedAmber.copy(alpha = 0.55f)
    val cdMap = stringResource(R.string.cd_safe_placement_map)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (inConflict) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (inConflict) StatusLockedAmber else StatusActiveGreen,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = when {
                    triggerStyle == TriggerStyle.NONE -> "No floating trigger active"
                    inConflict && triggerStyle == TriggerStyle.EDGE_TAB -> "On edge · uses small gesture exclusion"
                    inConflict -> "Near back-swipe / Edge Panel zone"
                    else -> "Clear of back-swipe & Edge Panel zones"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (inConflict) StatusLockedAmber else StatusActiveGreen
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Miniature interactive phone preview
            Box(
                modifier = Modifier
                    .width(116.dp)
                    .height(196.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(safeBg)
                    .border(2.dp, borderColor, RoundedCornerShape(18.dp))
                    .semantics { contentDescription = cdMap }
                    .testTag("safe_placement_map")
                    .pointerInput(respectEdgeSafeZone, triggerStyle) {
                        detectTapGestures { offset ->
                            val rawX = (offset.x / size.width).coerceIn(0.04f, 0.96f)
                            val rawY = (offset.y / size.height).coerceIn(0.08f, 0.92f)
                            val finalX = if (respectEdgeSafeZone && triggerStyle == TriggerStyle.FLOATING_PUCK) {
                                TwistMath.clampToEdgeSafeZone(rawX)
                            } else rawX
                            localX = finalX
                            localY = rawY
                            onPositionChange(finalX, rawY)
                        }
                    }
                    .pointerInput(respectEdgeSafeZone, triggerStyle) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val rawX = (change.position.x / size.width).coerceIn(0.04f, 0.96f)
                            val rawY = (change.position.y / size.height).coerceIn(0.08f, 0.92f)
                            val finalX = if (respectEdgeSafeZone && triggerStyle == TriggerStyle.FLOATING_PUCK) {
                                TwistMath.clampToEdgeSafeZone(rawX)
                            } else rawX
                            localX = finalX
                            localY = rawY
                            onPositionChange(finalX, rawY)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val zoneW = size.width * TwistMath.EDGE_SAFE_MARGIN_FRACTION
                    // Left & Right edge back-swipe / Edge Panel hazard zones
                    drawRect(
                        color = dangerZoneColor,
                        topLeft = Offset(0f, size.height * 0.14f),
                        size = Size(zoneW, size.height * 0.72f)
                    )
                    drawRect(
                        color = dangerZoneColor,
                        topLeft = Offset(size.width - zoneW, size.height * 0.14f),
                        size = Size(zoneW, size.height * 0.72f)
                    )
                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    drawLine(
                        color = dangerStrokeColor,
                        start = Offset(zoneW, size.height * 0.14f),
                        end = Offset(zoneW, size.height * 0.86f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                    drawLine(
                        color = dangerStrokeColor,
                        start = Offset(size.width - zoneW, size.height * 0.14f),
                        end = Offset(size.width - zoneW, size.height * 0.86f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )

                    // Simulated Edge Panel bar on right side for clarity
                    drawRoundRect(
                        color = dangerStrokeColor,
                        topLeft = Offset(size.width - 4.dp.toPx(), size.height * 0.30f),
                        size = Size(3.dp.toPx(), size.height * 0.22f),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )

                    // Safe puck marker
                    val px = localX * size.width
                    val py = localY * size.height
                    if (triggerStyle != TriggerStyle.NONE) {
                        val puckColor = if (inConflict) StatusLockedAmber else primaryColor
                        drawCircle(
                            color = puckColor.copy(alpha = 0.24f),
                            radius = 15.dp.toPx(),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = puckColor,
                            radius = 9.dp.toPx(),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 9.dp.toPx(),
                            center = Offset(px, py),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tap or drag inside the screen preview to park your trigger.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(StatusLockedAmber.copy(alpha = 0.45f), CircleShape)
                    )
                    Text(
                        text = "Back-swipe & Edge Panel zone",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PlacementPreset.entries.forEach { preset ->
                        val isSelected = kotlin.math.abs(localX - preset.xFraction) < 0.06f &&
                            kotlin.math.abs(localY - preset.yFraction) < 0.06f
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                localX = preset.xFraction
                                localY = preset.yFraction
                                onPresetSelected(preset)
                            },
                            label = {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.testTag("preset_${preset.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}
