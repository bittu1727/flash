package com.example.hardware

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticController(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager =
            context.applicationContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun pulse(durationMs: Long, amplitude: Int = 180) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createOneShot(
                    durationMs.coerceAtLeast(15L),
                    amplitude.coerceIn(1, 255)
                )
                v.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs.coerceAtLeast(15L))
            }
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    fun confirmToggle(active: Boolean) {
        pulse(durationMs = if (active) 65L else 35L, amplitude = if (active) 220 else 140)
    }

    fun tick() {
        pulse(durationMs = 20L, amplitude = 110)
    }
}
