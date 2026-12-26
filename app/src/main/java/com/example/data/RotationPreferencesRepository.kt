package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.HudStyle
import com.example.model.RotationSettings
import com.example.model.ScreenAngle
import com.example.model.ThemeMode
import com.example.model.TriggerStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rotationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "twistdial_preferences"
)

class RotationPreferencesRepository(private val context: Context) {

    private object Keys {
        val SERVICE_ENABLED = booleanPreferencesKey("service_enabled")
        val ACTIVE_ANGLE = stringPreferencesKey("active_angle")
        val TRIGGER_STYLE = stringPreferencesKey("trigger_style")
        val PUCK_SNOOZED = booleanPreferencesKey("puck_snoozed")
        val SHOW_NOTIFICATION_CONTROLS = booleanPreferencesKey("show_notification_controls")
        val PUCK_X_FRACTION = floatPreferencesKey("puck_x_fraction")
        val PUCK_Y_FRACTION = floatPreferencesKey("puck_y_fraction")
        val PUCK_SIZE_DP = intPreferencesKey("puck_size_dp")
        val PUCK_IDLE_OPACITY = floatPreferencesKey("puck_idle_opacity")
        val RESPECT_EDGE_SAFE_ZONE = booleanPreferencesKey("respect_edge_safe_zone")
        val SNAP_THRESHOLD_DEG = intPreferencesKey("snap_threshold_deg")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HUD_STYLE = stringPreferencesKey("hud_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
    }

    val settingsFlow: Flow<RotationSettings> = context.rotationDataStore.data.map { prefs ->
        RotationSettings(
            isServiceEnabled = prefs[Keys.SERVICE_ENABLED] ?: false,
            activeAngle = ScreenAngle.fromNameSafe(prefs[Keys.ACTIVE_ANGLE]),
            triggerStyle = TriggerStyle.fromNameSafe(prefs[Keys.TRIGGER_STYLE]),
            isPuckSnoozed = prefs[Keys.PUCK_SNOOZED] ?: false,
            showNotificationControls = prefs[Keys.SHOW_NOTIFICATION_CONTROLS] ?: true,
            puckXFraction = (prefs[Keys.PUCK_X_FRACTION] ?: 0.80f).coerceIn(0.04f, 0.96f),
            puckYFraction = (prefs[Keys.PUCK_Y_FRACTION] ?: 0.76f).coerceIn(0.08f, 0.92f),
            puckSizeDp = (prefs[Keys.PUCK_SIZE_DP] ?: 52).coerceIn(40, 68),
            puckIdleOpacity = (prefs[Keys.PUCK_IDLE_OPACITY] ?: 0.62f).coerceIn(0.20f, 1.0f),
            respectEdgeSafeZone = prefs[Keys.RESPECT_EDGE_SAFE_ZONE] ?: true,
            snapThresholdDegrees = (prefs[Keys.SNAP_THRESHOLD_DEG] ?: 30).coerceIn(15, 60),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            hudStyle = HudStyle.fromNameSafe(prefs[Keys.HUD_STYLE]),
            themeMode = ThemeMode.fromNameSafe(prefs[Keys.THEME_MODE]),
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false
        )
    }

    suspend fun setServiceEnabled(enabled: Boolean) {
        context.rotationDataStore.edit { it[Keys.SERVICE_ENABLED] = enabled }
    }

    suspend fun setActiveAngle(angle: ScreenAngle) {
        context.rotationDataStore.edit { it[Keys.ACTIVE_ANGLE] = angle.name }
    }

    suspend fun setTriggerStyle(style: TriggerStyle) {
        context.rotationDataStore.edit {
            it[Keys.TRIGGER_STYLE] = style.name
            if (style != TriggerStyle.NONE) {
                it[Keys.PUCK_SNOOZED] = false
            }
        }
    }

    suspend fun setPuckSnoozed(snoozed: Boolean) {
        context.rotationDataStore.edit { it[Keys.PUCK_SNOOZED] = snoozed }
    }

    suspend fun setShowNotificationControls(show: Boolean) {
        context.rotationDataStore.edit { it[Keys.SHOW_NOTIFICATION_CONTROLS] = show }
    }

    suspend fun setPuckPosition(xFraction: Float, yFraction: Float) {
        context.rotationDataStore.edit {
            it[Keys.PUCK_X_FRACTION] = xFraction.coerceIn(0.02f, 0.98f)
            it[Keys.PUCK_Y_FRACTION] = yFraction.coerceIn(0.06f, 0.94f)
        }
    }

    suspend fun setPuckSizeDp(sizeDp: Int) {
        context.rotationDataStore.edit { it[Keys.PUCK_SIZE_DP] = sizeDp.coerceIn(40, 68) }
    }

    suspend fun setPuckIdleOpacity(opacity: Float) {
        context.rotationDataStore.edit { it[Keys.PUCK_IDLE_OPACITY] = opacity.coerceIn(0.20f, 1.0f) }
    }

    suspend fun setRespectEdgeSafeZone(respect: Boolean) {
        context.rotationDataStore.edit { it[Keys.RESPECT_EDGE_SAFE_ZONE] = respect }
    }

    suspend fun setSnapThresholdDegrees(degrees: Int) {
        context.rotationDataStore.edit { it[Keys.SNAP_THRESHOLD_DEG] = degrees.coerceIn(15, 60) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.rotationDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setHudStyle(style: HudStyle) {
        context.rotationDataStore.edit { it[Keys.HUD_STYLE] = style.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.rotationDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUseDynamicColor(useDynamic: Boolean) {
        context.rotationDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = useDynamic }
    }
}
