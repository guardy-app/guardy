package com.guardy.guardyapp.ui.maps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.guardy.guardyapp.model.EVENT
import com.guardy.guardyapp.model.UserLiveDataEvent

class ScreenReceiver(private val locationService: LocationService) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Log.d("EventTracking_ScreenReceiver", "ScreenReceiver onReceive. Action: ${intent.action}")
        when (intent.action) {
            Intent.ACTION_SCREEN_OFF -> {
                locationService.newEvent(epoch = System.currentTimeMillis(), UserLiveDataEvent(EVENT.SCREEN, "OFF", "Se apagó la pantalla"))
            }
            Intent.ACTION_SCREEN_ON -> {
                locationService.newEvent(epoch = System.currentTimeMillis(), UserLiveDataEvent(EVENT.SCREEN, "ON", "Se encendió la pantalla"))
            }
            Intent.ACTION_USER_PRESENT -> {
                locationService.newEvent(epoch = System.currentTimeMillis(), UserLiveDataEvent(EVENT.SCREEN, "UNLOCKED", "Se desbloqueó el dispositivo"))
            }
        }
    }

}
