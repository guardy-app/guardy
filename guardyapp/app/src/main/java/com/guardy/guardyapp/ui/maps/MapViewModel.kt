package com.guardy.guardyapp.ui.maps

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.model.LiveData
import java.util.Timer
import java.util.TimerTask

class MapViewModel : ViewModel(){

    val allLocations: MutableList<LiveData> = mutableListOf()

    private val _saveLocationStatus = MutableLiveData<GuardyTransactionResult<LiveData>>()
    val saveLocationStatus: MutableLiveData<GuardyTransactionResult<LiveData>> get() = _saveLocationStatus
    val timer = Timer()

    fun saveLocation(liveData : LiveData){
        allLocations.add(liveData)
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

    /*suspend fun sendLocationListToBackend(): String? {
        if (TokenManager.getDebugMode()){
            return java.util.UUID.randomUUID().toString()
        }

        return try {
            val locationListRequest = LocationListRequest(
              allLocations)
            Log.d("AllLocationsViewModel", "$locationListRequest")

            val response =
                ServerApi.retrofitService.postLocationList(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }", locationListRequest)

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