package com.infer.adguardhome.system.tile

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.infer.adguardhome.data.repository.AdGuardRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AdGuardQuickTileService : TileService() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface TileEntryPoint {
        fun repository(): AdGuardRepository
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun repo(): AdGuardRepository =
        EntryPointAccessors.fromApplication(applicationContext, TileEntryPoint::class.java).repository()

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val status = repo().getStatus().getOrNull()
            updateTileUi(status?.protectionEnabled)
        }
    }

    override fun onClick() {
        super.onClick()
        val currentlyActive = qsTile?.state == Tile.STATE_ACTIVE
        val target = !currentlyActive
        updateTileUi(target)
        scope.launch {
            val result = repo().setProtection(enabled = target)
            if (result.isFailure) {
                updateTileUi(currentlyActive)
            } else {
                val refreshed = repo().getStatus().getOrNull()
                updateTileUi(refreshed?.protectionEnabled ?: target)
            }
        }
    }

    private fun updateTileUi(enabled: Boolean?) {
        val tile = qsTile ?: return
        tile.state = when (enabled) {
            true -> Tile.STATE_ACTIVE
            false -> Tile.STATE_INACTIVE
            null -> Tile.STATE_UNAVAILABLE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when (enabled) {
                true -> "Активна"
                false -> "Выключена"
                null -> "Нет связи"
            }
        }
        tile.updateTile()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
