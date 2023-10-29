package com.guardy.guardyapp.ui.maps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.util.Log
import com.guardy.guardyapp.model.active_routine.EVENT
import com.guardy.guardyapp.model.active_routine.UserLiveDataEvent

class EventReceiver(private val locationService: LocationService) : BroadcastReceiver() {

    private var wasPreviouslyCharging: Boolean? = null

    override fun onReceive(context: Context, intent: Intent) {
        Log.d("EventTracking_ScreenReceiver", "ScreenReceiver onReceive. Action: ${intent.action}")
        val epoch = System.currentTimeMillis()
        when (intent.action) {
            Intent.ACTION_SCREEN_OFF -> {
                locationService.newEvent(epoch = epoch, UserLiveDataEvent(EVENT.SCREEN, "OFF", "Se apagó la pantalla"))
            }
            Intent.ACTION_SCREEN_ON -> {
                locationService.newEvent(epoch = epoch, UserLiveDataEvent(EVENT.SCREEN, "ON", "Se encendió la pantalla"))
            }
            Intent.ACTION_USER_PRESENT -> {
                locationService.newEvent(epoch = epoch, UserLiveDataEvent(EVENT.SCREEN, "UNLOCKED", "Se desbloqueó el dispositivo"))
            }
            Intent.ACTION_BATTERY_CHANGED -> handleBatteryStatus(epoch, intent)
        }
    }

    private fun handleBatteryStatus(epoch: Long, intent: Intent) {
        val level: Int = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale: Int = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val batteryPct: Float = level / scale.toFloat() * 100
        val batteryPctInt = batteryPct.toInt()

        locationService.currentBatteryLevel(batteryPctInt)

        val plugged: Int = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
        val isCurrentlyCharging = plugged != 0

        // Generate a new event if the charging status has changed or
        // if this is the first battery status update
        if (wasPreviouslyCharging == null || wasPreviouslyCharging != isCurrentlyCharging) {
            val chargingStatus = if (isCurrentlyCharging) "CHARGING" else "NOT_CHARGING"
            val eventData = if (isCurrentlyCharging) "Dispositivo cargando bateria." else "Dispositivo no cargando bateria."
            locationService.newEvent(epoch, UserLiveDataEvent(EVENT.BATTERY_CHARGING, chargingStatus, eventData))
        }

        wasPreviouslyCharging = isCurrentlyCharging  // Update the previous charging status

    }


}
