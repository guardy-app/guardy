package com.guardy.guardyapp.ui.maps

import android.util.Log
import androidx.lifecycle.MutableLiveData
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch
import java.util.TimerTask

object MapRepository {

    var locationActive = false

    fun changeState(boolean: Boolean){
        locationActive = boolean
    }
}