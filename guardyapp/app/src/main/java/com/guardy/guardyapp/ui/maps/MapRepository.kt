package com.guardy.guardyapp.ui.maps

import android.util.Log
import androidx.lifecycle.MutableLiveData
import com.google.android.gms.location.LocationRequest
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Timer
import java.util.TimerTask

object MapRepository {
    val allLocationsCurrent: MutableList<UserLiveData> = mutableListOf()
    val allLocations: MutableList<UserLiveData> = mutableListOf()
    lateinit var timer : Timer

    fun triggerLocation(frecuency: Long) {
        timer = Timer()
        val scope = CoroutineScope(Dispatchers.Default)
        timer.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                scope.launch {
                    sendLocationListToBackend()
                }
            }
        }, 5, frecuency * 60 * 1000)
    }
    fun stopTrigger(){
        timer.cancel()
    }

    fun addCurrentLocation(ubicacion : UserLiveData){
        allLocationsCurrent.add(ubicacion)
    }

    private suspend fun sendLocationListToBackend() {
        try {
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