package com.guardy.guardyapp.ui.signup

import android.annotation.SuppressLint
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.guardy.guardyapp.model.Usuario.RepoUsuarios
import com.guardy.guardyapp.model.Usuario.Usuario

class SignUpViewModel : ViewModel() {
    private val _signUpResult = MutableLiveData<SignUpResult>()
    val signUpResult: LiveData<SignUpResult> = _signUpResult

    @SuppressLint("SuspiciousIndentation")
    fun signUp(name: String, lastName : String, mail: String, username: String, password: String) : Boolean {
        // Aquí puedes implementar la lógica de registro y manejar el resultado
        // Guarda las credenciales en una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica básica de registro
        if (name.isNotEmpty() && lastName.isNotEmpty() && mail.isNotEmpty() && username.isNotEmpty() && password.isNotEmpty()) {
            if(!RepoUsuarios.existeElUsuario(username)) {
                RepoUsuarios.agregarUsuario(
                    usuario = Usuario(
                        name,
                        lastName,
                        mail,
                        username,
                        password
                    )
                )
                _signUpResult.value = SignUpResult.Success
                return true
            }
            else{
            _signUpResult.value = SignUpResult.Error("El usuario ya existe, elija uno distinto.")
                return false
            }
        } else {
            _signUpResult.value = SignUpResult.Error("Por favor, completa todos los campos")
            return false
        }
    }
}

sealed class SignUpResult {
    object Success : SignUpResult()
    data class Error(val message: String) : SignUpResult()
}