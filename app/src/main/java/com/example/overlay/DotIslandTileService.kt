package com.example.overlay

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.DotIslandApplication
import com.example.R
import com.example.core.system.PermissionsChecker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DotIslandTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val app = application as DotIslandApplication
            val prefs = app.preferencesRepository.preferencesFlow.first()
            val canOverlay = PermissionsChecker.snapshot(this@DotIslandTileService).anyOverlayReady
            updateTileUi(active = prefs.islandEnabled && canOverlay, hasOverlay = canOverlay)
        }
    }

    override fun onClick() {
        super.onClick()
        val app = application as DotIslandApplication
        val snap = PermissionsChecker.snapshot(this)
        val canOverlay = snap.anyOverlayReady
        if (!canOverlay) {
            val targetIntent = PermissionsChecker.accessibilitySettingsIntent()
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val pendingIntent = android.app.PendingIntent.getActivity(
                        this,
                        0,
                        targetIntent,
                        android.app.PendingIntent.FLAG_IMMUTABLE,
                    )
                    startActivityAndCollapse(pendingIntent)
                } else {
                    launchLegacySettingsAndCollapse(targetIntent)
                }
            }
            return
        }

        scope.launch {
            val current = app.preferencesRepository.preferencesFlow.first()
            val nextEnabled = !current.islandEnabled
            app.preferencesRepository.update { it.copy(islandEnabled = nextEnabled) }
            app.syncOverlayService(nextEnabled)
            updateTileUi(active = nextEnabled, hasOverlay = true)
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun launchLegacySettingsAndCollapse(intent: Intent) {
        startActivityAndCollapse(intent)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun updateTileUi(active: Boolean, hasOverlay: Boolean) {
        val tile = qsTile ?: return
        tile.label = getString(R.string.app_name)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_dot_island_status)
        if (!hasOverlay) {
            tile.state = Tile.STATE_INACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "Sin permiso"
            }
        } else {
            tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = if (active) "Activo" else "En pausa"
            }
        }
        tile.updateTile()
    }
}
