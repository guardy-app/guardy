package com.guardy.guardyapp.ui.routines

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.signup.SignupRequest
import com.guardy.guardyapp.ui.routines.recyclerview.routineElements
import com.guardy.guardyapp.ui.signup.SignUpResult
import kotlinx.coroutines.launch
import kotlin.random.Random

class RoutinesViewModel(private val routineDao: RoutineDao) : ViewModel() {


    private val allRoutines: LiveData<MutableList<Routine>> = routineDao.getRoutines().asLiveData()

    private val _routineSelected = MutableLiveData<Routine>()
    val routineSelected: LiveData<Routine> get() = _routineSelected

    fun addRoutine(r: Routine){
        Log.d("RoutinesViewModel", "routine added to viewmodel: $r")
        allRoutines.value?.add(r)
        routineElements.add(r)
        viewModelScope.launch {
            // TODO: guardar en el backend primero, asi tengo el id
            val id = sendRoutineToServer(r)
            r.id = id
            routineDao.insert(r)
            Log.d("RoutinesViewModel", "Amount of routines in viewmodel: " + allRoutines.value?.size)
        }
    }
    fun selectRoutine(r: Routine){
        _routineSelected.value = r
    }

    fun updateRoutine(r: Routine){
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

    private fun notifyTrigger(){
/*
            viewModelScope.launch {
                try {
                    val signUpRequest = SignupRequest(mail, password)
                    val response =
                        ServerApi.retrofitService.postSignUp(signUpRequest)
                    if (response.isSuccessful) {
                        _signUpResult.value = SignUpResult.Success
                        Log.d("SignUpViewModel", "GUARDÓ EL USUARIO Y ANDA LA API ${response.code()} ${response.message()} ")
                    } else if (response.code() == 409) {
                        _signUpResult.value =
                            SignUpResult.Error("El usuario ya existe, elija uno distinto.")
                    }
                }
                catch (e: Exception) {
                    _signUpResult.value = SignUpResult.Error("Ha ocurrido un error con el servidor ${e.message.toString()}")
                }
            }
*/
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

    fun getRoutines():LiveData<MutableList<Routine>>{
        return allRoutines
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

