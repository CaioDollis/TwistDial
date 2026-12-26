package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ScreenAngle
import com.example.model.TriggerStyle
import com.example.ui.MainUiState
import com.example.ui.components.OrientationDialHero
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusLockedAmber

@Composable
fun ControlScreen(
    state: MainUiState,
    onToggleService: (Boolean) -> Unit,
    onSelectAngle: (ScreenAngle) -> Unit,
    onOpenTwistOverlay: () -> Unit,
    onOpenTwistPad: () -> Unit,
    onOpenSettings: () -> Unit,
    onTogglePuckSnooze: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestBatterySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ControlHeader(
                    isRunning = state.isServiceRunning,
                    activeAngle = state.settings.activeAngle
                )
            }

            if (isWide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        HeroDialCard(
                            state = state,
                            onToggleService = onToggleService,
                            onOpenTwistOverlay = onOpenTwistOverlay,
                            onOpenTwistPad = onOpenTwistPad,
                            modifier = Modifier.weight(1f)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            QuickAnglesCard(
                                activeAngle = state.settings.activeAngle,
                                onSelectAngle = onSelectAngle
                            )
                            TriggerStatusCard(
                                state = state,
                                onTogglePuckSnooze = onTogglePuckSnooze,
                                onOpenSettings = onOpenSettings
                            )
                            SetupReadinessCard(
                                state = state,
                                onRequestOverlayPermission = onRequestOverlayPermission,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onRequestBatterySettings = onRequestBatterySettings
                            )
                        }
                    }
                }
            } else {
                item {
                    HeroDialCard(
                        state = state,
                        onToggleService = onToggleService,
                        onOpenTwistOverlay = onOpenTwistOverlay,
                        onOpenTwistPad = onOpenTwistPad
                    )
                }
                item {
                    QuickAnglesCard(
                        activeAngle = state.settings.activeAngle,
                        onSelectAngle = onSelectAngle
                    )
                }
                item {
                    TriggerStatusCard(
                        state = state,
                        onTogglePuckSnooze = onTogglePuckSnooze,
                        onOpenSettings = onOpenSettings
                    )
                }
                item {
                    SetupReadinessCard(
                        state = state,
                        onRequestOverlayPermission = onRequestOverlayPermission,
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        onRequestBatterySettings = onRequestBatterySettings
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ControlHeader(
    isRunning: Boolean,
    activeAngle: ScreenAngle
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "TwistDial",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Two-finger screen rotation anywhere",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val statusColor = when {
            !isRunning -> MaterialTheme.colorScheme.outline
            activeAngle.isLocked -> StatusLockedAmber
            else -> StatusActiveGreen
        }
        val statusLabel = when {
            !isRunning -> "Idle"
            activeAngle.isLocked -> "Forced ${activeAngle.shortLabel}"
            else -> "Ready"
        }
        Surface(
            color = statusColor.copy(alpha = 0.14f),
            shape = CircleShape,
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(statusColor, CircleShape)
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }
        }
    }
}

@Composable
private fun HeroDialCard(
    state: MainUiState,
    onToggleService: (Boolean) -> Unit,
    onOpenTwistOverlay: () -> Unit,
    onOpenTwistPad: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.isServiceRunning
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(primaryContainer, surfaceColor)
                    )
                )
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Master service row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Background Service",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (active) {
                            "Enforcing over any app"
                        } else {
                            "Tap switch to enable everywhere"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = active,
                    onCheckedChange = onToggleService,
                    modifier = Modifier.testTag("service_toggle_switch")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            OrientationDialHero(
                angle = state.settings.activeAngle,
                isServiceActive = active,
                dialSize = 186.dp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = state.settings.activeAngle.displayLabel,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (state.settings.activeAngle.isLocked) {
                    "Forced orientation lock active across all apps"
                } else {
                    "Following your device's built-in rotation sensor"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenTwistOverlay,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("open_twist_overlay_button"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open Twist Dial",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                FilledTonalButton(
                    onClick = onOpenTwistPad,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("try_twist_pad_button"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Text(
                        text = "Practice",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAnglesCard(
    activeAngle: ScreenAngle,
    onSelectAngle: (ScreenAngle) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Quick Angle Override",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Lock any angle instantly or release to Auto-Rotate",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AngleTile(
                    angle = ScreenAngle.AUTO,
                    icon = Icons.Rounded.ScreenRotation,
                    selected = activeAngle == ScreenAngle.AUTO,
                    onClick = { onSelectAngle(ScreenAngle.AUTO) },
                    modifier = Modifier.weight(1f)
                )
                AngleTile(
                    angle = ScreenAngle.PORTRAIT_0,
                    icon = Icons.Rounded.ScreenLockPortrait,
                    selected = activeAngle == ScreenAngle.PORTRAIT_0,
                    onClick = { onSelectAngle(ScreenAngle.PORTRAIT_0) },
                    modifier = Modifier.weight(1f)
                )
                AngleTile(
                    angle = ScreenAngle.LANDSCAPE_90,
                    icon = Icons.AutoMirrored.Rounded.RotateRight,
                    selected = activeAngle == ScreenAngle.LANDSCAPE_90,
                    onClick = { onSelectAngle(ScreenAngle.LANDSCAPE_90) },
                    modifier = Modifier.weight(1f)
                )
                AngleTile(
                    angle = ScreenAngle.PORTRAIT_180,
                    icon = Icons.Rounded.ScreenLockPortrait,
                    selected = activeAngle == ScreenAngle.PORTRAIT_180,
                    onClick = { onSelectAngle(ScreenAngle.PORTRAIT_180) },
                    modifier = Modifier.weight(1f)
                )
                AngleTile(
                    angle = ScreenAngle.LANDSCAPE_270,
                    icon = Icons.AutoMirrored.Rounded.RotateLeft,
                    selected = activeAngle == ScreenAngle.LANDSCAPE_270,
                    onClick = { onSelectAngle(ScreenAngle.LANDSCAPE_270) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AngleTile(
    angle: ScreenAngle,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("angle_tile_${angle.name.lowercase()}"),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = angle.displayLabel,
                tint = content,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = angle.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = content
            )
        }
    }
}

@Composable
private fun TriggerStatusCard(
    state: MainUiState,
    onTogglePuckSnooze: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val trigger = state.settings.triggerStyle
    val snoozed = state.settings.isPuckSnoozed

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.RadioButtonChecked,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trigger.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            trigger == TriggerStyle.NONE -> "Using notification & Quick Settings tile only"
                            snoozed -> "Snoozed temporarily · tap Show to bring back"
                            state.settings.respectEdgeSafeZone -> "Inset safe · clear of Edge Panel & swipe-back"
                            else -> trigger.subtitle
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (trigger != TriggerStyle.NONE) {
                    FilledTonalButton(
                        onClick = onTogglePuckSnooze,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("toggle_puck_snooze_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = if (snoozed) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (snoozed) "Show Puck" else "Snooze Puck")
                    }
                }
                FilledTonalButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("adjust_placement_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Placement")
                }
            }
        }
    }
}

@Composable
private fun SetupReadinessCard(
    state: MainUiState,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestBatterySettings: () -> Unit
) {
    val perms = state.permissions
    val allRequiredReady = perms.canDrawOverlays && perms.hasNotificationPermission

    AnimatedVisibility(visible = allRequiredReady) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = StatusActiveGreen.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, StatusActiveGreen.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = StatusActiveGreen,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ready to twist over any app",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Overlay and notification permissions are granted",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    AnimatedVisibility(visible = !allRequiredReady) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Setup Checklist",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Grant these once so TwistDial can rotate any app",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                PermissionRow(
                    icon = Icons.Rounded.Layers,
                    title = "Display over other apps",
                    subtitle = if (perms.canDrawOverlays) "Granted" else "Required for Twist Puck & forced lock",
                    granted = perms.canDrawOverlays,
                    onClick = onRequestOverlayPermission,
                    testTag = "perm_overlay_row"
                )
                Spacer(modifier = Modifier.height(8.dp))
                PermissionRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notifications",
                    subtitle = if (perms.hasNotificationPermission) "Granted" else "Shows 5-angle buttons in shade",
                    granted = perms.hasNotificationPermission,
                    onClick = onRequestNotificationPermission,
                    testTag = "perm_notif_row"
                )
                Spacer(modifier = Modifier.height(8.dp))
                PermissionRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Unrestricted battery (optional)",
                    subtitle = if (perms.isIgnoringBatteryOptimizations) "Optimized off" else "Helps keep TwistDial alive",
                    granted = perms.isIgnoringBatteryOptimizations,
                    onClick = onRequestBatterySettings,
                    testTag = "perm_battery_row"
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !granted, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) StatusActiveGreen else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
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
            if (!granted) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
