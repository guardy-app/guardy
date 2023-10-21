package com.guardy.guardyapp.ui.routines

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.model.Alarm
import com.guardy.guardyapp.model.AlarmStatus
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.RoutineSafeLocation
import com.guardy.guardyapp.model.RoutineSensibleData
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.routines.ActiveRoutineRequest
import com.guardy.guardyapp.network.routines.AlarmSensibleDataPost
import com.guardy.guardyapp.network.routines.CreateRoutineRequest
import com.guardy.guardyapp.utils.CryptoUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RoutinesViewModel(private val routineDao: RoutineDao) : ViewModel() {

    private val _partialRoutine by lazy { MutableLiveData<Routine>() }
    val partialRoutine: LiveData<Routine> get() = _partialRoutine

    val partialRoutineSensibleData by lazy { MutableLiveData<RoutineSensibleData>() }

    val partialRoutineSafeLocation by lazy { MutableLiveData<RoutineSafeLocation>() }


    private val _allRoutines by lazy { MutableLiveData<List<Routine>>() }
    val allRoutines: LiveData<List<Routine>> get() = _allRoutines

    val allFavouritesRoutines: LiveData<List<Routine>> = _allRoutines.map { routines ->
        routines.filter { it.isFavourite }
    }

    val refreshTrigger = MutableLiveData<Unit>()

    // Combine _saveRoutineStatus and _saveAlarmStatus into a single LiveData object
    private val _transactionStatus = MutableLiveData<GuardyTransactionResult<List<Routine>>>()
    val transactionStatus: LiveData<GuardyTransactionResult<List<Routine>>> get() = _transactionStatus

    // This LiveData is updated to reflect the current status of the saveRoutine operation
    private val _saveRoutineStatus = MutableLiveData<GuardyTransactionResult<Routine>>()
    private val _saveAlarmStatus = MutableLiveData<GuardyTransactionResult<Alarm>>()
    val saveRoutineStatus: LiveData<GuardyTransactionResult<Routine>> get() = _saveRoutineStatus
    val saveAlarmStatus: LiveData<GuardyTransactionResult<Alarm>> get() = _saveAlarmStatus

    private val routinesObserver = Observer<List<Routine>> { routines ->
        _allRoutines.value = routines
    }

    init {
        loadRoutines()
        refreshTrigger.observeForever {
            loadRoutines()
        }
    }

    fun loadRoutines() {
        Log.d("RoutinesViewModel", "Loading Routines livedata for user: ${TokenManager.getUserId()}")

        // Set the LiveData to loading status initially
        _transactionStatus.value = GuardyTransactionResult.Loading

        viewModelScope.launch {
            if(TokenManager.tokenIsValid2()) {
                try {
                    routineDao.getRoutinesForUser(TokenManager.getUserId()).collect { routines ->
                        _allRoutines.value = routines
                        _transactionStatus.value =
                            GuardyTransactionResult.Success(routines) // set the status to Success
                    }
                } catch (e: Exception) {
                    _transactionStatus.value = GuardyTransactionResult.Error(e)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Remove the observer when the ViewModel is cleared to prevent memory leaks
        // and unwanted updates when the ViewModel is no longer in use.
        _allRoutines.removeObserver(routinesObserver)
    }

    fun getRoutineById(id: String): Flow<Routine> {
        return routineDao.getRoutine(id)
    }

    fun getAlarmById(id: String): Flow<Alarm> {
        return routineDao.getAlarm(id)
    }

    private suspend fun deleteRoutine(routine: Routine) {
        Log.d("RoutinesViewModel", "Deleting routine: $routine")
        withContext(Dispatchers.IO) {
            routineDao.delete(routine)
        }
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
     * Saves sensible data only locally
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
    fun saveRoutineAndSensibleData(routine:Routine, routineSensibleData: RoutineSensibleData) {
        if (routine.isLocationBased) {
            routineSensibleData.routineSafeLocation = partialRoutineSafeLocation.value!!
        }

        _saveRoutineStatus.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            if(TokenManager.tokenIsValid2()) {
                try {
                    val id = sendRoutineToBackend(routine)
                    Log.d("saveRoutineAndSensibleData:", "$routine")
                    Log.d("saveRoutineAndSensibleData:", "$routineSensibleData")

                    if (id != null) {

                        routine.routineId = id
                        insertRoutine(routine)
                        routineSensibleData.routineId = id
                        routineDao.insertRoutineSensibleData(routineSensibleData)
                        _saveRoutineStatus.value = GuardyTransactionResult.Success(routine)
                    } else {
                        _saveRoutineStatus.value =
                            GuardyTransactionResult.Error(Exception("Failed to get ID from backend"))
                    }
                } catch (e: Exception) {
                    _saveRoutineStatus.value = GuardyTransactionResult.Error(e)
                    e.printStackTrace()
                }
            }
        }
    }


    fun savePartialRoutine(routine: Routine){
        _partialRoutine.value = routine
    }

    fun deletePartialRoutine(){
        _partialRoutine.value = null
        partialRoutineSensibleData.value = null
        partialRoutineSafeLocation.value = null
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
        if(TokenManager.tokenIsValid2()) {
            // TODO: this is only temporary, for testing purposes
            if (TokenManager.getDebugMode()) {
                return java.util.UUID.randomUUID().toString()
            }

            return try {
                val createRoutineRequest = CreateRoutineRequest(
                    routine.name,
                    routine.designatedContacts,
                    routine.isTimeBased,
                    routine.isLocationBased,
                    routine.isFavourite,
                    routine.shareLocationHistory
                )

                Log.d("RoutinesViewModel", "$createRoutineRequest")

                val response =
                    ServerApi.retrofitService.postCreateRoutine(
                        "Bearer ${
                            TokenManager.getToken().toString()
                        }", createRoutineRequest
                    )

                if (response.isSuccessful) {
                    response.body()!!.id
                } else {
                    Log.d(
                        "RoutinesViewModel",
                        "Error creating routine in backend: ${response.errorBody()}"
                    )
                    null
                }

            } catch (e: Exception) {
                Log.d("RoutinesViewModel", "Exception creating routine in backend: ${e.message}")
                e.printStackTrace()
                null
            }
        }
        return null
    }



    private suspend fun sendRoutineActivationToBackend(routine: Routine, minutesUntilActivation: Int): String? {
        if(TokenManager.tokenIsValid2()) {
            // TODO: this is only temporary, for testing purposes
            if (TokenManager.getDebugMode()) {
                return java.util.UUID.randomUUID().toString()
            }

            val activeRoutineRequest =
                ActiveRoutineRequest(routine.routineId, minutesUntilActivation)

            return try {
                val response =
                    ServerApi.retrofitService.postActiveRoutine(
                        "Bearer ${
                            TokenManager.getToken().toString()
                        }", activeRoutineRequest
                    )

                if (response.isSuccessful) {
                    response.body()!!.id
                } else {
                    Log.d(
                        "RoutinesViewModel",
                        "Error creating routine in backend: ${response.errorBody()}"
                    )
                    null
                }
            } catch (e: Exception) {
                Log.d("RoutinesViewModel", "Exception creating routine in backend: ${e.message}")
                e.printStackTrace()
                null
            }
        }
        return null
    }


    fun activateAlarm(routine: Routine, minutesUntilActivation: Int) {
        _saveAlarmStatus.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            if(TokenManager.tokenIsValid2()) {
                try {

                    val hasActive = hasActiveAlarms().firstOrNull() ?: false
                    if (hasActive) {
                        _saveAlarmStatus.value =
                            GuardyTransactionResult.UserError("Ya hay una rutina activada.")
                        return@launch
                    }

                    val id = sendRoutineActivationToBackend(routine, minutesUntilActivation)
                    if (id != null) {
                        val alarm =
                            Alarm(id, AlarmStatus.ACTIVE, routine.routineId, minutesUntilActivation)
                        insertAlarm(alarm)
                        sendSensibleDataToFriends(routine, alarm)

                        _saveAlarmStatus.value = GuardyTransactionResult.Success(alarm)
                    } else {
                        _saveAlarmStatus.value =
                            GuardyTransactionResult.Error(Exception("Failed to get ID from backend"))
                    }
                } catch (e: Exception) {
                    _saveAlarmStatus.value = GuardyTransactionResult.Error(e)
                    e.printStackTrace()
                }
            }
        }
    }

    private suspend fun sendSensibleDataToFriends(routine:Routine, alarm: Alarm){
        if(TokenManager.tokenIsValid2()) {
            // TODO: error handling

            // setup converter
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()

            val jsonAdapter = moshi.adapter(RoutineSensibleData::class.java)

            // retrieve sensible data
            val flowSensitiveData =
                routineDao.getRoutineSensibleData(routine.routineId).firstOrNull()!!

            // convert to json
            val jsonData = jsonAdapter.toJson(flowSensitiveData)


            Log.d(
                "RoutinesViewModel",
                "Sending sensible data to friends: ${routine.designatedContacts}"
            )
            for (friend in routine.designatedContacts) {

                // retrieve public key
                val responsePublickKey = ServerApi.retrofitService.getPublicKey(
                    "Bearer ${TokenManager.getToken().toString()}",
                    friend
                )

                val publicKey = CryptoUtils.base64ToPublicKey(responsePublickKey.body()!!.publicKey)
                Log.d("RoutinesViewModel", "Got friend Public key: $publicKey")

                val encryptedDataWithIv = CryptoUtils.hybridEncrypt(publicKey, jsonData)

                // send data
                val request = AlarmSensibleDataPost(
                    alarm.alarmId,
                    friend,
                    encryptedDataWithIv.first,
                    encryptedDataWithIv.second,
                    encryptedDataWithIv.third
                )


                val response = ServerApi.retrofitService.postAlarmSensibleData(
                    "Bearer ${TokenManager.getToken().toString()}",
                    request
                )

                Log.d("RoutinesViewModel", "Response postAlarmSensibleData: $response")
                if (!response.isSuccessful) {
                    Log.d(
                        "RoutinesViewModel",
                        "Error sending sensible data to backend: ${response.errorBody()}"
                    )
                }

            }
        }
    }



    /**
     * Borrar rutina
     */
    fun dropRoutine(routine: Routine) : Boolean{
        var result = true
        Log.d("RoutinesViewModel", "$routine")
        viewModelScope.launch {
            if(TokenManager.tokenIsValid2()) {
                try {
                    val response =
                        ServerApi.retrofitService.deleteRoutine(
                            "Bearer ${
                                TokenManager.getToken().toString()
                            }", routine.routineId
                        )

                    if (response.isSuccessful) {
                        deleteRoutine(routine)
                    } else
                        result = false
                } catch (_: Exception) {
                    result = false
                }
            }
        }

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


    fun getAllActiveAlarms(): Flow<List<Alarm>> {
        return routineDao.getActiveOrTriggeredAlarms(TokenManager.getUserId())
    }

    fun getRoutineSensibleData(idRoutine : String): Flow<RoutineSensibleData> {
        return routineDao.getRoutineSensibleData(idRoutine)
    }

    fun hasActiveAlarms(): Flow<Boolean> {
        return getAllActiveAlarms()
            .map { it.isNotEmpty() }
    }


    fun cancelAlarm(alarm:Alarm){
        _saveAlarmStatus.value = GuardyTransactionResult.Loading

        viewModelScope.launch {
            if(TokenManager.tokenIsValid2()) {
                try {
                    // Cancel the alarm in the backend, if needed
                    sendAlarmDeactivationToBackend(alarm)
                    alarm.stateType = AlarmStatus.CANCELED
                    updateAlarm(alarm)
                    _saveAlarmStatus.value = GuardyTransactionResult.Success(alarm)
                } catch (e: Exception) {
                    _saveAlarmStatus.value = GuardyTransactionResult.Error(e)
                    e.printStackTrace()
                }
            }
        }
    }

    fun deactivateAlarm(alarm: Alarm) {
        // Update the LiveData to indicate that the operation is in progress
        _saveAlarmStatus.value = GuardyTransactionResult.Loading

        viewModelScope.launch {
            if(TokenManager.tokenIsValid2()) {
                try {
                    // Deactivate the alarm in the backend, if needed
                    sendAlarmDeactivationToBackend(alarm)
                    alarm.stateType = AlarmStatus.SOLVED
                    updateAlarm(alarm)
                    _saveAlarmStatus.value = GuardyTransactionResult.Success(alarm)
                } catch (e: Exception) {
                    _saveAlarmStatus.value = GuardyTransactionResult.Error(e)
                    e.printStackTrace()
                }
            }
        }
    }

    fun triggerAlarm(alarm : Alarm){
        _saveAlarmStatus.value = GuardyTransactionResult.Loading

        viewModelScope.launch {
            if(TokenManager.tokenIsValid2()) {
                try {
                    // Deactivate the alarm in the backend, if needed
                    sendAlarmTriggerToBackend(alarm)
                    alarm.stateType = AlarmStatus.MANUALLY_TRIGGERED
                    updateAlarm(alarm)
                    _saveAlarmStatus.value = GuardyTransactionResult.Success(alarm)
                } catch (e: Exception) {
                    _saveAlarmStatus.value = GuardyTransactionResult.Error(e)
                    e.printStackTrace()
                }
            }
        }
    }

    private suspend fun sendAlarmTriggerToBackend(alarm: Alarm):Boolean {
        if(TokenManager.tokenIsValid2()) {
            return try {
                val response = ServerApi.retrofitService.postTriggerAlarm(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }", alarm.alarmId
                )

                if (response.isSuccessful) {
                    return true
                } else {
                    Log.d(
                        "RoutinesViewModel",
                        "Error triggering alarm in backend: ${response.errorBody()}"
                    )
                    false
                }

            } catch (e: Exception) {
                Log.d("RoutinesViewModel", "Exception triggering alarm in backend: ${e.message}")
                e.printStackTrace()
                false
            }
        }
        return false
    }

    private suspend fun sendAlarmDeactivationToBackend(alarm: Alarm):Boolean {
        if(TokenManager.tokenIsValid2()) {
            // TODO: this is only temporary, for testing purposes
            if (TokenManager.getDebugMode()) {
                return true
            }

            return try {
                val response = ServerApi.retrofitService.deleteAlarm(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }", alarm.alarmId
                )

                if (response.isSuccessful) {
                    return true
                } else {
                    Log.d(
                        "RoutinesViewModel",
                        "Error deactivating alarm in backend: ${response.errorBody()}"
                    )
                    false
                }

            } catch (e: Exception) {
                Log.d("RoutinesViewModel", "Exception deactivating alarm in backend: ${e.message}")
                e.printStackTrace()
                false
            }
        }
        return false
    }

    fun setShareLocationHistory(checked: Boolean) {
        _partialRoutine.value!!.shareLocationHistory = checked
    }

    fun setRoutineSafeLocation(routineSafeLocation: RoutineSafeLocation) {
        partialRoutineSafeLocation.value = routineSafeLocation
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
