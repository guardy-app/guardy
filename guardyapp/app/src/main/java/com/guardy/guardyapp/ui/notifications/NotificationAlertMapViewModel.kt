package com.guardy.guardyapp.ui.notifications

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch

class NotificationAlertMapViewModel: ViewModel()  {

    private val _userLiveData = MutableLiveData<List<UserLiveData>>()
    val userLiveData: LiveData<List<UserLiveData>> = _userLiveData


    private val _retrieveStatus = MutableLiveData<GuardyTransactionResult<List<UserLiveData>>>()
    val retrieveStatus: LiveData<GuardyTransactionResult<List<UserLiveData>>> get() = _retrieveStatus


    fun fetchLocation(alertid : String){
        _retrieveStatus.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            val res = ServerApi.retrofitService.getLocationList(
                "Bearer ${
                    TokenManager.getToken().toString()
                }",
                alertid
            )

            if (res.isSuccessful) {
                _userLiveData.value = res.body()
                _retrieveStatus.value = GuardyTransactionResult.Success(res.body()!!)
            } else {
                _retrieveStatus.value = GuardyTransactionResult.UserError(res.message())
            }
        }
    }

}