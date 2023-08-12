package com.guardy.guardyapp.ui.routines

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.model.routine.RoutineStateEnum
import com.guardy.guardyapp.model.routine.setState
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.routines.CreateRoutineRequest
import com.guardy.guardyapp.network.routines.NotifyAlarmRequest
import kotlinx.coroutines.launch

class RoutinesViewModel(private val routineDao: RoutineDao) : ViewModel() {

    /**
     ** ESTO LO HAGO PARA VER COMO FUNCIONA EL DISPARO, SI DA BIEN O MAL
     */
    private val _routineResult = MutableLiveData<RoutineResult>()
    val routineResult: LiveData<RoutineResult> = _routineResult


    val allRoutines: LiveData<List<Routine>> = routineDao.getRoutines().asLiveData()

    fun addRoutine(r: Routine){
        Log.d("RoutinesViewModel", "routine added to viewmodel: $r")

        viewModelScope.launch {
            // TODO: guardar en el backend primero, asi tengo el id
            // TODO 2: Nahue: Revisar esto que en esta instancia anda mal, no en la pegada al server backend

            r.id = java.util.UUID.randomUUID().toString()
            routineDao.insert(r)

            r.setState(RoutineStateEnum.STAND_BY, routineDao)
            Log.d("RoutinesViewModel", "Amount of routines in viewmodel: " + allRoutines.value?.size)

        }
    }

    fun getRoutineById(id: String): LiveData<Routine> {
        return routineDao.getRoutine(id).asLiveData()
    }

    fun updateRoutine(r: Routine){
        // Updates a routine in the android local DB
        viewModelScope.launch {
            routineDao.update(r)
        }
    }

    private fun sendRoutineToServer(routine: Routine) // : String{
    {
        viewModelScope.launch {
            try {
                val createRoutineRequest =
                    CreateRoutineRequest(routine.name,routine.triggerType.toString(),routine.textInformation,routine.minutes,
                        mutableListOf(routine.designatedContact))
                val response =
                    ServerApi.retrofitService.postCreateRoutine("Bearer ${TokenManager.getToken().toString()}",createRoutineRequest)
                if (response.isSuccessful) {
                    _routineResult.value = RoutineResult.Success
                } else {
                    _routineResult.value =
                        RoutineResult.Error("No se pudo crear la rutina: ${response.message()}, ${response.message()}")
                }
            }
            catch (e: Exception) {
                _routineResult.value = RoutineResult.Error("Ha ocurrido un error con el servidor")
            }
        }
       // return id
    }

     fun activeAlarm(id : String){
         Log.d(String(),"llego aca")
         viewModelScope.launch {
             try {
                 val notifyAlarmRequest = NotifyAlarmRequest(id)
                 val response =
                     ServerApi.retrofitService.postAlarms(notifyAlarmRequest)
                 if (response.isSuccessful) {
                     _routineResult.value = RoutineResult.Success
                 } else {
                     _routineResult.value =
                         RoutineResult.Error("No se pudo disparar la alarma: ${response.message()}, ${response.message()}")
                 }
             }
             catch (e: Exception) {
                 _routineResult.value = RoutineResult.Error("Ha ocurrido un error con el servidor")
             }
         }
    }

    private fun getRoutinesFromServerApi(){
        // Gets all routines from the server API
        viewModelScope.launch {
            try {
                Log.d("RoutinesViewModel", "Snapping from API")
                //allRoutines.value = ServerApi.retrofitService.getRoutines().toMutableList()
                // Traer todas las rutinas de la API y sobreescribir lo de la db?
            }
            catch (e: Exception) {
                Log.d("RoutinesViewModel", "Error getting routines from server API")
            }
        }
    }


}

/**
 * Factory class to instantiate the [ViewModel] instance.
 */
class RoutinesViewModelFactory(private val routineDao: RoutineDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RoutinesViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return RoutinesViewModel(routineDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

sealed class RoutineResult {
    object Success : RoutineResult()
    data class Error(val message: String) : RoutineResult()
}

