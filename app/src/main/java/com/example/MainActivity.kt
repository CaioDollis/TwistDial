package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TwistPadScreen
import com.example.ui.theme.TwistDialTheme
import com.example.util.PermissionHelper

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            TwistDialTheme(
                themeMode = state.settings.themeMode,
                useDynamicColor = state.settings.useDynamicColor
            ) {
                TwistDialApp(
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun TwistDialApp(
    viewModel: MainViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    if (state.currentDestination != AppDestination.CONTROL) {
        BackHandler {
            viewModel.navigateTo(AppDestination.CONTROL)
        }
    }

    val openOverlaySettings: () -> Unit = {
        try {
            context.startActivity(PermissionHelper.overlaySettingsIntent(context))
        } catch (_: Exception) {
            context.startActivity(PermissionHelper.appDetailsSettingsIntent(context))
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val openBatterySettings: () -> Unit = {
        try {
            context.startActivity(PermissionHelper.batteryOptimizationSettingsIntent())
        } catch (_: Exception) {
            context.startActivity(PermissionHelper.appDetailsSettingsIntent(context))
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = state.currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = destinationIcon(dest, selected),
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        AppDestination.entries.forEach { dest ->
                            val selected = state.currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = destinationIcon(dest, selected),
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(
                        targetState = state.currentDestination,
                        label = "screenTransition"
                    ) { destination ->
                        when (destination) {
                            AppDestination.CONTROL -> ControlScreen(
                                state = state,
                                onToggleService = viewModel::toggleBackgroundService,
                                onSelectAngle = { viewModel.selectAngle(it, allowAutoStart = true) },
                                onOpenTwistOverlay = viewModel::openSystemTwistOverlay,
                                onOpenTwistPad = { viewModel.navigateTo(AppDestination.TWIST_PAD) },
                                onOpenSettings = { viewModel.navigateTo(AppDestination.SETTINGS) },
                                onTogglePuckSnooze = viewModel::togglePuckSnoozed,
                                onRequestOverlayPermission = openOverlaySettings,
                                onRequestNotificationPermission = requestNotifications,
                                onRequestBatterySettings = openBatterySettings
                            )

                            AppDestination.TWIST_PAD -> TwistPadScreen(
                                state = state,
                                onCommitAngleToDevice = { viewModel.selectAngle(it, allowAutoStart = true) }
                            )

                            AppDestination.SETTINGS -> SettingsScreen(
                                state = state,
                                onTriggerStyleChange = viewModel::setTriggerStyle,
                                onPuckPositionChange = viewModel::setPuckPosition,
                                onPresetSelected = viewModel::applyPlacementPreset,
                                onPuckSizeChange = viewModel::setPuckSizeDp,
                                onPuckOpacityChange = viewModel::setPuckIdleOpacity,
                                onRespectSafeZoneChange = viewModel::setRespectEdgeSafeZone,
                                onSnapThresholdChange = viewModel::setSnapThresholdDegrees,
                                onHapticsChange = viewModel::setHapticsEnabled,
                                onHudStyleChange = viewModel::setHudStyle,
                                onShowNotificationControlsChange = viewModel::setShowNotificationControls,
                                onThemeModeChange = viewModel::setThemeMode,
                                onUseDynamicColorChange = viewModel::setUseDynamicColor
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showOverlayPermissionDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissOverlayDialog,
            title = { Text("Allow Display Over Other Apps") },
            text = {
                Text(
                    "TwistDial needs Android's overlay permission to show the floating Twist Puck, " +
                        "open the two-finger gesture dial over any app, and force screen orientation."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissOverlayDialog()
                        openOverlaySettings()
                    },
                    modifier = Modifier.testTag("dialog_open_overlay_settings_button")
                ) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissOverlayDialog,
                    modifier = Modifier.testTag("dialog_cancel_overlay_button")
                ) {
                    Text("Later")
                }
            }
        )
    }
}

private fun destinationIcon(destination: AppDestination, selected: Boolean) = when (destination) {
    AppDestination.CONTROL -> if (selected) Icons.Rounded.ScreenRotation else Icons.Outlined.ScreenRotation
    AppDestination.TWIST_PAD -> if (selected) Icons.Rounded.TouchApp else Icons.Outlined.TouchApp
    AppDestination.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}
