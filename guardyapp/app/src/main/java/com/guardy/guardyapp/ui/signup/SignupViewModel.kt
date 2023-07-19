package com.guardy.guardyapp.ui.signup

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.repositorios.RepoUsuarios
import com.guardy.guardyapp.model.signUp.SignupRequest
import com.guardy.guardyapp.model.usuario.Usuario
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.ServerApiService
import kotlinx.coroutines.launch


class SignUpViewModel : ViewModel() {
    private val _signUpResult = MutableLiveData<SignUpResult>()
    val signUpResult: LiveData<SignUpResult> = _signUpResult
/*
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
            if (!RepoUsuarios.existeElUsuario(mail)) {
                RepoUsuarios.agregarUsuario(
                    usuario = Usuario(0,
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
            viewModelScope.launch {
                try {
                    val signUpRequest = SignupRequest(mail, password)
                    _signUpResult.value =
                        SignUpResult.Error("A ver que esta pasando, ${ServerApi.retrofitService.postSignUp(signUpRequest).raw().body()}")
                    val response =
                        ServerApi.retrofitService.postSignUp(signUpRequest)
                    if (response.isSuccessful) {
                        if(RepoUsuarios.verificarCredenciales(mail,password)){
                        val usuario = Usuario(response.body()!!.id.toInt(),
                            name,
                            lastName,
                            mail,
                            password
                        )
                        RepoUsuarios.agregarUsuario(usuario)

                        _signUpResult.value = SignUpResult.Success
                        Log.d("SignUpViewModel","GUARDÓ EL USUARIO Y ANDA LA API")
                        } else {
                            _signUpResult.value =
                                SignUpResult.Error("El usuario ya existe, elija uno distinto., $response.message()")
                            Log.d("SignUpViewModel",response.message())
                        }
                }else{
                  //  _signUpResult.value = SignUpResult.Error("Ha ocurrido un error con el servidor -> ERROR ${response.code()}.")
                        Log.d("SignUpViewModel",response.message())
            }
                }
                 catch (e: Exception) {
                     Log.d("Excepcion",e.message.toString())
                    Log.d("SignUpViewModel","Estoy en el catch del signUp porque hubo un error con la API")
                    _signUpResult.value = SignUpResult.Error("Ha ocurrido un error con el servidor")
                }
            }
        } else {
            _signUpResult.value = SignUpResult.Error("Por favor, completa todos los campos")
        }
    }

}

sealed class SignUpResult {
    object Success : SignUpResult()
    data class Error(val message: String) : SignUpResult()
}