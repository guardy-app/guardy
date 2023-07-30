package com.guardy.guardyapp.ui.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.user.TokenManager
import com.guardy.guardyapp.model.user.User
import com.guardy.guardyapp.model.user.UserDao
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch
import okhttp3.RequestBody

class LoginViewModel(private val userDao: UserDao) : ViewModel() {

    private val user: LiveData<User> = userDao.getUser().asLiveData()

    private val _loginResult = MutableLiveData<LoginResult>()
    val loginResult: LiveData<LoginResult> = _loginResult

    /**
     * Retrieves the user
     */
    fun retrieveUser(): LiveData<User> {
        return userDao.getUser().asLiveData()
    }

    /**
     * Updates an existing Item in the database.
     */
    private fun upsertUser(
        name: String,
        lastName: String,
        mail: String,
    ) {
        val updatedUser =  User(1,name,lastName,mail)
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
        if (mail == "admin"){


            upsertUser("asdsa","asdsa",mail)

            // TODO: reemplazar con token de API
            val dummyToken = "adssdas"
            TokenManager.saveToken(dummyToken)

            _loginResult.value = LoginResult.Success
            return
        }

        if (mail.isNotEmpty() && password.isNotEmpty()) {
            viewModelScope.launch {
                try {
                    val response =
                        ServerApi.retrofitService.postLogin(RequestBody.create(null, mail),RequestBody.create(null, password))
                    _loginResult.value =
                        LoginResult.Error("Que codigo tira: ${response.code()}")
                    if (response.isSuccessful) {
                        upsertUser("asdsa","asdsa",mail)
                        TokenManager.saveToken(response.body()!!.access_token)
                        _loginResult.value = LoginResult.Success
                    } else {
                        _loginResult.value =
                            LoginResult.Error("Credenciales inválidas")
                    }
                } catch (e: Exception) {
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