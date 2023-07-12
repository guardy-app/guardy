package com.guardy.guardyapp.ui.dashboard

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.guardy.guardyapp.model.Routine

class DashboardViewModel : ViewModel() {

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
    fun getRoutines():MutableList<Routine>?{
        return routinesLiveData.value
    }
}