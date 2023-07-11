package com.guardy.guardyapp.ui.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.guardy.guardyapp.model.Usuario.RepoUsuarios

class LoginViewModel : ViewModel() {
    private val _loginResult = MutableLiveData<LoginResult>()
    val loginResult: LiveData<LoginResult> = _loginResult

    fun login(username: String, password: String) {
        // Aquí puedes implementar la lógica de inicio de sesión y manejar el resultado
        // Verifica las credenciales con una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica de autenticación básica
        if (RepoUsuarios.verificarCredenciales(username,password)) {
            _loginResult.value = LoginResult.Success
        } else {
            _loginResult.value = LoginResult.Error("Credenciales inválidas")
        }
    }
}

sealed class LoginResult {
    object Success : LoginResult()
    data class Error(val message: String) : LoginResult()
}