package com.guardy.guardyapp.ui.maps

import android.util.Log
import com.google.android.gms.maps.model.LatLng
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.Alarm
import com.guardy.guardyapp.model.RoutineSafeLocation
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.routines.EncryptedUserLiveDataPost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Timer
import java.util.TimerTask

class MapRepository(private val locationService: LocationService) {
    private val userLiveDataCurrent: MutableList<UserLiveData> = mutableListOf()
    private val userLiveDataAll: MutableList<UserLiveData> = mutableListOf()
    private var timer = Timer()

    var routineSafeLocation: RoutineSafeLocation? = null
    var alarm: Alarm? = null

    fun triggerLocation(frequency: Long) {
        Log.d(TAG, "triggerLocation")
        val scope = CoroutineScope(Dispatchers.Default)
        timer.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                scope.launch {
                    sendLocationListToBackend()
                }
            }
        }, 5, frequency * 60 * 1000)
    }

    fun stopTrigger() {
        Log.d(TAG, "stopTrigger")
        timer.cancel()
    }

    fun addCurrentLocation(location: UserLiveData) {
        userLiveDataCurrent.add(location)
    }

    private fun isLastLocationInBound(): Boolean {
        Log.d(TAG, "isLastLocationInBound. routineSafeLocation: $routineSafeLocation")
        if (routineSafeLocation != null) {
            val lastLocation = userLiveDataCurrent.last()
            return routineSafeLocation!!.isPointWithinRange(
                LatLng(
                    lastLocation.latitude,
                    lastLocation.longitude
                )
            )
        }
        return false
    }


    private suspend fun sendLocationListToBackend() {
        Log.d(TAG, "sendLocationListToBackend")
        var wasSuccess = true

        try {

            var isInBound = true
            if (routineSafeLocation != null) {
                isInBound = isLastLocationInBound()
            }

            Log.d(TAG, "isInBound: $isInBound")

            val userLiveDataToSend = userLiveDataCurrent.toList()
            Log.d(TAG, "Sending '${userLiveDataToSend.size}' UserLiveData instances. locationToSend: $userLiveDataToSend")

            // Iterate over the list of alarm friends and send the location to each one
            alarm?.friendIdToPublicKey?.forEach { (id, publicKey) ->

                val request = EncryptedUserLiveDataPost.create(
                    alarm!!.alarmId,
                    id,
                    userLiveDataToSend,
                    publicKey,
                    isInBound
                )

                val response = ServerApi.retrofitService.postAlarmUserLiveData(
                    "Bearer ${TokenManager.getToken().toString()}",
                    request
                )

                if (!response.isSuccessful) {
                    Log.d(TAG, "Error sending location list to backend: ${response.errorBody()}")
                    wasSuccess = false
                }
            }

            if (wasSuccess) {
                if (!isInBound) {
                    locationService.triggerAlarmOnDB()
                }
                userLiveDataAll.addAll(userLiveDataToSend)

                userLiveDataToSend.forEach { userLiveData ->
                    userLiveDataCurrent.remove(userLiveData)
                }
            }

        } catch (e: Exception) {
            Log.d(TAG, "Exception send list location to backend: ${e.message}")
            e.printStackTrace()
        }
    }

    companion object {
        private const val TAG = LocationService.TAG + "_MapRepository"
    }

}