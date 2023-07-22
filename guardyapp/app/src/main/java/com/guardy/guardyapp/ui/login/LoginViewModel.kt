package com.guardy.guardyapp.ui.login

import android.content.Context
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.repositorios.RepoUsuarios
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch
import okhttp3.RequestBody

class LoginViewModel : ViewModel() {
    private val _loginResult = MutableLiveData<LoginResult>()
    val loginResult: LiveData<LoginResult> = _loginResult

/*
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
*/

    fun login(mail: String, password: String) {
        // Aquí puedes implementar la lógica de inicio de sesión y manejar el resultado
        // Verifica las credenciales con una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica de autenticación básica

        // TODO: esto es solo temporario
        if (mail == "admin"){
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
                    //    RepoUsuarios.getUsuario(response.body()!!.id.toInt())
                    //        .asignarToken(response.body()!!.access_token)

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

sealed class LoginResult {
    object Success : LoginResult()
    data class Error(val message: String) : LoginResult()
}