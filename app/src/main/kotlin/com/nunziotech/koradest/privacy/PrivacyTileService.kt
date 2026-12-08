package com.nunziotech.koradest.privacy

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.widget.KoradestWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PrivacyTileService : TileService() {

    @Inject
    lateinit var settings: SettingsRepository

    private var scope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        val activeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scope = it }
        activeScope.launch {
            val hidden = runCatching { settings.observe().first().hideAmounts }.getOrDefault(false)
            updateTile(hidden)
        }
    }

    override fun onClick() {
        super.onClick()
        val activeScope = scope ?: CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scope = it }
        activeScope.launch {
            var nextHidden = false
            runCatching {
                settings.update { current ->
                    nextHidden = !current.hideAmounts
                    current.copy(hideAmounts = nextHidden)
                }
            }
            updateTile(nextHidden)
            KoradestWidgetProvider.refreshAll(applicationContext)
        }
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
        super.onStopListening()
    }

    private fun updateTile(hidden: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (hidden) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.qs_privacy_tile_label)
        tile.subtitle = getString(
            if (hidden) R.string.qs_privacy_tile_on else R.string.qs_privacy_tile_off,
        )
        tile.updateTile()
    }
}
