package com.guardy.guardyapp.ui.login

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.User
import com.guardy.guardyapp.data.daos.UserDao
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch
import okhttp3.RequestBody

class LoginViewModel(private val userDao: UserDao) : ViewModel() {

    private val user: LiveData<User> = userDao.getUser(TokenManager.getUserId()).asLiveData()

    private val _loginResult = MutableLiveData<LoginResult>()
    val loginResult: LiveData<LoginResult> = _loginResult

    /**
     * Retrieves the user
     */
    fun retrieveUser(): LiveData<User> {
        return userDao.getUser(TokenManager.getUserId()).asLiveData()
    }

    /**
     * Updates an existing Item in the database.
     */
    private fun upsertUser(
        name: String,
        lastName: String,
        mail: String,
        id: String
    ) {
        val updatedUser =  User(id, name, lastName, mail)
        upsertUser(updatedUser)
    }


    private fun upsertUser(user: User) {
        viewModelScope.launch {
            userDao.upsert(user)
        }
    }


    fun login(mail: String, password: String) {
        // Aquí puedes implementar la lógica de inicio de sesión y manejar el resultado
        // Verifica las credenciales con una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica de autenticación básica

        // TODO: esto es solo temporario
        if (mail.startsWith("admin")){
            val dummyId = mail
            val dummyToken = java.util.UUID.randomUUID().toString()
            upsertUser("randomName_$dummyId", "randomLastName_$dummyId", mail, dummyId)

            TokenManager.saveToken(dummyToken)
            TokenManager.saveUserId(dummyId)
            TokenManager.setDebugMode(true)

            _loginResult.value = LoginResult.Success
            return
        }

        if (mail.isNotEmpty() && password.isNotEmpty()) {
            viewModelScope.launch {
                try {
                    val response =
                        ServerApi.retrofitService.postLogin(RequestBody.create(null, mail),RequestBody.create(null, password))
                    if (response.isSuccessful) {

                        // TODO: este ID, name y lastname deberia sacarse de la respuesta de la API
                        val dummyId = mail
                        upsertUser("randomName_$dummyId", "randomLastName_$dummyId", mail, dummyId)

                        TokenManager.saveToken(response.body()!!.access_token)
                        TokenManager.saveUserId(dummyId) // TODO: este ID deberia sacarse de la respuesta de la API
                        TokenManager.setDebugMode(false)


                        _loginResult.value = LoginResult.Success
                    } else {
                        _loginResult.value =
                            LoginResult.Error("Credenciales inválidas")
                    }
                } catch (e: Exception) {
                    Log.d("LoginViewModel", "Error: ${e.message}")
                    _loginResult.value = LoginResult.Error("Ha ocurrido un error con el servidor")
                }
            }
        } else {
            _loginResult.value = LoginResult.Error("Credenciales vacías")
        }


    }

}

class LoginViewModelFactory(private val userDao: UserDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LoginViewModel(userDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

sealed class LoginResult {
    object Success : LoginResult()
    data class Error(val message: String) : LoginResult()
}