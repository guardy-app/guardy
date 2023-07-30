package com.guardy.guardyapp.ui.dashboard

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.RoutineDao
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch
import kotlin.random.Random

class DashboardViewModel(private val routineDao: RoutineDao) : ViewModel() {


    private val allRoutines: LiveData<MutableList<Routine>> = routineDao.getRoutines().asLiveData()

    private val _routineSelected = MutableLiveData<Routine>()
    val routineSelected: LiveData<Routine> get() = _routineSelected

    /*private val _text = MutableLiveData<String>().apply {
        value = "This is dashboard Fragment"
    }
    val text: LiveData<String> = _text
*/
    fun addRoutine(r:Routine){
        Log.d("DashboardViewModel", "routine added to viewmodel: $r")
        allRoutines.value?.add(r)
        routineElements.add(r)
        viewModelScope.launch {
            // TODO: guardar en el backend primero, asi tengo el id
            val id = sendRoutineToServer(r)
            r.id = id
            routineDao.insert(r)
            Log.d("DashboardViewModel", "Amount of routines in viewmodel: " + allRoutines.value?.size)
        }
    }
    fun selectRoutine(r:Routine){
        _routineSelected.value = r
    }

    fun updateRoutine(r:Routine){
        // Updates a routine in the android local DB
        viewModelScope.launch {
            routineDao.update(r)
        }
    }

    private fun sendRoutineToServer(routine: Routine):Int{
        //TODO
        // Sends routine to server with ID = 0
        // Returns the ID of the created routine in the server
        return Random.nextInt(100)
    }

    private fun getRoutinesFromServerApi(){
        // Gets all routines from the server API
        viewModelScope.launch {
            try {
                Log.d("DashboardViewModel", "Snapping from API")
                //allRoutines.value = ServerApi.retrofitService.getRoutines().toMutableList()
                // Traer todas las rutinas de la API y sobreescribir lo de la db?
            }
            catch (e: Exception) {
                Log.d("DashboardViewModel", "Error getting routines from server API")
            }
        }
    }

    fun getRoutines():LiveData<MutableList<Routine>>{
        return allRoutines
    }

}

/**
 * Factory class to instantiate the [ViewModel] instance.
 */
class DashboardViewModelFactory(private val routineDao: RoutineDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DashboardViewModel(routineDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

