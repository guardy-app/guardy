package com.guardy.guardyapp.ui.maps

import android.util.Log
import com.google.android.gms.maps.model.LatLng
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.RoutineSafeLocation
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Timer
import java.util.TimerTask

class MapRepository(private val locationService: LocationService) {
    private val allLocationsCurrent: MutableList<UserLiveData> = mutableListOf()
    private val allLocations: MutableList<UserLiveData> = mutableListOf()
    private lateinit var timer : Timer
    var routineSafeLocation : RoutineSafeLocation? = null

    fun triggerLocation(frequency: Long) {
        Log.d("LocationTracking", "triggerLocation")
        timer = Timer()
        val scope = CoroutineScope(Dispatchers.Default)
        timer.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                scope.launch {
                    sendLocationListToBackend()
                }
            }
        }, 5, frequency * 60 * 1000)
    }
    fun stopTrigger(){
        Log.d("LocationTracking", "stopTrigger")
        timer.cancel()
    }

    fun addCurrentLocation(location : UserLiveData){
        allLocationsCurrent.add(location)
    }

    private fun isLastLocationInBound(): Boolean {
        Log.d("LocationTracking", "isLastLocationInBound. routineSafeLocation: $routineSafeLocation")
        if (routineSafeLocation != null) {
            val lastLocation = allLocationsCurrent.last()
            return routineSafeLocation!!.isPointWithinRange(LatLng(lastLocation.latitude, lastLocation.longitude))
        }
        return false
    }


    private suspend fun sendLocationListToBackend() {
        Log.d("LocationTracking", "sendLocationListToBackend")
        try {
            var sendOutOfBound = false
            if (routineSafeLocation != null) {
                sendOutOfBound = !isLastLocationInBound()
            }

            Log.d("LocationTracking", "sendOutOfBound: $sendOutOfBound")
            val response = if (sendOutOfBound) {
                ServerApi.retrofitService.postLocationListOutOfBound(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }", allLocationsCurrent)
            } else {
                ServerApi.retrofitService.postLocationList(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }", allLocationsCurrent)
            }

            if (response.isSuccessful) {
                if (sendOutOfBound){
                    locationService.triggerAlarmOnDB()
                }
                allLocations.addAll(allLocationsCurrent)
                allLocationsCurrent.clear()
            } else {
                Log.d("LocationTracking", "Error sending location list to backend: ${response.errorBody()}")
            }
        } catch (e: Exception) {
            Log.d("LocationTracking", "Exception send list location to backend: ${e.message}")
            e.printStackTrace()
        }
    }

}