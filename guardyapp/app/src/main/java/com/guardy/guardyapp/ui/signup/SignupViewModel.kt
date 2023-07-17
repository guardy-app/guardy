package com.guardy.guardyapp.ui.signup

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.repositorios.RepoUsuarios
import com.guardy.guardyapp.model.usuario.Usuario
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.ServerApiService
import kotlinx.coroutines.launch


class SignUpViewModel : ViewModel() {
    private val _signUpResult = MutableLiveData<SignUpResult>()
    val signUpResult: LiveData<SignUpResult> = _signUpResult

/*    fun signUp(
        name: String,
        lastName: String,
        mail: String,
        password: String
    ) {
        // Aquí puedes implementar la lógica de registro y manejar el resultado
        // Guarda las credenciales en una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica básica de registro
        if (name.isNotEmpty() && lastName.isNotEmpty() && mail.isNotEmpty() && password.isNotEmpty()) {
            if (!RepoUsuarios.existeElUsuario(mail)) {
                RepoUsuarios.agregarUsuario(
                    usuario = Usuario(
                        name,
                        lastName,
                        mail,
                        password
                    )
                )
                _signUpResult.value = SignUpResult.Success
            } else {
                _signUpResult.value =
                    SignUpResult.Error("El usuario ya existe, elija uno distinto.")
            }
        } else {
            _signUpResult.value = SignUpResult.Error("Por favor, completa todos los campos")
        }
    }
*/


    fun signUp(
        name: String,
        lastName: String,
        mail: String,
        password: String
    ) {
        // Aquí puedes implementar la lógica de registro y manejar el resultado
        // Guarda las credenciales en una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica básica de registro
        if (name.isNotEmpty() && lastName.isNotEmpty() && mail.isNotEmpty() && password.isNotEmpty()) {
            if (this.existeElUsuario(mail)) {
                viewModelScope.launch {
                    try {
                        ServerApi.retrofitService.postSignUp(mail,password)
                    } catch (e: Exception) {

                    }
                }
                _signUpResult.value = SignUpResult.Success
            } else {
                _signUpResult.value =
                    SignUpResult.Error("El usuario ya existe, elija uno distinto.")
            }
        } else {
            _signUpResult.value = SignUpResult.Error("Por favor, completa todos los campos")
        }
    }

    private fun getUsuariosDelServer(): List<Usuario> {
        var users : List<Usuario> = mutableListOf()

        viewModelScope.launch {
            try {
                users = ServerApi.retrofitService.getUsers()
            } catch (e: Exception) {

            }
        }

        return users
    }

    private fun existeElUsuario(mail : String) : Boolean{
        return getUsuariosDelServer().map { usuario: Usuario -> usuario.mail }.contains(mail)
    }

}

sealed class SignUpResult {
    object Success : SignUpResult()
    data class Error(val message: String) : SignUpResult()
}