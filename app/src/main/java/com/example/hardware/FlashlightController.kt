package com.example.hardware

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

data class HardwareFlashStatus(
    val hasHardwareFlash: Boolean = false,
    val maxStrengthLevel: Int = 1,
    val isCameraBusy: Boolean = false,
    val isHardwareTorchOn: Boolean = false
)

class FlashlightController(context: Context) {

    private val cameraManager: CameraManager? =
        context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val flashCameraId: String?
    private val maxTorchStrength: Int

    private val _status = MutableStateFlow(HardwareFlashStatus())
    val status: StateFlow<HardwareFlashStatus> = _status.asStateFlow()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == flashCameraId) {
                _status.value = _status.value.copy(
                    isCameraBusy = true,
                    isHardwareTorchOn = false
                )
            }
        }

        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == flashCameraId) {
                _status.value = _status.value.copy(
                    isCameraBusy = false,
                    isHardwareTorchOn = enabled
                )
            }
        }
    }

    init {
        val detected = findFlashCamera()
        flashCameraId = detected.first
        maxTorchStrength = detected.second
        _status.value = HardwareFlashStatus(
            hasHardwareFlash = flashCameraId != null,
            maxStrengthLevel = maxTorchStrength,
            isCameraBusy = false,
            isHardwareTorchOn = false
        )
        if (flashCameraId != null) {
            try {
                cameraManager?.registerTorchCallback(
                    torchCallback,
                    Handler(Looper.getMainLooper())
                )
            } catch (_: Exception) {
                // Ignore callback registration failure on constrained virtual devices
            }
        }
    }

    private fun findFlashCamera(): Pair<String?, Int> {
        val manager = cameraManager ?: return null to 1
        return try {
            var fallbackId: String? = null
            var fallbackMaxStrength = 1

            for (id in manager.cameraIdList) {
                val characteristics = manager.getCameraCharacteristics(id)
                val hasFlash =
                    characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                if (!hasFlash) continue

                val strength = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    (characteristics.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL)
                        ?: 1).coerceAtLeast(1)
                } else {
                    1
                }

                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_BACK) {
                    return id to strength
                }
                if (fallbackId == null) {
                    fallbackId = id
                    fallbackMaxStrength = strength
                }
            }
            fallbackId to fallbackMaxStrength
        } catch (_: Exception) {
            null to 1
        }
    }

    fun setTorch(enabled: Boolean, strengthLevel: Int = maxTorchStrength): Boolean {
        val manager = cameraManager ?: return false
        val id = flashCameraId ?: return false
        return try {
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxTorchStrength > 1) {
                val clamped = strengthLevel.coerceIn(1, maxTorchStrength)
                manager.turnOnTorchWithStrengthLevel(id, clamped)
            } else {
                manager.setTorchMode(id, enabled)
            }
            _status.value = _status.value.copy(
                isCameraBusy = false,
                isHardwareTorchOn = enabled
            )
            true
        } catch (e: CameraAccessException) {
            val busy = e.reason == CameraAccessException.CAMERA_IN_USE ||
                e.reason == CameraAccessException.MAX_CAMERAS_IN_USE
            _status.value = _status.value.copy(
                isCameraBusy = busy,
                isHardwareTorchOn = false
            )
            false
        } catch (_: Exception) {
            false
        }
    }

    fun turnOff() {
        setTorch(enabled = false)
    }

    fun release() {
        turnOff()
        try {
            cameraManager?.unregisterTorchCallback(torchCallback)
        } catch (_: Exception) {
            // Safe ignore
        }
    }
}
