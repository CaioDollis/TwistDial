package com.example.ui

import android.app.Application
import android.content.Context
import android.view.WindowManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RotationPreferencesRepository
import com.example.model.AppDestination
import com.example.model.HudStyle
import com.example.model.PermissionSnapshot
import com.example.model.PlacementPreset
import com.example.model.RotationSettings
import com.example.model.ScreenAngle
import com.example.model.ThemeMode
import com.example.model.TriggerStyle
import com.example.service.RotationService
import com.example.util.HapticHelper
import com.example.util.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val settings: RotationSettings = RotationSettings(),
    val permissions: PermissionSnapshot = PermissionSnapshot(),
    val isServiceRunning: Boolean = false,
    val currentDestination: AppDestination = AppDestination.CONTROL,
    val showOverlayPermissionDialog: Boolean = false,
    val message: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext
    private val repository = RotationPreferencesRepository(appContext)

    private val permissionsFlow = MutableStateFlow(PermissionHelper.snapshot(appContext))
    private val destinationFlow = MutableStateFlow(AppDestination.CONTROL)
    private val showOverlayDialogFlow = MutableStateFlow(false)
    private val messageFlow = MutableStateFlow<String?>(null)
    private val serviceRunningFlow = MutableStateFlow(RotationService.isRunning)

    val uiState: StateFlow<MainUiState> = combine(
        repository.settingsFlow,
        permissionsFlow,
        destinationFlow,
        showOverlayDialogFlow,
        messageFlow
    ) { settings, permissions, destination, showDialog, message ->
        MainUiState(
            settings = settings,
            permissions = permissions,
            isServiceRunning = RotationService.isRunning || (settings.isServiceEnabled && permissions.canDrawOverlays),
            currentDestination = destination,
            showOverlayPermissionDialog = showDialog,
            message = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(
            permissions = PermissionHelper.snapshot(appContext),
            isServiceRunning = RotationService.isRunning
        )
    )

    fun refreshPermissions() {
        val snapshot = PermissionHelper.snapshot(appContext)
        permissionsFlow.value = snapshot
        serviceRunningFlow.value = RotationService.isRunning
        if (snapshot.canDrawOverlays && showOverlayDialogFlow.value) {
            showOverlayDialogFlow.value = false
        }
    }

    fun navigateTo(destination: AppDestination) {
        destinationFlow.value = destination
    }

    fun dismissOverlayDialog() {
        showOverlayDialogFlow.value = false
    }

    fun clearMessage() {
        messageFlow.value = null
    }

    fun toggleBackgroundService(enable: Boolean) {
        val perms = PermissionHelper.snapshot(appContext)
        permissionsFlow.value = perms
        if (enable && !perms.canDrawOverlays) {
            showOverlayDialogFlow.value = true
            return
        }
        viewModelScope.launch {
            repository.setServiceEnabled(enable)
            if (enable) {
                RotationService.start(appContext)
                messageFlow.value = "TwistDial is active in the background"
            } else {
                RotationService.stop(appContext)
                messageFlow.value = "Background service stopped"
            }
            serviceRunningFlow.value = enable
        }
    }

    fun selectAngle(angle: ScreenAngle, allowAutoStart: Boolean = true) {
        val perms = PermissionHelper.snapshot(appContext)
        permissionsFlow.value = perms
        val haptics = uiState.value.settings.hapticsEnabled
        HapticHelper.performConfirmPulse(appContext, haptics)

        viewModelScope.launch {
            repository.setActiveAngle(angle)
            if (perms.canDrawOverlays) {
                if (allowAutoStart || RotationService.isRunning || uiState.value.settings.isServiceEnabled) {
                    repository.setServiceEnabled(true)
                    RotationService.setAngle(appContext, angle)
                    messageFlow.value = if (angle.isLocked) {
                        "Forced ${angle.displayLabel} (${angle.shortLabel})"
                    } else {
                        "Released to Auto-Rotate"
                    }
                }
            } else if (angle.isLocked && allowAutoStart) {
                showOverlayDialogFlow.value = true
            }
        }
    }

    fun openSystemTwistOverlay() {
        val perms = PermissionHelper.snapshot(appContext)
        permissionsFlow.value = perms
        if (!perms.canDrawOverlays) {
            showOverlayDialogFlow.value = true
            return
        }
        viewModelScope.launch {
            repository.setServiceEnabled(true)
            RotationService.openTwistOverlay(appContext)
        }
    }

    fun togglePuckSnoozed() {
        val next = !uiState.value.settings.isPuckSnoozed
        viewModelScope.launch {
            repository.setPuckSnoozed(next)
            messageFlow.value = if (next) "Twist Puck snoozed · tap notification to restore" else "Twist Puck restored"
        }
    }

    fun setTriggerStyle(style: TriggerStyle) {
        viewModelScope.launch {
            repository.setTriggerStyle(style)
        }
    }

    fun setPuckPosition(xFraction: Float, yFraction: Float) {
        viewModelScope.launch {
            repository.setPuckPosition(xFraction, yFraction)
        }
    }

    fun applyPlacementPreset(preset: PlacementPreset) {
        viewModelScope.launch {
            repository.setPuckPosition(preset.xFraction, preset.yFraction)
            messageFlow.value = "Moved trigger to ${preset.label}"
        }
    }

    fun setPuckSizeDp(sizeDp: Int) {
        viewModelScope.launch { repository.setPuckSizeDp(sizeDp) }
    }

    fun setPuckIdleOpacity(opacity: Float) {
        viewModelScope.launch { repository.setPuckIdleOpacity(opacity) }
    }

    fun setRespectEdgeSafeZone(respect: Boolean) {
        viewModelScope.launch { repository.setRespectEdgeSafeZone(respect) }
    }

    fun setSnapThresholdDegrees(degrees: Int) {
        viewModelScope.launch { repository.setSnapThresholdDegrees(degrees) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun setHudStyle(style: HudStyle) {
        viewModelScope.launch { repository.setHudStyle(style) }
    }

    fun setShowNotificationControls(show: Boolean) {
        viewModelScope.launch { repository.setShowNotificationControls(show) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setUseDynamicColor(useDynamic: Boolean) {
        viewModelScope.launch { repository.setUseDynamicColor(useDynamic) }
    }

    fun currentDisplayAngle(): ScreenAngle {
        val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        @Suppress("DEPRECATION")
        val rot = wm?.defaultDisplay?.rotation ?: 0
        return ScreenAngle.fromDisplayRotation(rot)
    }
}
