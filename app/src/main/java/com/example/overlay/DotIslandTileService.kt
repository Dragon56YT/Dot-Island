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
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class DotIslandTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val app = application as DotIslandApplication
            val prefs = app.preferencesRepository.preferencesFlow.first()
            val canOverlay = PermissionsChecker.snapshot(this@DotIslandTileService).anyOverlayReady
            updateTileUi(
                active = prefs.islandEnabled && canOverlay,
                hasOverlay = canOverlay,
                language = prefs.appLanguage,
            )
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
            var nextEnabled = false
            var lang = com.example.ui.i18n.AppLanguage.ENGLISH
            app.preferencesRepository.update { current ->
                nextEnabled = !current.islandEnabled
                lang = current.appLanguage
                current.copy(islandEnabled = nextEnabled)
            }
            withTimeoutOrNull(1_500L) {
                app.eventManager.preferences.first { it.islandEnabled == nextEnabled }
            }
            app.syncOverlayService(nextEnabled)
            updateTileUi(active = nextEnabled, hasOverlay = true, language = lang)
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

    private fun updateTileUi(
        active: Boolean,
        hasOverlay: Boolean,
        language: AppLanguage = AppLanguage.ENGLISH,
    ) {
        val tile = qsTile ?: return
        val strings = AppStringsCatalog.forLanguage(language).island
        tile.label = getString(R.string.app_name)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_dot_island_status)
        if (!hasOverlay) {
            tile.state = Tile.STATE_INACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = strings.tileNoPerm
            }
        } else {
            tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = if (active) strings.tileActive else strings.tilePaused
            }
        }
        tile.updateTile()
    }
}
