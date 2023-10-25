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

class LiveUserDataRepository(private val locationService: LocationService) {
    private val userLiveDataCurrent: MutableList<UserLiveData> = mutableListOf()
    private val alreadySentFiles: MutableList<String> = mutableListOf()

    private var timer = Timer()

    var routineSafeLocation: RoutineSafeLocation? = null
    var alarm: Alarm? = null

    fun triggerLocation(frequency: Long) {
        Log.d(TAG, "triggerLocation")
        val scope = CoroutineScope(Dispatchers.Default)
        timer.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                scope.launch {
                    sendUserLiveDataToBackend()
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


    private suspend fun sendUserLiveDataToBackend() {
        Log.d(TAG, "sendUserLiveDataToBackend")

        try {

            var isInBound = true
            if (routineSafeLocation != null) {
                isInBound = isLastLocationInBound()
            }

            Log.d(TAG, "isInBound: $isInBound")

            // Send main user live data and trigger alarm if success
            val userLiveDataToSend = userLiveDataCurrent.toList()

            Log.d(TAG, "Sending '${userLiveDataToSend.size}' UserLiveData instances")
            // Bucket the list into smaller lists of 10 elements each
            val userLiveDataToSendBuckets = userLiveDataToSend.chunked(10)
            var wasSucessfull = true
            userLiveDataToSendBuckets.forEach { bucket ->
                val userLiveDataSentSuccessfully = doSend(bucket, isInBound)
                wasSucessfull = wasSucessfull && userLiveDataSentSuccessfully
                if (userLiveDataSentSuccessfully) {
                    bucket.forEach { userLiveData ->
                        userLiveDataCurrent.remove(userLiveData)
                    }
                }
            }

            if (wasSucessfull) {
                if (!isInBound) {
                    locationService.triggerAlarmOnDB()
                }
                userLiveDataToSend.forEach { userLiveData ->
                    userLiveDataCurrent.remove(userLiveData)
                }
            }
            // TODO: ver que hacer si esto falla

            // Send special livedata with images
            val filesToSend = locationService.extraUserLiveDataToSend(alreadySentFiles)

            val extraFileToSend = mutableListOf<UserLiveData>()
            filesToSend.forEach { (_, userLiveData) ->
                extraFileToSend.add(userLiveData)
            }

            val fileSentSuccessfully = doSend(extraFileToSend, isInBound)
            if (fileSentSuccessfully) {
                filesToSend.forEach { (fileName, _) ->
                    alreadySentFiles.add(fileName)
                }
            }

        } catch (e: Exception) {
            Log.d(TAG, "Exception send list location to backend: ${e.message}")
            e.printStackTrace()
        }
    }

    private suspend fun doSend(
        userLiveDataToSend: List<UserLiveData>,
        isInBound: Boolean,
    ): Boolean {
        // Iterate over the list of alarm friends and send the location to each one
        // TODO: esto esta horrible, habria que moverse a tratar con excepciones y no con un booleano
        var wasSuccess = true
        alarm!!.friendIdToPublicKey.forEach { (id, publicKey) ->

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
                wasSuccess = false
            }
        }
        return wasSuccess
    }


    companion object {
        private const val TAG = LocationService.TAG + "_MapRepository"
    }

}