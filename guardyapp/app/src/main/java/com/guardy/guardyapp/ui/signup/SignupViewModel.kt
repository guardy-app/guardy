package com.guardy.guardyapp.ui.signup

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.signup.SignupRequest
import kotlinx.coroutines.launch


class SignUpViewModel : ViewModel() {
    private val _signUpResult = MutableLiveData<GuardyTransactionResult<Unit>>()
    val signUpResult: LiveData<GuardyTransactionResult<Unit>> = _signUpResult

    fun signUp(
        name: String,
        lastName: String,
        bornDate: String,
        mail: String,
        password: String
    ) {
        _signUpResult.value = GuardyTransactionResult.Loading("Registrandose...")

        viewModelScope.launch {
            try {
                val signUpRequest = SignupRequest(mail, password, name, lastName, bornDate)
                val response = ServerApi.retrofitService.postSignUp(signUpRequest)

                if (response.isSuccessful) {
                    _signUpResult.value = GuardyTransactionResult.Success(Unit)
                    // Log success
                } else {
                    // Handle different types of errors and update _signUpResult accordingly
                    _signUpResult.value = GuardyTransactionResult.Error(Exception("Ocurrió un error y no se pudo registrar tu cuenta, intentá de nuevo"))
                }
            } catch (e: Exception) {
                _signUpResult.value = GuardyTransactionResult.Error(e)
                // Log exception
            }
        }
    }
}
