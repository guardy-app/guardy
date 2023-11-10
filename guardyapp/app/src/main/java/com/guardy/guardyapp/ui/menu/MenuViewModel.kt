package com.guardy.guardyapp.ui.menu

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager

class MenuViewModel : ViewModel() {

    val result = MutableLiveData<GuardyTransactionResult<String>>()

    fun updatePin(newPin: String) {

        /*result.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            try {
                val response = ServerApi.retrofitService.updatePIN(
                    "Bearer ${
                        TokenManager.getToken().toString()
                    }", newPin)
                    if (response.isSuccessful) {
                        result.value = GuardyTransactionResult.Success("PIN actualizado con exito")
                    } else {
                        result.value = GuardyTransactionResult.UserError("Error al actualizar PIN")
                    }
            } catch (e: Exception) {
                result.value = GuardyTransactionResult.Error(e)
                Log.e("MenuViewModel", "Error al actualizar PIN", e)
            }
        }*/
    }

    fun setSubtleNotification(title: String, message: String) {
        TokenManager.setSubtleNotification(title, message)
    }
}
