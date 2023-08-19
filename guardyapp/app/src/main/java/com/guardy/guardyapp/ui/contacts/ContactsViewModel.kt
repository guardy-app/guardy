package com.guardy.guardyapp.ui.contacts

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.ContactDao
import com.guardy.guardyapp.model.contact.Contact
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.contacts.CreateContactRequest
import com.guardy.guardyapp.network.routines.ActiveRoutineRequest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class ContactsViewModel(private val contactDao: ContactDao) : ViewModel(){

    val allContacts: LiveData<MutableList<Contact>> = contactDao.getContacts().asLiveData()


    /**
     * ACÁ HAY QUE MANDAR LA INFO AL SV, Y CUANDO EL SV NOS MANDE EL OK, RECIEN AHI AGREGAR EL CONTACTO
     */
    fun addContact(mail : String) : Boolean{
        var result = true

        if (mail.isNotEmpty() && isValidEmail(mail)) {

            viewModelScope.launch {
                if (contactDao.getContact(mail).firstOrNull() == null) {
                    val contact = Contact("a","s","s",mail)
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
