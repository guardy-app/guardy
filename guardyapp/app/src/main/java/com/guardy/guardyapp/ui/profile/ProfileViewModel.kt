package com.guardy.guardyapp.ui.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.ContactDao
import com.guardy.guardyapp.data.daos.UserDao
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.User
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import kotlinx.coroutines.flow.Flow

class ProfileViewModel(private val userDao: UserDao) : ViewModel() {


    fun getUserById(id: String): Flow<User> {
        return userDao.getUser(id)
    }
    fun logout(){
        TokenManager.saveToken("")
    }

}

/**
 * Factory class to instantiate the [ViewModel] instance.
 */
class ProfileViewModelFactory(private val userDao: UserDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ProfileViewModel(userDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}