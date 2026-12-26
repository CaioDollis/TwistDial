package com.example.service

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.R

class TwistTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivityAndCollapseCompat(intent)
            return
        }
        RotationService.openTwistOverlay(this)
        syncTileState()
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        val hasOverlay = Settings.canDrawOverlays(this)
        tile.label = getString(R.string.qs_tile_label)
        tile.state = when {
            !hasOverlay -> Tile.STATE_UNAVAILABLE
            RotationService.isRunning -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                !hasOverlay -> getString(R.string.qs_tile_subtitle_permission)
                RotationService.isRunning -> getString(R.string.qs_tile_subtitle_active)
                else -> getString(R.string.qs_tile_subtitle_inactive)
            }
        }
        tile.updateTile()
    }

    @Suppress("DEPRECATION")
    private fun startActivityAndCollapseCompat(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = android.app.PendingIntent.getActivity(
                this,
                301,
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pending)
        } else {
            startActivityAndCollapse(intent)
        }
    }
}
