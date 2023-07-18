package com.guardy.guardyapp.ui.login

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.login.LoginRequest
import com.guardy.guardyapp.model.repositorios.RepoUsuarios
import com.guardy.guardyapp.model.signUp.SignupRequest
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.ui.signup.SignUpResult
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {
    private val _loginResult = MutableLiveData<LoginResult>()
    val loginResult: LiveData<LoginResult> = _loginResult

    fun login(mail: String, password: String) {
        // Aquí puedes implementar la lógica de inicio de sesión y manejar el resultado
        // Verifica las credenciales con una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica de autenticación básica
        if (RepoUsuarios.verificarCredenciales(mail,password)) {
            _loginResult.value = LoginResult.Success
        } else {
            _loginResult.value = LoginResult.Error("Credenciales inválidas")
        }
    }

/*
    fun login(mail: String, password: String) {
        // Aquí puedes implementar la lógica de inicio de sesión y manejar el resultado
        // Verifica las credenciales con una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica de autenticación básica

        if (mail.isNotEmpty() && password.isNotEmpty()) {
            viewModelScope.launch {
                try {
                    val response =
                        ServerApi.retrofitService.postLogin(mail, password)
                    if (response.isSuccessful) {
                        RepoUsuarios.getUsuario(response.body()!!.id.toString().toInt())
                            .asignarToken(response.body()!!.token)

                        _loginResult.value = LoginResult.Success
                    } else {
                        _loginResult.value =
                            LoginResult.Error("Credenciales inválidas")
                    }
                } catch (e: Exception) {
                    Log.d(
                        "LoginViewModel",
                        "Estoy en el catch del login porque hubo un error con la API"
                    )
                    _loginResult.value = LoginResult.Error("Ha ocurrido un error con el servidor")
                }
            }
        }
    }
    */

}

sealed class LoginResult {
    object Success : LoginResult()
    data class Error(val message: String) : LoginResult()
}