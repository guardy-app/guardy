package com.guardy.guardyapp.ui.contacts

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.services.NotificationEventHolder
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.ContactDao
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.NotificationItem
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.contacts.FriendshipRequestRequest
import kotlinx.coroutines.launch

class ContactsViewModel(private val contactDao: ContactDao) : ViewModel(){


    private val _allContacts = MutableLiveData<List<Contact>>()
    val allContacts: LiveData<List<Contact>> get() = _allContacts

    // This LiveData is updated to reflect the current status of the saveRoutine operation
    private val _saveContactStatus = MutableLiveData<GuardyTransactionResult<Contact>>()
    val saveContactStatus: LiveData<GuardyTransactionResult<Contact>> get() = _saveContactStatus

    private val _saveFriendshipStatus = MutableLiveData<GuardyTransactionResult<NotificationItem.FriendRequest>>()
    val saveFriendshipStatus: LiveData<GuardyTransactionResult<NotificationItem.FriendRequest>> get() = _saveFriendshipStatus

    private val _loadContactsStatus = MutableLiveData<GuardyTransactionResult<List<Contact>>>()
    val loadContactsStatus: LiveData<GuardyTransactionResult<List<Contact>>> get() = _loadContactsStatus

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

    init {
        loadContacts()

        // This observer is triggered when anther user accepts a friend request
        NotificationEventHolder.friendRequestAcceptedEvent.observeForever {
            if (it) {
                loadContacts()
                NotificationEventHolder.friendRequestAcceptedEvent.postValue(false)
            }
        }
    }
    fun loadContacts() {
        Log.d("ContactsViewModel", "Loading Contacts livedata for user: ${TokenManager.getUserId()}")
        _allContacts.value = emptyList()
        _loadContactsStatus.value = GuardyTransactionResult.Loading

        viewModelScope.launch {
            TokenManager.checkTokenValidity()
        }

        viewModelScope.launch {
            if(TokenManager.tokenIsValid2()) {
                try {
                    // TODO:
                    //  Esto deberia estar wrappeado en un response para poder chequear que el resultado es success
                    val res = ServerApi.retrofitService.getContacts(
                        "Bearer ${
                            TokenManager.getToken().toString()
                        }"
                    )
                    if (res.isSuccessful) {
                        _allContacts.value = res.body()
                        _loadContactsStatus.value = GuardyTransactionResult.Success(res.body()!!)
                    }
                } catch (e: Exception) {
                    Log.d("ContactsViewModel", "Error loading contacts")
                    e.printStackTrace()
                    _loadContactsStatus.value = GuardyTransactionResult.Error(e)
                }
            }
        }
    }


    fun getContactsByIds(ids : List<String>) : List<Contact>? {
        return _allContacts.value?.filter { contact -> contact.id in ids }
    }

    fun getContactById(id :String) : Contact? {
        return _allContacts.value?.find { contact -> contact.id == id }
    }

    fun getContactByEmail(email :String) : Contact? {
        return _allContacts.value?.find { contact -> contact.mail == email }
    }

    fun addContact(contact: Contact) {
        _saveContactStatus.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            if(TokenManager.tokenIsValid2()) {
                try {
                    val request = FriendshipRequestRequest(contact.mail)
                    val response =
                        ServerApi.retrofitService.sendFriendRequest(
                            "Bearer ${
                                TokenManager.getToken().toString()
                            }", request
                        )
                    if (response.isSuccessful) {
                        _saveContactStatus.value = GuardyTransactionResult.Success(contact)
                    } else {
                        _saveContactStatus.value =
                            GuardyTransactionResult.Error(Exception("Failed to send friend request from backend"))
                    }
                } catch (e: Exception) {
                    _saveContactStatus.value = GuardyTransactionResult.Error(e)
                    e.printStackTrace()
                }
            }
        }
    }

    fun removeContact(contact: Contact){
        _saveContactStatus.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            if(TokenManager.tokenIsValid2()) {
                try {
                    val response =
                        ServerApi.retrofitService.deleteContact(
                            "Bearer ${
                                TokenManager.getToken().toString()
                            }", contact.id
                        )
                    if (response.isSuccessful) {
                        _saveContactStatus.value = GuardyTransactionResult.Success(contact)
                    } else {
                        _saveContactStatus.value =
                            GuardyTransactionResult.Error(Exception("Failed to remove friend from backend"))
                    }
                } catch (e: Exception) {
                    _saveContactStatus.value = GuardyTransactionResult.Error(e)
                    e.printStackTrace()
                }
            }
        }
    }

    suspend fun acceptContact(friendshipRequest: NotificationItem.FriendRequest){
        if(TokenManager.tokenIsValid2()) {
            try {
                val response =
                    ServerApi.retrofitService.acceptContact(
                        "Bearer ${
                            TokenManager.getToken().toString()
                        }", friendshipRequest.friendshipRequestId
                    )
                if (response.isSuccessful) {
                    _saveFriendshipStatus.value = GuardyTransactionResult.Success(friendshipRequest)
                } else {
                    _saveFriendshipStatus.value =
                        GuardyTransactionResult.Error(Exception("Failed to accept friend from backend"))
                }
            } catch (e: Exception) {
                _saveFriendshipStatus.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }

    }

    suspend fun declineContact(friendshipRequest: NotificationItem.FriendRequest){
        if(TokenManager.tokenIsValid2()) {
            try {
                val response =
                    ServerApi.retrofitService.declineContact(
                        "Bearer ${
                            TokenManager.getToken().toString()
                        }", friendshipRequest.friendshipRequestId
                    )
                if (response.isSuccessful) {
                    _saveFriendshipStatus.value = GuardyTransactionResult.Success(friendshipRequest)
                } else {
                    _saveFriendshipStatus.value =
                        GuardyTransactionResult.Error(Exception("Failed to decline friend from backend"))
                }
            } catch (e: Exception) {
                _saveFriendshipStatus.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }
        }
}

/**
 * Factory class to instantiate the [ViewModel] instance.
 */
class ContactsViewModelFactory(private val contactDao: ContactDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ContactsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ContactsViewModel(contactDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
