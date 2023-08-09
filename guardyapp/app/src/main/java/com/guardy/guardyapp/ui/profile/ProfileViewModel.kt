package com.guardy.guardyapp.ui.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.guardy.guardyapp.data.TokenManager

class ProfileViewModel : ViewModel() {

    fun logout(){
        TokenManager.saveToken("")
    }

}