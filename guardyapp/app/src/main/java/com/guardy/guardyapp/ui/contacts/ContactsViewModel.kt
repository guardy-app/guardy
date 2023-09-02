package com.guardy.guardyapp.ui.contacts

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.ContactDao
import com.guardy.guardyapp.model.Alarm
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.StateType
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.contacts.CreateContactRequest
import com.guardy.guardyapp.network.routines.ActiveRoutineRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class ContactsViewModel(private val contactDao: ContactDao) : ViewModel(){


    private val _allContacts by lazy { MutableLiveData<List<Contact>>() }
    val allContacts: LiveData<List<Contact>> get() = _allContacts

    // This LiveData is updated to reflect the current status of the saveRoutine operation
    private val _saveContactStatus = MutableLiveData<GuardyTransactionResult<Contact>>()
    val saveContactStatus: LiveData<GuardyTransactionResult<Contact>> get() = _saveContactStatus

    private val contactsObserver = Observer<List<Contact>> { contacts ->
        _allContacts.value = contacts
    }
    fun loadContacts() {
        Log.d("ContactsViewModel", "Loading Contacts livedata for user: ${TokenManager.getUserId()}")

        // Set the LiveData to an empty list initially.
        _allContacts.value = emptyList()

        // Observe the routines from the database for the current user.
        // The routinesObserver will update _allRoutines LiveData whenever the data changes.
        contactDao.getContactsForUser(TokenManager.getUserId()).asLiveData().observeForever(contactsObserver)
    }

    override fun onCleared() {
        super.onCleared()
        // Remove the observer when the ViewModel is cleared to prevent memory leaks
        // and unwanted updates when the ViewModel is no longer in use.
        _allContacts.removeObserver(contactsObserver)
    }

    fun getContacts(): LiveData<List<Contact>> {
        return contactDao.getContactsForUser(TokenManager.getUserId()).asLiveData()
    }



    /**
     * ACÁ HAY QUE MANDAR LA INFO AL SV, Y CUANDO EL SV NOS MANDE EL OK, RECIEN AHI AGREGAR EL CONTACTO
     */
    suspend fun sendAddContactToBackend(mail : String){
        var createContactRequest = CreateContactRequest("a","a","")

        try {
            val response =
                ServerApi.retrofitService.postContact("Bearer ${TokenManager.getToken().toString()}",createContactRequest )

            if (response.isSuccessful) {

            } else {

            }
        } catch (e: Exception) {

        }
    }

    suspend fun sendRemoveContactToBackend(contact: Contact){
        try {
            val response =
                ServerApi.retrofitService.deleteContact("Bearer ${TokenManager.getToken().toString()}",contact.id )

            if (response.isSuccessful) {

            } else {

            }
        } catch (e: Exception) {

        }
    }

    fun addContact(contact: Contact) {
        _saveContactStatus.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            try {
                // sendAddContactToBackend(contact.mail)
                if (contactDao.getContact(contact.mail).firstOrNull() == null) {
                    insertContact(contact)
                    _saveContactStatus.value = GuardyTransactionResult.Success(contact)
                } else {
                    _saveContactStatus.value = GuardyTransactionResult.Error(Exception("Failed to get ID from backend"))
                }
            } catch (e: Exception) {
                _saveContactStatus.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }
    }

    fun removeContact(contact: Contact){
        _saveContactStatus.value = GuardyTransactionResult.Loading
        viewModelScope.launch {
            try {
                // sendRemoveContactToBackend(contact)
                deleteContact(contact)
                _saveContactStatus.value = GuardyTransactionResult.Success(contact)
            } catch (e: Exception) {
                _saveContactStatus.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }
    }

    private suspend fun insertContact(contact : Contact) {
        Log.d("ContactsViewModel", "Inserting contact: $contact")
            contactDao.insert(contact)
    }

    private suspend fun deleteContact(contact : Contact) {
        Log.d("ContactsViewModel", "Deleting contact: $contact")
            contactDao.delete(contact)
    }

    fun getContactById(id :String) : Flow<Contact> {
        return contactDao.getContact(id)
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
