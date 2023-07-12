package com.guardy.guardyapp.ui.dashboard

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch

class DashboardViewModel : ViewModel() {

    init {
        getRoutinesFromServerApi()
    }

    private val routinesLiveData = MutableLiveData<MutableList<Routine>>().apply {
        value = mutableListOf()
    }

    private val _text = MutableLiveData<String>().apply {
        value = "This is dashboard Fragment"
    }
    val text: LiveData<String> = _text

    fun addRoutine(r:Routine){
        Log.d("DashboardViewModel", "routine added to viewmodel")
        routinesLiveData.value?.add(r)
        Log.d("DashboardViewModel", "Amount of routines in viewmodel: " + routinesLiveData.value?.size)

        // TODO: guardar en la DB y en el backend
    }

    fun saveRoutineToDB(r:Routine){
        // Gets a routine and persists to android local DB
    }

    private fun getRoutinesFromServerApi(){
        // Gets all routines from the server API
        viewModelScope.launch {
            try {
                Log.d("DashboardViewModel", "Snapping from API")
                routinesLiveData.value = ServerApi.retrofitService.getRoutines().toMutableList()
            }
            catch (e: Exception) {
                Log.d("DashboardViewModel", "Error getting routines from server API")
            }
        }
    }

    fun getRoutines():MutableList<Routine>?{
        return routinesLiveData.value
    }
}