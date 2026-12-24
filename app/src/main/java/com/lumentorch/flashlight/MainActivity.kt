package com.lumentorch.flashlight

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumentorch.flashlight.ui.FlashlightScreen
import com.lumentorch.flashlight.ui.theme.LumenTorchTheme

class MainActivity : ComponentActivity() {

    private val viewModel: FlashlightViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(state.mode, state.isActive, state.screenBrightness) {
                val isScreenLightOn = state.mode == LightMode.SCREEN && state.isActive
                val layoutParams = window.attributes
                layoutParams.screenBrightness = if (isScreenLightOn) {
                    state.screenBrightness.coerceIn(0.15f, 1f)
                } else {
                    WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
                window.attributes = layoutParams

                val shouldKeepScreenOn = state.isActive && state.mode != LightMode.TORCH
                if (shouldKeepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LumenTorchTheme {
                FlashlightScreen(
                    state = state,
                    onTogglePower = viewModel::togglePower,
                    onSelectMode = viewModel::selectMode,
                    onBrightnessChange = viewModel::setBrightnessLevel,
                    onStrobeHzChange = viewModel::setStrobeHz,
                    onSelectScreenColor = viewModel::selectScreenColor,
                    onScreenBrightnessChange = viewModel::setScreenBrightness,
                    onToggleScreenControls = viewModel::toggleScreenControls,
                    onSelectAutoOffMinutes = viewModel::setAutoOffMinutes,
                    onStopScreenLight = viewModel::stopAll
                )
            }
        }
    }
}
