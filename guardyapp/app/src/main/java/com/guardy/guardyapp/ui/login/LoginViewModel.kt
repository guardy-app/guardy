package com.guardy.guardyapp.ui.login

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.UserDao
import com.guardy.guardyapp.model.User
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.login.LoginResponse
import kotlinx.coroutines.launch
import okhttp3.RequestBody
import retrofit2.Response
import java.security.Guard
import kotlin.math.log

class LoginViewModel(private val userDao: UserDao) : ViewModel() {

    private val _loginResult = MutableLiveData<GuardyTransactionResult<User>>()
    val loginResult: LiveData<GuardyTransactionResult<User>> = _loginResult

    private suspend fun upsertUser(user: User) {
        userDao.upsert(user)
    }

    private suspend fun validateLoginWithBackend(
        mail: String, password: String
    ): Response<LoginResponse> {
        return ServerApi.retrofitService.postLogin(
            RequestBody.create(null, mail),
            RequestBody.create(null, password),
            RequestBody.create(null, TokenManager.getFirebaseToken() ?: "")
        )
    }

    fun login(mail: String, password: String) {
        // Aquí puedes implementar la lógica de inicio de sesión y manejar el resultado
        // Verifica las credenciales con una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica de autenticación básica

        // TODO: esto es solo temporario
        if (mail.startsWith("admin")) {
            viewModelScope.launch {
                // TODO: este ID, name y lastname deberia sacarse de la respuesta de la API
                val dummyId = mail
                val user = User(dummyId, "", "", 10, "", mail)
                upsertUser(user)
                TokenManager.saveToken(dummyId)
                TokenManager.saveUserId(dummyId) // TODO: este ID deberia sacarse de la respuesta de la API
                TokenManager.setDebugMode(true)

                _loginResult.value = GuardyTransactionResult.Success(user)
            }
            return
        }

        _loginResult.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            try {
                val loginResponse = validateLoginWithBackend(mail, password)
                if (loginResponse.isSuccessful) {
                    // TODO: este ID, name y lastname deberia sacarse de la respuesta de la API
                    val dummyId = mail
                    val user = User(dummyId, "a", "a", 10, "", mail)
                    upsertUser(user)
                    TokenManager.saveToken(loginResponse.body()!!.access_token)
                    TokenManager.saveUserId(dummyId) // TODO: este ID deberia sacarse de la respuesta de la API
                    TokenManager.setDebugMode(false)
                    _loginResult.value = GuardyTransactionResult.Success(user)
                } else {
                    _loginResult.value =
                        GuardyTransactionResult.Error(Exception("Failed to validate login from backend"))
                }
            } catch (e: Exception) {
                _loginResult.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }
    }
}

class LoginViewModelFactory(private val userDao: UserDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST") return LoginViewModel(userDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}