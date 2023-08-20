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
import com.guardy.guardyapp.model.routine.StateType
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.routines.ActiveRoutineRequest
import com.guardy.guardyapp.network.routines.CreateRoutineRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class RoutinesViewModel(private val routineDao: RoutineDao) : ViewModel() {

    /**
     ** ESTO LO HAGO PARA VER COMO FUNCIONA LA CREACIÓN DE LA RUTINA
     */
    private var _routineResult = MutableLiveData<RoutineResult>()
    var routineResult: LiveData<RoutineResult> = _routineResult

    private val _allRoutines = MutableLiveData<List<Routine>>()
    val allRoutines: LiveData<List<Routine>> get() = _allRoutines


    val allFavouritesRoutines: LiveData<List<Routine>> = routineDao.getFavouritesRoutines(TokenManager.getUserMail()).asLiveData()

    private var _allAPIRoutines = MutableLiveData<List<Routine>>()

    private var allAPIRoutines: LiveData<List<Routine>> = _allAPIRoutines

    fun loadRoutines() {
        Log.d("RoutinesViewModel", "loadRoutines for user ${TokenManager.getUserMail()}")
        _allRoutines.value = emptyList()
        routineDao.getRoutines(TokenManager.getUserMail()).asLiveData().observeForever { routines ->
            _allRoutines.value = routines
        }
    }


    fun addRoutine(r: Routine){
        Log.d("RoutinesViewModel", "routine added to viewmodel: $r")

        viewModelScope.launch {
            // Mandar la rutina al SV
            val online = false
            if (online){
                sendRoutineToServer(r)
            } else {
                r.id = java.util.UUID.randomUUID().toString()
            }
            // Guardar la rutina en la bd local
            insertRoutine(r)
        }

        Log.d("RoutinesViewModel", "Amount of routines in viewmodel: " + allRoutines.value?.size)
    }

    fun deleteRoutine(idRoutine: String){
        Log.d("RoutineDelete", "routine deleted to viewmodel: ${idRoutine}")
        /*
        viewModelScope.launch {
            val routine = routineDao.getRoutine(idRoutine).asLiveData().value!!
            deleteRoutineFromServer(routine)
            deleteRoutine(routine)
        }
         */
    }

    /*private suspend fun deleteRoutineFromServer(routine: Routine){
        try {
            val response =
                ServerApi.retrofitService.deleteRoutine(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }", routine.id
                )
            if (response.isSuccessful) {
                _routineResult.value = RoutineResult.Success
            } else {
                _routineResult.value =
                    RoutineResult.Error("No se pudo eliminar la rutina")
            }
        }
        catch (e: Exception) {
            _routineResult.value = RoutineResult.Error("Ha ocurrido un error con el servidor")
        }
    }*/

    fun getRoutinesFromAPI() {
        viewModelScope.launch {
            try {
                val response =
                    ServerApi.retrofitService.getRoutines("Bearer ${TokenManager.getToken().toString()}")
                if (response.isSuccessful) {
                    _routineResult.value = RoutineResult.Success
                    _allAPIRoutines.value = response.body()
                } else {
                    _routineResult.value =
                        RoutineResult.Error("No se pudieron mostrar las rutinas")
                }
            }
            catch (e: Exception) {
                _routineResult.value = RoutineResult.Error("Ha ocurrido un error con el servidor")
            }
        }
    }

    fun getRoutineById(id: String): Flow<Routine> {
        return routineDao.getRoutine(id)
    }


    fun deleteRoutine(r: Routine){
        viewModelScope.launch {
            routineDao.delete(r)
        }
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
                    _routineResult.value = RoutineResult.Success
                    routine.id = response.body()!!.id
                } else {
                    _routineResult.value =
                        RoutineResult.Error("No se pudo crear la rutina: ${response.message()}, ${response.message()}")
                }
            } catch (e: Exception) {
                _routineResult.value =
                    RoutineResult.Error("Ha ocurrido un error con el servidor")
            }
    }

    /**
     * FUNCIONA, HAY QUE VER QUE HACER AHORA CON EL RESPONSE, CON EL STATUS QUE CAMBIA
     */
     fun activeAlarm(routine : Routine) : Boolean{
         var result = false

         viewModelScope.launch {
             try {
                 val activeRoutineRequest = ActiveRoutineRequest(routine.id)
                 val response =
                     ServerApi.retrofitService.postActiveRoutine("Bearer ${TokenManager.getToken().toString()}", activeRoutineRequest)
                 if (response.isSuccessful) {
                         routine.state.stateType = StateType.ACTIVE
                         updateRoutine(routine)
                         result = true
                 }
             }
             catch (_: Exception) {

             }
         }
        return result
    }

    /**
     * Funciona, hay que cambiar el post para que enviemos el id de la rutina, no de la alarma
     */
    fun desactiveAlarm(routine: Routine) : Boolean{
        var result = false

        viewModelScope.launch {
            routine.state.stateType = StateType.DESACTIVATED
            updateRoutine(routine)
            result = true
        }

        /*
        viewModelScope.launch {
            try {
                val response =
                    ServerApi.retrofitService.deleteAlarm("Bearer ${TokenManager.getToken().toString()}", "")
                if (response.isSuccessful) {
                    getRoutineById(id).collect{ routine ->
                        routine.state.stateType = StateType.DESACTIVATED
                        updateRoutine(routine)
                    }
                    _routineResult.value = RoutineResult.Success
                } else {
                    _routineResult.value =
                        RoutineResult.Error("No se pudo desactivar la alarma")
                }
            }
            catch (e: Exception) {
                _routineResult.value = RoutineResult.Error("Ha ocurrido un error con el servidor")
            }
        }

         */

        return result
    }

    fun resetRoutineResult(){
        _routineResult = MutableLiveData<RoutineResult>()
        routineResult = _routineResult
    }

    fun addToFavorites(routine: Routine) {
        routine.isFavourite=true
        updateRoutine(routine)
    }

    fun removeFromFavorites(routine: Routine) {
        routine.isFavourite=false
        updateRoutine(routine)
    }

    fun areActiveRoutines(): Flow<Boolean> {
        return routineDao.getActiveRoutines(TokenManager.getUserMail()).map { activeRoutinesList ->
            activeRoutinesList.isNotEmpty()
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
