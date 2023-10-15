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

class MapRepository {
    val allLocationsCurrent: MutableList<UserLiveData> = mutableListOf()
    val allLocations: MutableList<UserLiveData> = mutableListOf()
    lateinit var timer : Timer
    var routineSafeLocation : RoutineSafeLocation? = null

    fun triggerLocation(frequency: Long) {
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
        timer.cancel()
    }

    fun addCurrentLocation(location : UserLiveData){
        allLocationsCurrent.add(location)
    }

    fun isLastLocationInBound(): Boolean {
        if (routineSafeLocation != null) {
            val lastLocation = allLocationsCurrent.last()
            return routineSafeLocation!!.isPointWithinRange(LatLng(lastLocation.latitude, lastLocation.longitude))
        }
        return false
    }


    private suspend fun sendLocationListToBackend() {
        try {
            var sendOutOfBound = false
            if (routineSafeLocation != null) {
                sendOutOfBound = !isLastLocationInBound()
            }



            Log.d("LocationViewModelToBackend", "locationRequest")
            val response =
                ServerApi.retrofitService.postLocationList(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }", allLocationsCurrent)
            if (response.isSuccessful) {
                allLocations.addAll(allLocationsCurrent)
                allLocationsCurrent.clear()
            } else {
                Log.d("AllLocationsViewModel", "Error sending location list to backend: ${response.errorBody()}")
            }
        } catch (e: Exception) {
            Log.d("AllLocationsViewModel", "Exception send list location to backend: ${e.message}")
            e.printStackTrace()
        }
    }

}