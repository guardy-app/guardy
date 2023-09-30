package com.guardy.guardyapp.ui.maps

import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.LiveData
import com.guardy.guardyapp.network.Location.LocationListRequest
import com.guardy.guardyapp.network.Location.LocationRequest
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch
import java.net.IDN
import java.time.LocalDateTime
import java.util.Timer
import java.util.TimerTask

class MapViewModel : ViewModel(){

    val allLocations: MutableList<LiveData> = mutableListOf()

    private val _saveLocationStatus = MutableLiveData<GuardyTransactionResult<LiveData>>()
    val saveLocationStatus: MutableLiveData<GuardyTransactionResult<LiveData>> get() = _saveLocationStatus
    val timer = Timer()

    fun saveLocation(liveData : LiveData){
        allLocations.add(liveData)
        saveLocationAndSendToBackend(liveData)

    }

    private fun saveLocationAndSendToBackend(liveData: LiveData) {
        _saveLocationStatus.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            try {
                val id = sendLocationListToBackend(liveData)
                Log.d("IDD:", "${id}%")
                if (id != null) {

                    _saveLocationStatus.value = GuardyTransactionResult.Success(liveData)
                } else {
                    _saveLocationStatus.value = GuardyTransactionResult.Error(Exception("Failed to get ID from backend"))
                }
            } catch (e: Exception) {
                _saveLocationStatus.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }
    }

    fun triggerLocation(frecuency: Long) {
        // Programar una tarea para ejecutarse cada frecuency minutos
        timer.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                //sendLocationListToBackend()
            }
        }, 0, frecuency * 60 * 1000) // Le configuramos la frecuencia por parametro

        // Mantener el programa en ejecución para que el temporizador funcione
        //Thread.sleep(5 * 60 * 1000 * 10) // Esto mantiene el programa en ejecución durante 50 minutos
    }
    fun stopTrigger(){
        timer.cancel()
    }

    private suspend fun sendLocationListToBackend(liveData : LiveData): String? {
        if (TokenManager.getDebugMode()){
            return java.util.UUID.randomUUID().toString()
        }

        return try {
            val locationRequest = LocationRequest(
                "123456",
                liveData.lat,
                liveData.long,
                liveData.time,
                "123456798"
              )
            Log.d("LocationViewModelToBackend", "$locationRequest")

            val response =
                ServerApi.retrofitService.postLocation(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }", locationRequest)

            if (response.isSuccessful) {
                response.body()!!.id
            } else {
                Log.d("AllLocationsViewModel", "Error sending location list to backend: ${response.errorBody()}")
                null
            }

        } catch (e: Exception) {
            Log.d("AllLocationsViewModel", "Exception send list location to backend: ${e.message}")
            e.printStackTrace()
            null
        }

    }

}