package com.example.hardware

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BatteryMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val _batteryPercent = MutableStateFlow(readBatteryPercent(null))
    val batteryPercent: StateFlow<Int> = _batteryPercent.asStateFlow()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            _batteryPercent.value = readBatteryPercent(intent)
        }
    }

    private var registered = false

    init {
        try {
            val sticky = appContext.registerReceiver(
                receiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            registered = true
            if (sticky != null) {
                _batteryPercent.value = readBatteryPercent(sticky)
            }
        } catch (_: Exception) {
            registered = false
        }
    }

    private fun readBatteryPercent(intent: Intent?): Int {
        if (intent != null) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) {
                return ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
            }
        }
        val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val capacity = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        return if (capacity in 0..100) capacity else 100
    }

    fun release() {
        if (registered) {
            try {
                appContext.unregisterReceiver(receiver)
            } catch (_: Exception) {
                // Safe ignore
            } finally {
                registered = false
            }
        }
    }
}
