package com.example.model

import android.content.pm.ActivityInfo
import android.view.Surface

enum class ScreenAngle(
    val shortLabel: String,
    val displayLabel: String,
    val cwDegrees: Float,
    val androidOrientation: Int,
    val isLocked: Boolean
) {
    AUTO(
        shortLabel = "Auto",
        displayLabel = "Auto-Rotate",
        cwDegrees = 0f,
        androidOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
        isLocked = false
    ),
    PORTRAIT_0(
        shortLabel = "0°",
        displayLabel = "Portrait",
        cwDegrees = 0f,
        androidOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
        isLocked = true
    ),
    LANDSCAPE_90(
        shortLabel = "90°",
        displayLabel = "Landscape R",
        cwDegrees = 90f,
        androidOrientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE,
        isLocked = true
    ),
    PORTRAIT_180(
        shortLabel = "180°",
        displayLabel = "Reverse P",
        cwDegrees = 180f,
        androidOrientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT,
        isLocked = true
    ),
    LANDSCAPE_270(
        shortLabel = "270°",
        displayLabel = "Landscape L",
        cwDegrees = 270f,
        androidOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
        isLocked = true
    );

    companion object {
        val lockedAngles: List<ScreenAngle> = listOf(
            PORTRAIT_0,
            LANDSCAPE_90,
            PORTRAIT_180,
            LANDSCAPE_270
        )

        fun fromCwDegrees(degrees: Float): ScreenAngle {
            val norm = ((degrees % 360f) + 360f) % 360f
            return when {
                norm >= 315f || norm < 45f -> PORTRAIT_0
                norm in 45f..135f -> LANDSCAPE_90
                norm in 135f..225f -> PORTRAIT_180
                else -> LANDSCAPE_270
            }
        }

        fun fromDisplayRotation(rotation: Int): ScreenAngle = when (rotation) {
            Surface.ROTATION_90 -> LANDSCAPE_270
            Surface.ROTATION_180 -> PORTRAIT_180
            Surface.ROTATION_270 -> LANDSCAPE_90
            else -> PORTRAIT_0
        }

        fun fromNameSafe(name: String?): ScreenAngle =
            entries.firstOrNull { it.name == name } ?: AUTO
    }
}

enum class TriggerStyle(
    val label: String,
    val subtitle: String
) {
    FLOATING_PUCK(
        label = "Floating Puck",
        subtitle = "Inset draggable bubble · avoids Edge Panels"
    ),
    CORNER_SPOT(
        label = "Corner Spot",
        subtitle = "Subtle dot parked in a quiet upper corner"
    ),
    EDGE_TAB(
        label = "Edge Tab",
        subtitle = "Compact side tab with safe-zone alert"
    ),
    NONE(
        label = "Notification & Tile",
        subtitle = "Zero floating overlays on screen"
    );

    companion object {
        fun fromNameSafe(name: String?): TriggerStyle =
            entries.firstOrNull { it.name == name } ?: FLOATING_PUCK
    }
}

enum class HudStyle(val label: String) {
    PROTRACTOR("Protractor"),
    MINIMAL("Minimal");

    companion object {
        fun fromNameSafe(name: String?): HudStyle =
            entries.firstOrNull { it.name == name } ?: PROTRACTOR
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromNameSafe(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class PlacementPreset(
    val label: String,
    val xFraction: Float,
    val yFraction: Float
) {
    LOWER_RIGHT("Lower Right", 0.80f, 0.76f),
    LOWER_LEFT("Lower Left", 0.20f, 0.76f),
    UPPER_RIGHT("Upper Right", 0.80f, 0.16f),
    UPPER_LEFT("Upper Left", 0.20f, 0.16f)
}

data class RotationSettings(
    val isServiceEnabled: Boolean = false,
    val activeAngle: ScreenAngle = ScreenAngle.AUTO,
    val triggerStyle: TriggerStyle = TriggerStyle.FLOATING_PUCK,
    val isPuckSnoozed: Boolean = false,
    val showNotificationControls: Boolean = true,
    val puckXFraction: Float = 0.80f,
    val puckYFraction: Float = 0.76f,
    val puckSizeDp: Int = 52,
    val puckIdleOpacity: Float = 0.62f,
    val respectEdgeSafeZone: Boolean = true,
    val snapThresholdDegrees: Int = 30,
    val hapticsEnabled: Boolean = true,
    val hudStyle: HudStyle = HudStyle.PROTRACTOR,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false
)

data class PermissionSnapshot(
    val canDrawOverlays: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = false
) {
    val isReadyForBackground: Boolean
        get() = canDrawOverlays
}

enum class AppDestination(val label: String) {
    CONTROL("Control"),
    TWIST_PAD("Twist Pad"),
    SETTINGS("Settings")
}
