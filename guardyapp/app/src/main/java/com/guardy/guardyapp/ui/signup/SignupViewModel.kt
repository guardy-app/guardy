package com.guardy.guardyapp.ui.signup

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.network.signup.SignupRequest
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch


class SignUpViewModel : ViewModel() {
    private val _signUpResult = MutableLiveData<SignUpResult>()
    val signUpResult: LiveData<SignUpResult> = _signUpResult

    fun signUp(
        name: String,
        lastName: String,
        bornDate: String,
        mail: String,
        password: String
    ) {
        // Aquí puedes implementar la lógica de registro y manejar el resultado
        // Guarda las credenciales en una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica básica de registro
        if (name.isNotEmpty() && lastName.isNotEmpty() && bornDate.isNotEmpty() && mail.isNotEmpty() && password.isNotEmpty()) {
            if (isValidEmail(mail)) {
                viewModelScope.launch {
                    try {
                        val signUpRequest = SignupRequest(mail, password, name, lastName, bornDate)
                        val response =
                            ServerApi.retrofitService.postSignUp(signUpRequest)
                        if (response.isSuccessful) {
                            _signUpResult.value = SignUpResult.Success
                            Log.d(
                                "SignUpViewModel",
                                "GUARDÓ EL USUARIO Y ANDA LA API ${response.code()} ${response.message()} "
                            )
                        } else if (response.code() == 409) {
                            _signUpResult.value =
                                SignUpResult.Error("El usuario ya existe, elija uno distinto.")
                        } else {
                            _signUpResult.value =
                                SignUpResult.Error("Ha ocurrido un error con el servidor ${response.code()} ${response.message()}")
                        }

                    } catch (e: Exception) {
                        _signUpResult.value =
                            SignUpResult.Error("Ha ocurrido un error con el servidor ${e.message.toString()}")
                        e.printStackTrace()

                    }
                }
            } else {
                _signUpResult.value = SignUpResult.Error("Por favor, ingresa un email válido")
            }
        } else {
            _signUpResult.value = SignUpResult.Error("Por favor, completa todos los campos")
        }

    }

    private fun isValidEmail(email: String): Boolean {
        val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,4}")
        return emailRegex.matches(email)
    }
}
sealed class SignUpResult {
    object Success : SignUpResult()
    data class Error(val message: String) : SignUpResult()
}