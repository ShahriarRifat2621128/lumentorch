package com.lumentorch.flashlight

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

enum class LightMode(val label: String) {
    TORCH("Torch"),
    STROBE("Strobe"),
    SOS("SOS"),
    SCREEN("Screen")
}

enum class ScreenColorPreset(val label: String, val color: Color) {
    WARM_WHITE("Warm", Color(0xFFFFF1D6)),
    COOL_WHITE("White", Color(0xFFFFFFFF)),
    RED("Red", Color(0xFFFF2D2D)),
    AMBER("Amber", Color(0xFFFFA726)),
    CYAN("Cyan", Color(0xFF26E3FF)),
    GREEN("Green", Color(0xFF2EE67D))
}

data class FlashlightUiState(
    val mode: LightMode = LightMode.TORCH,
    val isActive: Boolean = false,
    val isTorchLit: Boolean = false,
    val hasFlashHardware: Boolean = true,
    val isTorchAvailable: Boolean = true,
    val supportsVariableBrightness: Boolean = false,
    val brightnessLevel: Int = 1,
    val maxBrightnessLevel: Int = 1,
    val strobeHz: Int = 6,
    val sosPhaseIndex: Int = -1,
    val screenColor: ScreenColorPreset = ScreenColorPreset.WARM_WHITE,
    val screenBrightness: Float = 1f,
    val screenControlsHidden: Boolean = false,
    val autoOffMinutes: Int = 0,
    val remainingSeconds: Int = 0,
    val errorMessage: String? = null
)

class FlashlightViewModel(application: Application) : AndroidViewModel(application) {

    private val torchController = TorchController(application)

    private val _uiState = MutableStateFlow(
        FlashlightUiState(
            hasFlashHardware = torchController.hasFlashHardware,
            isTorchAvailable = torchController.isTorchAvailable.value,
            supportsVariableBrightness = torchController.supportsVariableBrightness,
            brightnessLevel = torchController.defaultStrengthLevel,
            maxBrightnessLevel = torchController.maxStrengthLevel
        )
    )
    val uiState: StateFlow<FlashlightUiState> = _uiState.asStateFlow()

    private var patternJob: Job? = null
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            torchController.isTorchOn.collect { lit ->
                val stateBefore = _uiState.value
                _uiState.update { state ->
                    val syncedActive = when (state.mode) {
                        LightMode.TORCH -> lit
                        else -> state.isActive
                    }
                    state.copy(isTorchLit = lit, isActive = syncedActive)
                }
                if (stateBefore.mode == LightMode.TORCH && !lit) {
                    cancelAutoOffTimer()
                }
            }
        }
        viewModelScope.launch {
            torchController.isTorchAvailable.collect { available ->
                _uiState.update { it.copy(isTorchAvailable = available) }
            }
        }
        viewModelScope.launch {
            torchController.errorMessage.collect { error ->
                _uiState.update { it.copy(errorMessage = error) }
            }
        }
    }

    fun selectMode(newMode: LightMode) {
        val current = _uiState.value
        if (current.mode == newMode) return

        stopPatternAndTimer()
        if (newMode != LightMode.TORCH && torchController.isTorchOn.value) {
            torchController.setTorch(false)
        }

        _uiState.update {
            it.copy(
                mode = newMode,
                isActive = if (newMode == LightMode.TORCH) torchController.isTorchOn.value else false,
                sosPhaseIndex = -1,
                screenControlsHidden = false,
                remainingSeconds = 0,
                errorMessage = null
            )
        }
    }

    fun togglePower() {
        val state = _uiState.value
        when (state.mode) {
            LightMode.TORCH -> {
                val turnOn = !state.isActive
                val ok = torchController.setTorch(turnOn, state.brightnessLevel)
                if (ok) {
                    _uiState.update { it.copy(isActive = turnOn) }
                    if (turnOn && state.autoOffMinutes > 0) {
                        startAutoOffTimer(state.autoOffMinutes)
                    } else {
                        cancelAutoOffTimer()
                    }
                }
            }

            LightMode.STROBE -> {
                if (state.isActive) {
                    stopAll()
                } else {
                    startStrobe()
                }
            }

            LightMode.SOS -> {
                if (state.isActive) {
                    stopAll()
                } else {
                    startSos()
                }
            }

            LightMode.SCREEN -> {
                val turnOn = !state.isActive
                _uiState.update {
                    it.copy(
                        isActive = turnOn,
                        screenControlsHidden = false
                    )
                }
                if (turnOn && state.autoOffMinutes > 0) {
                    startAutoOffTimer(state.autoOffMinutes)
                } else {
                    cancelAutoOffTimer()
                }
            }
        }
    }

    fun setBrightnessLevel(level: Int) {
        val max = _uiState.value.maxBrightnessLevel
        val clamped = level.coerceIn(1, max)
        _uiState.update { it.copy(brightnessLevel = clamped) }
        val state = _uiState.value
        if (state.mode == LightMode.TORCH && state.isActive && state.supportsVariableBrightness) {
            torchController.setTorch(true, clamped)
        }
    }

    fun setStrobeHz(hz: Int) {
        val clamped = hz.coerceIn(1, 15)
        _uiState.update { it.copy(strobeHz = clamped) }
    }

    fun selectScreenColor(preset: ScreenColorPreset) {
        _uiState.update { it.copy(screenColor = preset) }
    }

    fun setScreenBrightness(value: Float) {
        _uiState.update { it.copy(screenBrightness = value.coerceIn(0.15f, 1f)) }
    }

    fun toggleScreenControls() {
        _uiState.update { it.copy(screenControlsHidden = !it.screenControlsHidden) }
    }

    fun setAutoOffMinutes(minutes: Int) {
        _uiState.update { it.copy(autoOffMinutes = minutes) }
        if (minutes <= 0) {
            cancelAutoOffTimer()
        } else if (_uiState.value.isActive) {
            startAutoOffTimer(minutes)
        }
    }

    fun stopAll() {
        stopPatternAndTimer()
        if (torchController.isTorchOn.value) {
            torchController.setTorch(false)
        }
        _uiState.update {
            it.copy(
                isActive = false,
                sosPhaseIndex = -1,
                screenControlsHidden = false,
                remainingSeconds = 0
            )
        }
    }

    private fun startStrobe() {
        if (!torchController.hasFlashHardware) {
            _uiState.update {
                it.copy(errorMessage = "No camera flash detected. Try Screen Light mode.")
            }
            return
        }
        stopPatternAndTimer()
        _uiState.update { it.copy(isActive = true, errorMessage = null) }
        if (_uiState.value.autoOffMinutes > 0) {
            startAutoOffTimer(_uiState.value.autoOffMinutes)
        }

        patternJob = viewModelScope.launch {
            var lit = true
            try {
                while (isActive) {
                    val state = _uiState.value
                    val halfPeriodMs = (500.0 / state.strobeHz.coerceIn(1, 15)).roundToLong()
                        .coerceAtLeast(33L)
                    if (!torchController.setTorch(lit, state.brightnessLevel)) {
                        _uiState.update { it.copy(isActive = false) }
                        break
                    }
                    lit = !lit
                    delay(halfPeriodMs)
                }
            } finally {
                torchController.setTorch(false)
            }
        }
    }

    private fun startSos() {
        if (!torchController.hasFlashHardware) {
            _uiState.update {
                it.copy(errorMessage = "No camera flash detected. Try Screen Light mode.")
            }
            return
        }
        stopPatternAndTimer()
        _uiState.update { it.copy(isActive = true, errorMessage = null, sosPhaseIndex = 0) }
        if (_uiState.value.autoOffMinutes > 0) {
            startAutoOffTimer(_uiState.value.autoOffMinutes)
        }

        // International Morse SOS: ... --- ...
        val dot = 200L
        val dash = 600L
        val gap = 200L
        val letterGap = 600L
        val wordGap = 1400L

        // Pair(durationMs, phaseIndex: 0=S, 1=O, 2=S, -1=pause)
        val steps = listOf(
            // S (...)
            Triple(true, dot, 0), Triple(false, gap, 0),
            Triple(true, dot, 0), Triple(false, gap, 0),
            Triple(true, dot, 0), Triple(false, letterGap, -1),
            // O (---)
            Triple(true, dash, 1), Triple(false, gap, 1),
            Triple(true, dash, 1), Triple(false, gap, 1),
            Triple(true, dash, 1), Triple(false, letterGap, -1),
            // S (...)
            Triple(true, dot, 2), Triple(false, gap, 2),
            Triple(true, dot, 2), Triple(false, gap, 2),
            Triple(true, dot, 2), Triple(false, wordGap, -1)
        )

        patternJob = viewModelScope.launch {
            try {
                while (isActive) {
                    for ((lit, durationMs, phase) in steps) {
                        if (!isActive) break
                        _uiState.update { it.copy(sosPhaseIndex = phase) }
                        if (!torchController.setTorch(lit, _uiState.value.brightnessLevel)) {
                            _uiState.update { it.copy(isActive = false, sosPhaseIndex = -1) }
                            return@launch
                        }
                        delay(durationMs)
                    }
                }
            } finally {
                torchController.setTorch(false)
                _uiState.update { it.copy(sosPhaseIndex = -1) }
            }
        }
    }

    private fun startAutoOffTimer(minutes: Int) {
        timerJob?.cancel()
        val totalSeconds = minutes * 60
        _uiState.update { it.copy(remainingSeconds = totalSeconds) }
        timerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining -= 1
                _uiState.update { it.copy(remainingSeconds = remaining) }
            }
            if (isActive && remaining <= 0) {
                stopAll()
            }
        }
    }

    private fun cancelAutoOffTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(remainingSeconds = 0) }
    }

    private fun stopPatternAndTimer() {
        patternJob?.cancel()
        patternJob = null
        cancelAutoOffTimer()
    }

    override fun onCleared() {
        patternJob?.cancel()
        timerJob?.cancel()
        // Keep steady torch on if user leaves the app intentionally, unless running strobe/SOS
        if (_uiState.value.mode == LightMode.STROBE || _uiState.value.mode == LightMode.SOS) {
            torchController.setTorch(false)
        }
        torchController.release()
        super.onCleared()
    }
}
