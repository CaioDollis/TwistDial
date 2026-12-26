package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.HudStyle
import com.example.model.PlacementPreset
import com.example.model.ThemeMode
import com.example.model.TriggerStyle
import com.example.ui.MainUiState
import com.example.ui.components.SafePlacementMap
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: MainUiState,
    onTriggerStyleChange: (TriggerStyle) -> Unit,
    onPuckPositionChange: (Float, Float) -> Unit,
    onPresetSelected: (PlacementPreset) -> Unit,
    onPuckSizeChange: (Int) -> Unit,
    onPuckOpacityChange: (Float) -> Unit,
    onRespectSafeZoneChange: (Boolean) -> Unit,
    onSnapThresholdChange: (Int) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onHudStyleChange: (HudStyle) -> Unit,
    onShowNotificationControlsChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUseDynamicColorChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Keep TwistDial clear of your Edge Panel and fine-tune feel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Trigger Style
        item {
            SettingsCard(
                title = "Trigger Style",
                subtitle = "Choose how you summon the two-finger dial over other apps"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TriggerStyle.entries.forEach { style ->
                        val selected = style == s.triggerStyle
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onTriggerStyleChange(style) }
                                .testTag("trigger_style_${style.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Safe Placement Map + Puck Geometry
        item {
            SettingsCard(
                title = "Safe Placement & Size",
                subtitle = "Drag anywhere away from swipe-back margins and Edge Panels"
            ) {
                SafePlacementMap(
                    xFraction = s.puckXFraction,
                    yFraction = s.puckYFraction,
                    triggerStyle = s.triggerStyle,
                    respectEdgeSafeZone = s.respectEdgeSafeZone,
                    onPositionChange = onPuckPositionChange,
                    onPresetSelected = onPresetSelected
                )

                Spacer(modifier = Modifier.height(14.dp))

                SwitchSettingRow(
                    title = "Guard edge back-swipe zone",
                    subtitle = "Keeps Floating Puck clear of left/right Edge Panel & back gestures",
                    checked = s.respectEdgeSafeZone,
                    onCheckedChange = onRespectSafeZoneChange,
                    testTag = "respect_edge_safe_zone_switch"
                )

                Spacer(modifier = Modifier.height(10.dp))

                SliderSettingRow(
                    title = "Puck size",
                    valueLabel = "${s.puckSizeDp} dp",
                    value = s.puckSizeDp.toFloat(),
                    valueRange = 40f..68f,
                    onValueChange = { onPuckSizeChange(it.roundToInt()) },
                    testTag = "puck_size_slider"
                )

                Spacer(modifier = Modifier.height(8.dp))

                SliderSettingRow(
                    title = "Idle opacity",
                    valueLabel = "${(s.puckIdleOpacity * 100).roundToInt()}%",
                    value = s.puckIdleOpacity,
                    valueRange = 0.20f..1.0f,
                    onValueChange = onPuckOpacityChange,
                    testTag = "puck_opacity_slider"
                )
            }
        }

        // 3. Gesture & Haptics
        item {
            SettingsCard(
                title = "Gesture & Haptics",
                subtitle = "Tune twist snap sensitivity and overlay style"
            ) {
                SliderSettingRow(
                    title = "Snap threshold",
                    valueLabel = "${s.snapThresholdDegrees}°",
                    value = s.snapThresholdDegrees.toFloat(),
                    valueRange = 15f..60f,
                    onValueChange = { onSnapThresholdChange(it.roundToInt()) },
                    testTag = "snap_threshold_slider"
                )
                Text(
                    text = "Lower values feel snappier; higher values prevent accidental flips",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                SwitchSettingRow(
                    title = "Haptic detent snaps",
                    subtitle = "Vibrate lightly as you cross each 90° angle",
                    checked = s.hapticsEnabled,
                    onCheckedChange = onHapticsChange,
                    testTag = "haptics_toggle_switch"
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Overlay dial style",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    HudStyle.entries.forEachIndexed { index, style ->
                        SegmentedButton(
                            selected = s.hudStyle == style,
                            onClick = { onHudStyleChange(style) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = HudStyle.entries.size
                            ),
                            modifier = Modifier.testTag("hud_style_${style.name.lowercase()}")
                        ) {
                            Text(style.label)
                        }
                    }
                }
            }
        }

        // 4. Notification & Quick Settings Tile
        item {
            SettingsCard(
                title = "Notification & Quick Settings",
                subtitle = "Fast backup triggers even when the puck is snoozed or off"
            ) {
                SwitchSettingRow(
                    title = "5-angle notification bar",
                    subtitle = "Shows Auto, 0°, 90°, 180°, 270°, Twist & Snooze in shade",
                    checked = s.showNotificationControls,
                    onCheckedChange = onShowNotificationControlsChange,
                    testTag = "notification_controls_switch"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tip: Pull down Quick Settings → Edit tiles → drag \"TwistDial\" to launch the twist dial straight from the shade.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // 5. Appearance
        item {
            SettingsCard(
                title = "Appearance",
                subtitle = "Adaptive Material 3 light & dark theme"
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = s.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size
                            ),
                            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                        ) {
                            Text(mode.label)
                        }
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(modifier = Modifier.height(12.dp))
                    SwitchSettingRow(
                        title = "Use wallpaper dynamic colors",
                        subtitle = "Match system Material You accents on Android 12+",
                        checked = s.useDynamicColor,
                        onCheckedChange = onUseDynamicColorChange,
                        testTag = "dynamic_color_switch"
                    )
                }
            }
        }

        // 6. Platform transparency note
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Android blocks silent background sniffing of raw multi-touch input across apps. TwistDial's inset floating puck avoids conflicts with your Edge Panel, swipe-back navigation, and pinch-to-zoom while still letting you twist anywhere in one tap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SliderSettingRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
