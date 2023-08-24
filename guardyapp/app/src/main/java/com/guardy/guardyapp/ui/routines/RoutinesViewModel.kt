package com.guardy.guardyapp.ui.routines

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.StateType
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.routines.CreateRoutineRequest
import com.guardy.guardyapp.network.routines.ActiveRoutineRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.model.Alarm
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.toList

class RoutinesViewModel(private val routineDao: RoutineDao) : ViewModel() {

    private val _allRoutines by lazy { MutableLiveData<List<Routine>>() }
    val allRoutines: LiveData<List<Routine>> get() = _allRoutines


    val allFavouritesRoutines: LiveData<List<Routine>> = routineDao.getFavouritesRoutinesForUser(TokenManager.getUserId()).asLiveData()

    private var _allAPIRoutines = MutableLiveData<List<Routine>>()

    private var allAPIRoutines: LiveData<List<Routine>> = _allAPIRoutines

    // This LiveData is updated to reflect the current status of the saveRoutine operation
    private val _saveRoutineStatus = MutableLiveData<GuardyTransactionResult<Routine>>()
    val saveRoutineStatus: LiveData<GuardyTransactionResult<Routine>> get() = _saveRoutineStatus

    private val routinesObserver = Observer<List<Routine>> { routines ->
        _allRoutines.value = routines
    }

    fun loadRoutines() {
        Log.d("RoutinesViewModel", "Loading Routines livedata for user: ${TokenManager.getUserId()}")

        // Set the LiveData to an empty list initially.
        _allRoutines.value = emptyList()

        // Observe the routines from the database for the current user.
        // The routinesObserver will update _allRoutines LiveData whenever the data changes.
        routineDao.getRoutinesForUser(TokenManager.getUserId()).asLiveData().observeForever(routinesObserver)
    }

    override fun onCleared() {
        super.onCleared()
        // Remove the observer when the ViewModel is cleared to prevent memory leaks
        // and unwanted updates when the ViewModel is no longer in use.
        _allRoutines.removeObserver(routinesObserver)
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
            catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun getRoutineById(id: String): Flow<Routine> {
        return routineDao.getRoutine(id)
    }

    private suspend fun deleteRoutine(routine: Routine){
        Log.d("RoutinesViewModel", "Deleting routine: $routine")
        routineDao.delete(routine)
    }

    private suspend fun updateRoutine(r: Routine){
        Log.d("RoutinesViewModel", "Updating routine: $r")
        routineDao.update(r)
    }

    private suspend fun insertRoutine(routine : Routine) {
        Log.d("RoutinesViewModel", "Inserting routine: $routine")
        routineDao.insert(routine)
    }

    private suspend fun deleteAlarm(alarm: Alarm){
        Log.d("RoutinesViewModel", "Deleting alarm: $alarm")
        routineDao.deleteAlarm(alarm)
    }

    private suspend fun updateAlarm(alarm: Alarm){
        Log.d("RoutinesViewModel", "Updating alarm: $alarm")
        routineDao.updateAlarm(alarm)
    }
    private suspend fun insertAlarm(alarm: Alarm) {
        Log.d("RoutinesViewModel", "Inserting alarm: $alarm")
        routineDao.insertAlarm(alarm)
    }

    /**
     * Saves a routine both to the backend server and the local database.
     *
     * This function initiates the process of saving a routine in two steps:
     * 1. Sends the routine to the backend server for creation and retrieves its ID.
     * 2. If the backend operation is successful, the routine (with its ID) is saved to the local database.
     *
     * The function updates the `_saveRoutineStatus` LiveData to reflect the current status of the operation:
     * - [GuardyTransactionResult.Loading] when the process starts.
     * - [GuardyTransactionResult.Success] when the routine is successfully saved.
     * - [GuardyTransactionResult.Error] if there's an error during the process.
     *
     * @param routine The [Routine] object to be saved.
     */
    fun saveRoutine(routine: Routine) {
        _saveRoutineStatus.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            try {
                val id = sendRoutineToBackend(routine)
                if (id != null) {
                    routine.id = id
                    insertRoutine(routine)
                    _saveRoutineStatus.value = GuardyTransactionResult.Success(routine)
                } else {
                    _saveRoutineStatus.value = GuardyTransactionResult.Error(Exception("Failed to get ID from backend"))
                }
            } catch (e: Exception) {
                _saveRoutineStatus.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }
    }

    /**
     * Sends a routine to the backend server for creation.
     *
     * This function takes a [Routine] object, constructs a [CreateRoutineRequest] from it, and sends
     * the request to the backend server. If the request is successful, the ID of the created routine
     * is returned. In case of any errors (either server-side or network-related), the function logs the
     * error and returns null.
     *
     * @param routine The [Routine] object to be sent to the backend.
     * @return The ID of the created routine if the request is successful, or null otherwise.
     */
    private suspend fun sendRoutineToBackend(routine: Routine): String? {

        // TODO: this is only temporary, for testing purposes
        if (TokenManager.getDebugMode()){
            return java.util.UUID.randomUUID().toString()
        }

        val createRoutineRequest = CreateRoutineRequest(
            routine.name,
            routine.triggerType.toString(),
            routine.textInformation,
            routine.minutes,
            mutableListOf(routine.designatedContact))

        return try {
            val response =
                ServerApi.retrofitService.postCreateRoutine(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }", createRoutineRequest)

            if (response.isSuccessful) {
                response.body()!!.id
            } else {
                Log.d("RoutinesViewModel", "Error creating routine in backend: ${response.errorBody()}")
                null
            }

        } catch (e: Exception) {
            Log.d("RoutinesViewModel", "Error creating routine in backend: ${e.message}")
            e.printStackTrace()
            null
        }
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
                        var alarm = Alarm(response.body()!!.id,StateType.ACTIVE,routine.id)
                         insertAlarm(alarm)
                 } else {
                     result = false
                 }
             }
             catch (e: Exception) {
                 result = false
                 e.printStackTrace()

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
            try {
                var alarm = getActiveAlarm(routine.id)
                val response =
                    ServerApi.retrofitService.deleteAlarm("Bearer ${TokenManager.getToken().toString()}", alarm!!.id)
                if (response.isSuccessful && alarm!=null) {
                    alarm.setState(StateType.DESACTIVATED)
                    alarm.updateTime()
                        updateAlarm(alarm)
                    } else {
                    result = false
                }
            }
            catch (e: Exception) {
                result = false
                e.printStackTrace()
            }
        }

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
        viewModelScope.launch {
            updateRoutine(routine)
        }
    }

    fun removeFromFavorites(routine: Routine) {
        routine.isFavourite=false
        viewModelScope.launch {
            updateRoutine(routine)
        }
    }

    /**
     * TODO -> REVISAR TODO ESTO QUE ESTA COMO EL ORTO
     */

    private suspend fun getActiveAlarms(routineId: String): Boolean {
        return routineDao.getActiveAlarms(routineId).firstOrNull()?.isNotEmpty() ?: false
    }
    fun areActiveAlarms(routineId : String): Boolean {
        var result = false
        viewModelScope.launch {
            result = getActiveAlarms(routineId)
        }
        return result
    }

    fun getActiveAlarm(routineId : String): Alarm? {
        return routineDao.getActiveAlarms(routineId).asLiveData().value?.get(0)
    }

    fun getActiveRoutine(): Routine? {
        return allRoutines.value?.find { routine -> areActiveAlarms(routine.id) }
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
