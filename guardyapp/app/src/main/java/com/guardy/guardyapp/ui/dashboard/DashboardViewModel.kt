package com.guardy.guardyapp.ui.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.guardy.guardyapp.model.Routine

class DashboardViewModel : ViewModel() {

    private val _text = MutableLiveData<String>().apply {
        value = "This is dashboard Fragment"
    }
    val text: LiveData<String> = _text
    val routinesLiveData = MutableLiveData<MutableList<Routine>>()

    fun addRoutine(r:Routine){
        routinesLiveData.value?.add(r)
    }
    fun getRoutines():MutableList<Routine>?{
        return routinesLiveData.value
    }
}