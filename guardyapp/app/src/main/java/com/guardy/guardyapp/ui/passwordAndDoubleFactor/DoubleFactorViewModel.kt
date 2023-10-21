package com.guardy.guardyapp.ui.passwordAndDoubleFactor

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.forbiddenPassword.CreateResetPasswordRequest
import com.guardy.guardyapp.network.forbiddenPassword.UpdatePasswordRequest
import kotlinx.coroutines.launch

class DoubleFactorViewModel : ViewModel() {

    private val _verificationCode = MutableLiveData<Int>()
    private val verificationCode: LiveData<Int> get() = _verificationCode

    private val _userEmail = MutableLiveData<String>()
    private val userEmail: LiveData<String> get() = _userEmail

    private val _saveStatusForgotPassword = MutableLiveData<GuardyTransactionResult<Boolean>>()
    val saveStatusForgotPassword: LiveData<GuardyTransactionResult<Boolean>> get() = _saveStatusForgotPassword

    private val _saveStatusResetPassword = MutableLiveData<GuardyTransactionResult<Boolean>>()
    val saveStatusResetPassword: LiveData<GuardyTransactionResult<Boolean>> get() = _saveStatusResetPassword


    fun submitForgotPassword(email : String){
        viewModelScope.launch {
            try {
                val createResetPasswordRequest = CreateResetPasswordRequest(email)
                val response =
                    ServerApi.retrofitService.postCreateResetPassword(createResetPasswordRequest)
                if(response.isSuccessful){
                    _saveStatusForgotPassword.value = GuardyTransactionResult.Success(true)
                    _userEmail.value = email
                    Log.d("DoubleFactorViewModel", "submitForgotPassword isSuccessful: ${response.body()} $email")
                } else {
                    _saveStatusForgotPassword.value = GuardyTransactionResult.Error(Exception("Fail"))
                }
            }
            catch (e: Exception) {
                _saveStatusForgotPassword.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }
    }

    fun submitVerificationSignUp(){

    }

    fun submitResetPassword(confirmNewPassword : String){
        Log.d("DoubleFactorViewModel", "submitResetPassword: ${verificationCode.value} $confirmNewPassword ${userEmail.value}")
        viewModelScope.launch {
            try {
                val updatePasswordRequest = UpdatePasswordRequest(verificationCode.value!!,confirmNewPassword,userEmail.value!!)
                val response =
                    ServerApi.retrofitService.putUpdateResetPassword(updatePasswordRequest)
                if(response.isSuccessful){
                    _saveStatusResetPassword.value = GuardyTransactionResult.Success(true)
                    Log.d("DoubleFactorViewModel", "submitResetPassword isSuccessful: ${response.body()}")
                } else {
                    _saveStatusResetPassword.value = GuardyTransactionResult.Error(Exception("Fail"))
                    Log.d("DoubleFactorViewModel", "submitResetPassword Error Exception: ${response.body()}")
                }
            }
            catch (e: Exception) {
                _saveStatusResetPassword.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
                Log.d("DoubleFactorViewModel", "submitResetPassword Error Exception: ${e.message}")
            }
        }
    }

    fun setUserCode(code : Int){
        _verificationCode.value = code
    }

}

class DoubleFactorViewModelFactory() : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DoubleFactorViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DoubleFactorViewModel() as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}