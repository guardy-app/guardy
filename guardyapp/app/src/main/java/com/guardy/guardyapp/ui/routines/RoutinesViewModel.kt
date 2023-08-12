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
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.routines.CreateRoutineRequest
import com.guardy.guardyapp.network.routines.NotifyAlarmRequest
import kotlinx.coroutines.launch

class RoutinesViewModel(private val routineDao: RoutineDao) : ViewModel() {

    /**
     ** ESTO LO HAGO PARA VER COMO FUNCIONA LA CREACIÓN DE LA RUTINA
     */
    private var _routineCreateResult = MutableLiveData<RoutineCreateResult>()
    var routineCreateResult: LiveData<RoutineCreateResult> = _routineCreateResult

    /**
     ** ESTO LO HAGO PARA VER COMO FUNCIONA EL DISPARO DE LA RUTINA
     */
    private var _routineTriggerResult = MutableLiveData<RoutineTriggerResult>()
    var routineTriggerResult: LiveData<RoutineTriggerResult> = _routineTriggerResult



    val allRoutines: LiveData<List<Routine>> = routineDao.getRoutines().asLiveData()


    fun addRoutine(r: Routine){
        Log.d("RoutinesViewModel", "routine added to viewmodel: $r")

        viewModelScope.launch {
            // Mandar la rutina al SV
            sendRoutineToServer(r)
            // Guardar la rutina en la bd local
            insertRoutine(r)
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

    private fun insertRoutine(routine : Routine) {
        viewModelScope.launch {
            routineDao.insert(routine)
        }
    }

    private suspend fun sendRoutineToServer(routine: Routine){
            try {
                val createRoutineRequest =
                    CreateRoutineRequest(
                        routine.name,
                        routine.triggerType.toString(),
                        routine.textInformation,
                        routine.minutes,
                        mutableListOf(routine.designatedContact)
                    )
                val response =
                    ServerApi.retrofitService.postCreateRoutine(
                        "Bearer ${
                            TokenManager.getToken().toString()
                        }", createRoutineRequest
                    )
                if (response.isSuccessful) {
                    _routineCreateResult.value = RoutineCreateResult.Success
                    routine.id = response.body()!!.id
                } else {
                    _routineCreateResult.value =
                        RoutineCreateResult.Error("No se pudo crear la rutina: ${response.message()}, ${response.message()}")
                }
            } catch (e: Exception) {
                _routineCreateResult.value =
                    RoutineCreateResult.Error("Ha ocurrido un error con el servidor")
            }
    }

    /**
     * FUNCIONA, HAY QUE VER QUE HACER AHORA CON EL RESPONSE, CON EL STATUS QUE CAMBIA
     */
     fun activeAlarm(id : String){
         Log.d(String(),"llego aca")
         viewModelScope.launch {
             try {
                 val notifyAlarmRequest = NotifyAlarmRequest(id)
                 val response =
                     ServerApi.retrofitService.postAlarms("Bearer ${TokenManager.getToken().toString()}", notifyAlarmRequest)
                 if (response.isSuccessful) {
                     _routineTriggerResult.value = RoutineTriggerResult.Success
                 } else {
                     _routineTriggerResult.value =
                         RoutineTriggerResult.Error("No se pudo disparar la alarma: ${response.message()}, ${response.message()}")
                 }
             }
             catch (e: Exception) {
                 _routineTriggerResult.value = RoutineTriggerResult.Error("Ha ocurrido un error con el servidor")
             }
         }
    }

    fun resetRoutineCreateResult(){
        _routineCreateResult = MutableLiveData<RoutineCreateResult>()
        routineCreateResult = _routineCreateResult
    }

    fun resetTriggerResult(){
        _routineTriggerResult = MutableLiveData<RoutineTriggerResult>()
        routineTriggerResult  = _routineTriggerResult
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

sealed class RoutineCreateResult {
    object Success : RoutineCreateResult()
    data class Error(val message: String) : RoutineCreateResult()
}

sealed class RoutineTriggerResult {
    object Success : RoutineTriggerResult()
    data class Error(val message: String) : RoutineTriggerResult()
}

