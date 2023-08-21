package com.guardy.guardyapp.ui.contacts

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.ContactDao
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.Routine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class ContactsViewModel(private val contactDao: ContactDao) : ViewModel(){


    private val _allContacts by lazy { MutableLiveData<List<Contact>>() }
    val allContacts: LiveData<List<Contact>> get() = _allContacts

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



    /**
     * ACÁ HAY QUE MANDAR LA INFO AL SV, Y CUANDO EL SV NOS MANDE EL OK, RECIEN AHI AGREGAR EL CONTACTO
     */
    fun addContact(mail : String) : Boolean{
        var result = true

        if (mail.isNotEmpty() && isValidEmail(mail)) {

            viewModelScope.launch {
                if (contactDao.getContact(mail).firstOrNull() == null) {
                    val dummyId = java.util.UUID.randomUUID().toString()
                    val contact = Contact(dummyId,"s","s",mail)
                    insertContact(contact)
                } else {
                    result = false
                }
            }
        }
        else{
            result = false
        }

        /*
        viewModelScope.launch {
            try {
                var createContactRequest = CreateContactRequest("a","a","")

                val response =
                    ServerApi.retrofitService.postContact("Bearer ${TokenManager.getToken().toString()}",createContactRequest )
                if (response.isSuccessful) {
                    deleteContact(contact)
                } else {
                    result = false
                }
            }
            catch (e: Exception) {
                result = false
            }
        }

         */


        return result
    }

    fun removeContact(contact: Contact) : Boolean{
        var result = true

        viewModelScope.launch {
            deleteContact(contact)
        }

        /*
        viewModelScope.launch {
            try {
                val response =
                    ServerApi.retrofitService.deleteContact("Bearer ${TokenManager.getToken().toString()}", contact.id)
                if (response.isSuccessful) {
                    deleteContact(contact)
                } else {
                    result = false
                }
            }
            catch (e: Exception) {
                result = false
            }
        }

         */

        return result
    }

    private fun insertContact(contact : Contact) {
        viewModelScope.launch {
            contactDao.insert(contact)
        }
    }

    private fun deleteContact(contact : Contact) {
        viewModelScope.launch {
            contactDao.delete(contact)
        }
    }

    private fun isValidEmail(email: String): Boolean {
        val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,4}")
        return emailRegex.matches(email)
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
