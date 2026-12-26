package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.service.quicksettings.TileService
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.RotationPreferencesRepository
import com.example.gesture.TwistMath
import com.example.model.RotationSettings
import com.example.model.ScreenAngle
import com.example.model.TriggerStyle
import com.example.overlay.FloatingPuckView
import com.example.overlay.TwistOverlayView
import com.example.util.HapticHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class RotationService : Service() {

    companion object {
        const val CHANNEL_ID = "twistdial_controls"
        const val NOTIFICATION_ID = 4102

        const val ACTION_START = "com.example.action.START_ROTATION_SERVICE"
        const val ACTION_STOP = "com.example.action.STOP_ROTATION_SERVICE"
        const val ACTION_SET_ANGLE = "com.example.action.SET_ANGLE"
        const val ACTION_OPEN_TWIST = "com.example.action.OPEN_TWIST_OVERLAY"
        const val ACTION_TOGGLE_PUCK_SNOOZE = "com.example.action.TOGGLE_PUCK_SNOOZE"
        const val EXTRA_ANGLE = "extra_angle"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, RotationService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, RotationService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun setAngle(context: Context, angle: ScreenAngle) {
            val intent = Intent(context, RotationService::class.java).apply {
                action = ACTION_SET_ANGLE
                putExtra(EXTRA_ANGLE, angle.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun openTwistOverlay(context: Context) {
            val intent = Intent(context, RotationService::class.java).apply {
                action = ACTION_OPEN_TWIST
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repository: RotationPreferencesRepository
    private lateinit var windowManager: WindowManager

    private var currentSettings = RotationSettings()

    private var enforcerView: View? = null
    private var enforcerParams: WindowManager.LayoutParams? = null

    private var puckView: FloatingPuckView? = null
    private var puckParams: WindowManager.LayoutParams? = null

    private var twistOverlayView: TwistOverlayView? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        repository = RotationPreferencesRepository(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForegroundSafely(buildNotification(currentSettings))
        observeSettings()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch { repository.setServiceEnabled(false) }
                shutdownAndStop()
                return START_NOT_STICKY
            }

            ACTION_SET_ANGLE -> {
                val angle = ScreenAngle.fromNameSafe(intent.getStringExtra(EXTRA_ANGLE))
                serviceScope.launch {
                    repository.setServiceEnabled(true)
                    repository.setActiveAngle(angle)
                }
                currentSettings = currentSettings.copy(isServiceEnabled = true, activeAngle = angle)
                applyOrientationEnforcer(angle)
                puckView?.activeAngle = angle
                updateNotification()
                requestTileRefresh()
            }

            ACTION_OPEN_TWIST -> {
                showTwistOverlay()
            }

            ACTION_TOGGLE_PUCK_SNOOZE -> {
                val nextSnoozed = !currentSettings.isPuckSnoozed
                serviceScope.launch { repository.setPuckSnoozed(nextSnoozed) }
                currentSettings = currentSettings.copy(isPuckSnoozed = nextSnoozed)
                syncFloatingPuck()
                updateNotification()
            }

            else -> {
                serviceScope.launch { repository.setServiceEnabled(true) }
                syncAllOverlays()
            }
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Re-clamp floating puck inside new width/height after orientation changes
        repositionPuckFromSettings()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isRunning = false
        removeTwistOverlay()
        removeFloatingPuck()
        removeOrientationEnforcer()
        serviceScope.cancel()
        requestTileRefresh()
        super.onDestroy()
    }

    private fun observeSettings() {
        serviceScope.launch {
            repository.settingsFlow.collectLatest { settings ->
                currentSettings = settings
                if (!Settings.canDrawOverlays(this@RotationService)) {
                    removeFloatingPuck()
                    removeOrientationEnforcer()
                    updateNotification()
                    return@collectLatest
                }
                syncAllOverlays()
                updateNotification()
                requestTileRefresh()
            }
        }
    }

    private fun syncAllOverlays() {
        applyOrientationEnforcer(currentSettings.activeAngle)
        syncFloatingPuck()
    }

    private fun applyOrientationEnforcer(angle: ScreenAngle) {
        if (!Settings.canDrawOverlays(this)) return
        if (!angle.isLocked) {
            removeOrientationEnforcer()
            return
        }

        val params = enforcerParams ?: WindowManager.LayoutParams(
            1,
            1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSPARENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            enforcerParams = this
        }

        params.screenOrientation = angle.androidOrientation

        val view = enforcerView
        try {
            if (view == null) {
                val newView = View(this).apply { alpha = 0f }
                windowManager.addView(newView, params)
                enforcerView = newView
            } else {
                windowManager.updateViewLayout(view, params)
            }
        } catch (_: Exception) {
            // Safely ignore if window token invalid during transition
        }
    }

    private fun removeOrientationEnforcer() {
        enforcerView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
        }
        enforcerView = null
        enforcerParams = null
    }

    private fun syncFloatingPuck() {
        val shouldShow = Settings.canDrawOverlays(this) &&
            !currentSettings.isPuckSnoozed &&
            currentSettings.triggerStyle != TriggerStyle.NONE

        if (!shouldShow) {
            removeFloatingPuck()
            return
        }

        val density = resources.displayMetrics.density
        val sizePx = when (currentSettings.triggerStyle) {
            TriggerStyle.FLOATING_PUCK -> (currentSettings.puckSizeDp * density).toInt()
            TriggerStyle.CORNER_SPOT -> (44f * density).toInt()
            TriggerStyle.EDGE_TAB -> (28f * density).toInt()
            TriggerStyle.NONE -> 0
        }
        val heightPx = if (currentSettings.triggerStyle == TriggerStyle.EDGE_TAB) {
            (72f * density).toInt()
        } else {
            sizePx
        }

        val params = puckParams ?: WindowManager.LayoutParams(
            sizePx,
            heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            puckParams = this
        }

        params.width = sizePx
        params.height = heightPx
        val (px, py) = computePuckCoordinates(sizePx, heightPx)
        params.x = px
        params.y = py

        val existing = puckView
        try {
            if (existing == null) {
                val created = FloatingPuckView(
                    context = this,
                    onTap = { showTwistOverlay() },
                    onLongPress = {
                        HapticHelper.performConfirmPulse(this, currentSettings.hapticsEnabled)
                        serviceScope.launch { repository.setPuckSnoozed(true) }
                    },
                    onDragMove = { dx, dy -> handlePuckDragMove(dx, dy) },
                    onDragEnd = { persistPuckDragPosition() }
                ).apply {
                    triggerStyle = currentSettings.triggerStyle
                    activeAngle = currentSettings.activeAngle
                    idleOpacity = currentSettings.puckIdleOpacity
                }
                windowManager.addView(created, params)
                puckView = created
            } else {
                existing.triggerStyle = currentSettings.triggerStyle
                existing.activeAngle = currentSettings.activeAngle
                existing.idleOpacity = currentSettings.puckIdleOpacity
                windowManager.updateViewLayout(existing, params)
            }
        } catch (_: Exception) {
        }
    }

    private fun computePuckCoordinates(viewW: Int, viewH: Int): Pair<Int, Int> {
        val metrics = resources.displayMetrics
        val screenW = metrics.widthPixels.coerceAtLeast(viewW + 1)
        val screenH = metrics.heightPixels.coerceAtLeast(viewH + 1)

        val xFrac = when (currentSettings.triggerStyle) {
            TriggerStyle.EDGE_TAB -> if (currentSettings.puckXFraction < 0.5f) 0f else 1f
            TriggerStyle.FLOATING_PUCK -> {
                if (currentSettings.respectEdgeSafeZone) {
                    TwistMath.clampToEdgeSafeZone(currentSettings.puckXFraction)
                } else {
                    currentSettings.puckXFraction
                }
            }
            TriggerStyle.CORNER_SPOT -> currentSettings.puckXFraction
            TriggerStyle.NONE -> currentSettings.puckXFraction
        }
        val maxX = (screenW - viewW).coerceAtLeast(0)
        val maxY = (screenH - viewH).coerceAtLeast(0)
        val x = ((xFrac * screenW) - viewW / 2f).toInt().coerceIn(0, maxX)
        val y = ((currentSettings.puckYFraction * screenH) - viewH / 2f).toInt().coerceIn(0, maxY)
        return x to y
    }

    private fun repositionPuckFromSettings() {
        val view = puckView ?: return
        val params = puckParams ?: return
        val (px, py) = computePuckCoordinates(params.width, params.height)
        params.x = px
        params.y = py
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {
        }
    }

    private fun handlePuckDragMove(dx: Float, dy: Float) {
        val view = puckView ?: return
        val params = puckParams ?: return
        val metrics = resources.displayMetrics
        val maxX = (metrics.widthPixels - params.width).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - params.height).coerceAtLeast(0)
        params.x = (params.x + dx.toInt()).coerceIn(0, maxX)
        params.y = (params.y + dy.toInt()).coerceIn(0, maxY)
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {
        }
    }

    private fun persistPuckDragPosition() {
        val params = puckParams ?: return
        val metrics = resources.displayMetrics
        val screenW = metrics.widthPixels.coerceAtLeast(1).toFloat()
        val screenH = metrics.heightPixels.coerceAtLeast(1).toFloat()
        var xFrac = (params.x + params.width / 2f) / screenW
        val yFrac = (params.y + params.height / 2f) / screenH

        if (currentSettings.triggerStyle == TriggerStyle.FLOATING_PUCK &&
            currentSettings.respectEdgeSafeZone
        ) {
            xFrac = TwistMath.clampToEdgeSafeZone(xFrac)
        } else if (currentSettings.triggerStyle == TriggerStyle.EDGE_TAB) {
            xFrac = if (xFrac < 0.5f) 0.03f else 0.97f
        }
        serviceScope.launch { repository.setPuckPosition(xFrac, yFrac) }
    }

    private fun removeFloatingPuck() {
        puckView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
        }
        puckView = null
        puckParams = null
    }

    private fun showTwistOverlay() {
        if (!Settings.canDrawOverlays(this)) return
        if (twistOverlayView != null) {
            removeTwistOverlay()
            return
        }

        val overlay = TwistOverlayView(
            context = this,
            initialAngle = currentSettings.activeAngle,
            snapThresholdDegrees = currentSettings.snapThresholdDegrees,
            hapticsEnabled = currentSettings.hapticsEnabled,
            hudStyle = currentSettings.hudStyle,
            onCommitAngle = { angle ->
                removeTwistOverlay()
                serviceScope.launch {
                    repository.setServiceEnabled(true)
                    repository.setActiveAngle(angle)
                }
                currentSettings = currentSettings.copy(activeAngle = angle)
                applyOrientationEnforcer(angle)
                puckView?.activeAngle = angle
                updateNotification()
                requestTileRefresh()
            },
            onDismiss = { removeTwistOverlay() }
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )

        try {
            windowManager.addView(overlay, params)
            twistOverlayView = overlay
        } catch (_: Exception) {
            twistOverlayView = null
        }
    }

    private fun removeTwistOverlay() {
        twistOverlayView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
        }
        twistOverlayView = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.service_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.service_notification_channel_desc)
                setShowBadge(false)
                enableVibration(false)
            }
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(settings: RotationSettings): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val twistPending = servicePendingIntent(101, ACTION_OPEN_TWIST)
        val puckPending = servicePendingIntent(102, ACTION_TOGGLE_PUCK_SNOOZE)
        val stopPending = servicePendingIntent(103, ACTION_STOP)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_twist_notification)
            .setContentTitle(getString(R.string.service_notification_title, settings.activeAngle.displayLabel))
            .setContentText(
                if (settings.isPuckSnoozed) {
                    getString(R.string.service_notification_text_snoozed)
                } else {
                    getString(R.string.service_notification_text_puck)
                }
            )
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (settings.showNotificationControls) {
            val views = RemoteViews(packageName, R.layout.notification_rotation)
            views.setTextViewText(
                R.id.notif_title,
                getString(R.string.service_notification_title, settings.activeAngle.displayLabel)
            )
            views.setTextViewText(
                R.id.btn_notif_puck,
                getString(
                    if (settings.isPuckSnoozed) R.string.notification_action_show_puck
                    else R.string.notification_action_hide_puck
                )
            )
            views.setOnClickPendingIntent(R.id.btn_notif_twist, twistPending)
            views.setOnClickPendingIntent(R.id.btn_notif_puck, puckPending)

            val chipMap = listOf(
                R.id.btn_angle_auto to ScreenAngle.AUTO,
                R.id.btn_angle_0 to ScreenAngle.PORTRAIT_0,
                R.id.btn_angle_90 to ScreenAngle.LANDSCAPE_90,
                R.id.btn_angle_180 to ScreenAngle.PORTRAIT_180,
                R.id.btn_angle_270 to ScreenAngle.LANDSCAPE_270
            )
            chipMap.forEachIndexed { index, (viewId, angle) ->
                val isActive = settings.activeAngle == angle
                views.setInt(
                    viewId,
                    "setBackgroundResource",
                    if (isActive) R.drawable.bg_notif_chip_active else R.drawable.bg_notif_chip
                )
                views.setTextColor(
                    viewId,
                    ContextCompat.getColor(
                        this,
                        if (isActive) R.color.notif_text_on_active else R.color.notif_text_primary
                    )
                )
                views.setOnClickPendingIntent(
                    viewId,
                    anglePendingIntent(200 + index, angle)
                )
            }
            builder.setCustomContentView(views)
            builder.setCustomBigContentView(views)
            builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
        } else {
            builder.addAction(0, getString(R.string.notification_action_twist), twistPending)
            builder.addAction(0, getString(R.string.notification_action_stop), stopPending)
        }

        return builder.build()
    }

    private fun servicePendingIntent(requestCode: Int, action: String): PendingIntent {
        val intent = Intent(this, RotationService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun anglePendingIntent(requestCode: Int, angle: ScreenAngle): PendingIntent {
        val intent = Intent(this, RotationService::class.java).apply {
            action = ACTION_SET_ANGLE
            putExtra(EXTRA_ANGLE, angle.name)
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification(currentSettings))
    }

    private fun startForegroundSafely(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun shutdownAndStop() {
        removeTwistOverlay()
        removeFloatingPuck()
        removeOrientationEnforcer()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun requestTileRefresh() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                TileService.requestListeningState(
                    this,
                    ComponentName(this, TwistTileService::class.java)
                )
            } catch (_: Exception) {
            }
        }
    }
}
