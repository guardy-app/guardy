package com.guardy.guardyapp.ui.maps

import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.network.Location.LocationRequest
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch
import java.util.Timer
import java.util.TimerTask

class MapViewModel : ViewModel(){

    /*val allLocations: MutableList<UserLiveData> = mutableListOf()

    private val _saveLocationStatus = MutableLiveData<GuardyTransactionResult<UserLiveData>>()
    val saveLocationStatus: MutableLiveData<GuardyTransactionResult<UserLiveData>> get() = _saveLocationStatus
    val timer = Timer()

    fun saveLocation(liveData : UserLiveData){
        allLocations.add(liveData)
        saveLocationAndSendToBackend(liveData)

    }

    private fun saveLocationAndSendToBackend(liveData: UserLiveData) {
        _saveLocationStatus.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            try {
                val id = sendLocationListToBackend(liveData)
                Log.d("IDD:", "${id}")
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

    private suspend fun sendLocationListToBackend(liveData : UserLiveData): String? {
        if (TokenManager.getDebugMode()){
            return java.util.UUID.randomUUID().toString()
        }

        return try {
            val locationRequest = LocationRequest(
                "9e2c2189-e53c-4830-9284-d5e27c5af847",
                liveData.lat,
                liveData.long,
                liveData.time.toString(),
                "fc4b88d4-09ca-44eb-9afd-6b53eb4366db"
              )
            //16d42fc3-0579-4be6-8777-2d956a106544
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
    }*/
}