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
import com.guardy.guardyapp.network.routines.CreateRoutineRequest
import com.guardy.guardyapp.network.routines.ActiveRoutineRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class RoutinesViewModel(private val routineDao: RoutineDao) : ViewModel() {

    private val _allRoutines = MutableLiveData<List<Routine>>()
    val allRoutines: LiveData<List<Routine>> get() = _allRoutines


    val allFavouritesRoutines: LiveData<List<Routine>> = routineDao.getFavouritesRoutinesForUser(TokenManager.getUserId()).asLiveData()

    private var _allAPIRoutines = MutableLiveData<List<Routine>>()

    private var allAPIRoutines: LiveData<List<Routine>> = _allAPIRoutines


    fun loadRoutines() {
        Log.d("RoutinesViewModel", "Loading Routines livedata for user: ${TokenManager.getUserId()}")
        _allRoutines.value = emptyList()
        routineDao.getRoutinesForUser(TokenManager.getUserId()).asLiveData().observeForever { routines ->
            _allRoutines.value = routines
        }
    }

    fun getRoutinesFromAPI() {
        viewModelScope.launch {
            try {
                val response =
                    ServerApi.retrofitService.getRoutines("Bearer ${TokenManager.getToken()}")
                if (response.isSuccessful) {
                    _allAPIRoutines.value = response.body()
                }
            }
            catch (_: Exception) {

            }
        }
    }

    fun getRoutineById(id: String): Flow<Routine> {
        return routineDao.getRoutine(id)
    }


    private fun deleteRoutine(routine: Routine){
        viewModelScope.launch {
            routineDao.delete(routine)
        }
    }

    private fun updateRoutine(r: Routine){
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

    /**
     * Crear una rutina, tanto en el SV como el la bd local
     */
    fun createRoutine(routine: Routine) : Boolean{
        var result = true

        val createRoutineRequest = CreateRoutineRequest(
            routine.name,
            routine.triggerType.toString(),
            routine.textInformation,
            routine.minutes,
            mutableListOf(routine.designatedContact))

            viewModelScope.launch {
                try {
                    val response =
                        ServerApi.retrofitService.postCreateRoutine(
                            "Bearer ${
                                TokenManager.getToken().toString()
                            }", createRoutineRequest)

                    if (response.isSuccessful) {
                        routine.id = response.body()!!.id
                        insertRoutine(routine)
                    } else {
                        result = false
                    }
                } catch (_: Exception) {
                    result = false
                }
            }

        return result
    }

    /**
     * FUNCIONA, HAY QUE VER QUE HACER AHORA CON EL RESPONSE, CON EL STATUS QUE CAMBIA
     */
     fun activeAlarm(routine : Routine) : Boolean{
         var result = true

         viewModelScope.launch {
             try {
                 val activeRoutineRequest = ActiveRoutineRequest(routine.id)
                 val response =
                     ServerApi.retrofitService.postActiveRoutine("Bearer ${TokenManager.getToken().toString()}", activeRoutineRequest)
                 if (response.isSuccessful) {
                         routine.state.stateType = StateType.ACTIVE
                         updateRoutine(routine)
                 } else {
                     result = false
                 }
             }
             catch (_: Exception) {
                    result = false
             }
         }

        return result
    }

    /**
     * Funciona, hay que cambiar el post para que enviemos el id de la rutina, no de la alarma
     */
    fun desactiveAlarm(routine: Routine) : Boolean{
        var result = true

        viewModelScope.launch {
            routine.state.stateType = StateType.DESACTIVATED
            updateRoutine(routine)
        }

        /*
        viewModelScope.launch {
            try {
                val response =
                    ServerApi.retrofitService.deleteAlarm("Bearer ${TokenManager.getToken().toString()}", "")
                if (response.isSuccessful) {
                        routine.state.stateType = StateType.DESACTIVATED
                        updateRoutine(routine)
                    } else {
                    result = false
                }
            }
            catch (e: Exception) {
                result = false
            }
        }
        */
        return result
    }

    /**
     * Borrar rutina
     */
    fun dropRoutine(routine: Routine) : Boolean{
        var result = true

        viewModelScope.launch {
            deleteRoutine(routine)
        }

/*
        viewModelScope.launch {
            try {
                val response =
                    ServerApi.retrofitService.deleteRoutine(
                        "Bearer ${
                            TokenManager.getToken().toString()
                        }", routine.id)

                if (response.isSuccessful)
                    deleteRoutine(routine)
                 else
                    result = false
            } catch (_: Exception) {
                result = false
            }
        }
 */
        return result
    }

    fun addToFavorites(routine: Routine) {
        routine.isFavourite=true
        updateRoutine(routine)
    }

    fun removeFromFavorites(routine: Routine) {
        routine.isFavourite=false
        updateRoutine(routine)
    }

    fun areActiveRoutines(): Boolean {
        return !routineDao.getActiveRoutinesForUser(TokenManager.getUserId()).asLiveData().value.isNullOrEmpty()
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
