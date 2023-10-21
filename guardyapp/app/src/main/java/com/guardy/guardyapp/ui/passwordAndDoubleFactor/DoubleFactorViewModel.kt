package com.guardy.guardyapp.ui.passwordAndDoubleFactor

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.forbiddenPassword.CreateResetPasswordRequest
import com.guardy.guardyapp.network.forbiddenPassword.UpdatePasswordRequest
import kotlinx.coroutines.launch

class DoubleFactorViewModel : ViewModel() {

    private val _verificationCode = MutableLiveData<Int>()
    val verificationCode: LiveData<Int> get() = _verificationCode

    private val _userEmail = MutableLiveData<String>()
    val userEmail: LiveData<String> get() = _userEmail

    private val _saveStatus = MutableLiveData<GuardyTransactionResult<Boolean>>()
    val saveStatus: LiveData<GuardyTransactionResult<Boolean>> get() = _saveStatus

    fun submitForgotPassword(email : String){
        viewModelScope.launch {
            try {
                val createResetPasswordRequest = CreateResetPasswordRequest(email)
                val response =
                    ServerApi.retrofitService.postCreateResetPassword(createResetPasswordRequest)
                if(response.isSuccessful){
                    _saveStatus.value = GuardyTransactionResult.Success(true)
                    _verificationCode.value = response.body()
                    _userEmail.value = email
                } else {
                    _saveStatus.value = GuardyTransactionResult.Error(Exception("Fail"))
                }
            }
            catch (e: Exception) {
                _saveStatus.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }
    }

    fun submitVerificationSignUp(){

    }

    fun submitResetPassword(confirmNewPassword : String){
        viewModelScope.launch {
            try {
                val updatePasswordRequest = UpdatePasswordRequest(verificationCode.value!!.toInt(),userEmail.value.toString(),confirmNewPassword)
                val response =
                    ServerApi.retrofitService.putUpdateResetPassword(updatePasswordRequest)
                if(response.isSuccessful){
                    _saveStatus.value = GuardyTransactionResult.Success(true)
                } else {
                    _saveStatus.value = GuardyTransactionResult.Error(Exception("Fail"))
                }
            }
            catch (e: Exception) {
                _saveStatus.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }
    }

}