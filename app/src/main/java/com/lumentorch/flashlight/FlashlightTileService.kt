package com.lumentorch.flashlight

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android Quick Settings tile so the user can toggle the flashlight
 * from the notification shade without opening the app.
 */
class FlashlightTileService : TileService() {

    private var torchController: TorchController? = null
    private var scope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        val controller = TorchController(this)
        torchController = controller

        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = newScope

        newScope.launch {
            controller.isTorchOn.collect { isOn ->
                updateTile(isOn, controller.isTorchAvailable.value)
            }
        }
        newScope.launch {
            controller.isTorchAvailable.collect { available ->
                updateTile(controller.isTorchOn.value, available)
            }
        }
    }

    override fun onClick() {
        super.onClick()
        val existing = torchController
        val controller = existing ?: TorchController(this)
        if (!controller.hasFlashHardware) {
            updateTile(isOn = false, available = false)
            if (existing == null) controller.release()
            return
        }
        val next = !controller.isTorchOn.value
        controller.setTorch(next, controller.maxStrengthLevel)
        updateTile(isOn = next, available = controller.isTorchAvailable.value)
        if (existing == null) controller.release()
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
        torchController?.release()
        torchController = null
        super.onStopListening()
    }

    private fun updateTile(isOn: Boolean, available: Boolean) {
        val tile = qsTile ?: return
        tile.state = when {
            !available -> Tile.STATE_UNAVAILABLE
            isOn -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.label = getString(R.string.qs_tile_label)
        tile.updateTile()
    }
}
