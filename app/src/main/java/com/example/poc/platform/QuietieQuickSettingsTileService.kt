package com.example.poc.platform

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.poc.data.QuietieLiveState
import com.example.poc.domain.EffectiveModeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Native Android Quick Settings Tile (QS-01) synced to QuietieStateStore.
 * Routine toggle runs without opening MainActivity; opens Health Check only on Check repair.
 */
class QuietieQuickSettingsTileService : TileService() {

    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        tileScope.launch {
            val coordinator = QuietiePocCoordinator(applicationContext)
            val state = coordinator.resolveAuthoritativeSurfaceState()
            applyTileState(state)
        }
    }

    override fun onClick() {
        super.onClick()
        tileScope.launch {
            val coordinator = QuietiePocCoordinator(applicationContext)
            val result = coordinator.toggleMode(source = "Quick Settings Tile")
            applyTileState(result.liveState)
            if (result.requiresHealthCheck) {
                val repairIntent = Intent(applicationContext, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(QuietieMiniWidgetProvider.EXTRA_OPEN_HEALTH_CHECK, true)
                }
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        val pi = PendingIntent.getActivity(
                            applicationContext,
                            9031,
                            repairIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        )
                        startActivityAndCollapse(pi)
                    } else {
                        @Suppress("DEPRECATION")
                        startActivityAndCollapse(repairIntent)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        tileScope.cancel()
        super.onDestroy()
    }

    private fun applyTileState(state: QuietieLiveState) {
        val tile = qsTile ?: return
        val copy = QuietieWidgetLocale.copyFor(applicationContext)
        val lang = runCatching {
            com.example.stagea.QuietieLanguage.valueOf(QuietieWidgetLocale.resolveLanguageCode(applicationContext))
        }.getOrDefault(com.example.stagea.QuietieLanguage.EN)
        tile.label = "Quietie"
        when (state.effectiveMode) {
            EffectiveModeState.QUIET -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val dur = state.manualOverrideDurationLabel?.let {
                        com.example.stagea.QuietieLocalization.durationLabel(it, lang)
                    }
                    tile.subtitle = dur ?: copy.quietShort
                }
            }
            EffectiveModeState.CHECK -> {
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = copy.checkShort
                }
            }
            EffectiveModeState.LIMITED -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = copy.limitedShort
                }
            }
            else -> {
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = copy.normalShort
                }
            }
        }
        tile.updateTile()
    }

    companion object {
        fun requestSync(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, QuietieQuickSettingsTileService::class.java),
                )
            }
        }
    }
}
