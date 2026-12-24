package com.lumentorch.flashlight

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Wraps Camera2 torch control with Android 13+ variable brightness support
 * and live state sync via [CameraManager.TorchCallback].
 */
class TorchController(context: Context) {

    private val cameraManager: CameraManager =
        context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    private val cameraId: String? = findTorchCameraId()

    val hasFlashHardware: Boolean = cameraId != null

    val maxStrengthLevel: Int = readMaxStrengthLevel()
    val defaultStrengthLevel: Int = readDefaultStrengthLevel()
    val supportsVariableBrightness: Boolean = maxStrengthLevel > 1

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _isTorchAvailable = MutableStateFlow(hasFlashHardware)
    val isTorchAvailable: StateFlow<Boolean> = _isTorchAvailable.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val callbackHandler = Handler(Looper.getMainLooper())
    private var callbackRegistered = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id == cameraId) {
                _isTorchOn.value = enabled
                _isTorchAvailable.value = true
                if (enabled) {
                    _errorMessage.value = null
                }
            }
        }

        override fun onTorchModeUnavailable(id: String) {
            if (id == cameraId) {
                _isTorchOn.value = false
                _isTorchAvailable.value = false
            }
        }
    }

    init {
        if (cameraId != null) {
            try {
                cameraManager.registerTorchCallback(torchCallback, callbackHandler)
                callbackRegistered = true
            } catch (_: Exception) {
                callbackRegistered = false
            }
        }
    }

    fun setTorch(enabled: Boolean, strengthLevel: Int = defaultStrengthLevel): Boolean {
        val id = cameraId ?: run {
            _errorMessage.value = "No camera flash detected. Try Screen Light mode."
            return false
        }

        return try {
            if (enabled) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && supportsVariableBrightness) {
                    val clamped = strengthLevel.coerceIn(1, maxStrengthLevel)
                    cameraManager.turnOnTorchWithStrengthLevel(id, clamped)
                } else {
                    cameraManager.setTorchMode(id, true)
                }
            } else {
                cameraManager.setTorchMode(id, false)
            }
            _isTorchOn.value = enabled
            _errorMessage.value = null
            true
        } catch (e: CameraAccessException) {
            _errorMessage.value = when (e.reason) {
                CameraAccessException.CAMERA_IN_USE -> "Flash is currently in use by another app."
                CameraAccessException.CAMERA_DISCONNECTED -> "Camera flash is temporarily unavailable."
                else -> "Unable to access camera flash."
            }
            false
        } catch (_: IllegalArgumentException) {
            // Fallback for devices that report variable strength but reject the level
            if (enabled) {
                try {
                    cameraManager.setTorchMode(id, true)
                    _isTorchOn.value = true
                    _errorMessage.value = null
                    return true
                } catch (_: Exception) {
                    // Fall through to failure
                }
            }
            _errorMessage.value = "Flash brightness level is not supported on this device."
            false
        } catch (_: SecurityException) {
            _errorMessage.value = "Camera flash access was denied."
            false
        }
    }

    fun release() {
        if (callbackRegistered) {
            try {
                cameraManager.unregisterTorchCallback(torchCallback)
            } catch (_: Exception) {
                // Ignore cleanup failure
            }
            callbackRegistered = false
        }
    }

    private fun findTorchCameraId(): String? {
        return try {
            var fallbackId: String? = null
            for (id in cameraManager.cameraIdList) {
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                if (!hasFlash) continue
                val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
                if (lensFacing == CameraCharacteristics.LENS_FACING_BACK) {
                    return id
                }
                if (fallbackId == null) {
                    fallbackId = id
                }
            }
            fallbackId
        } catch (_: Exception) {
            null
        }
    }

    private fun readMaxStrengthLevel(): Int {
        val id = cameraId ?: return 1
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return 1
        return try {
            val chars = cameraManager.getCameraCharacteristics(id)
            (chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1).coerceAtLeast(1)
        } catch (_: Exception) {
            1
        }
    }

    private fun readDefaultStrengthLevel(): Int {
        val id = cameraId ?: return 1
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return 1
        return try {
            val chars = cameraManager.getCameraCharacteristics(id)
            (chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_DEFAULT_LEVEL) ?: maxStrengthLevel)
                .coerceIn(1, maxStrengthLevel)
        } catch (_: Exception) {
            maxStrengthLevel
        }
    }
}
