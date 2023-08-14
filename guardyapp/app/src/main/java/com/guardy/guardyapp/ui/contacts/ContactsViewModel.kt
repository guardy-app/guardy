package com.guardy.guardyapp.ui.contacts

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.daos.ContactDao
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.model.contact.Contact
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.model.routine.TriggerType
import com.guardy.guardyapp.ui.routines.RoutineResult
import com.guardy.guardyapp.ui.routines.RoutinesViewModel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class ContactsViewModel(private val contactDao: ContactDao) : ViewModel(){

    private var _contactResult = MutableLiveData<ContactResult>()
    var contactResult: LiveData<ContactResult> = _contactResult

    val allContacts: LiveData<MutableList<Contact>> = contactDao.getContacts().asLiveData()


    /**
     * ACÁ HAY QUE MANDAR LA INFO AL SV, Y CUANDO EL SV NOS MANDE EL OK, RECIEN AHI AGREGAR EL CONTACTO
     */
    fun addContact(mail : String){
        if (!mail.isEmpty() && isValidEmail(mail)) {

            viewModelScope.launch {
                if (contactDao.getContact(mail).firstOrNull() == null) {
                    val contact = Contact(mail)
                    insertContact(contact)
                    _contactResult.value = ContactResult.Success
                } else {
                    _contactResult.value = ContactResult.Error("¡Ya tienes agregado ese contacto!")
                }
            }
        }
        else{
            _contactResult.value = ContactResult.Error("No se ha podido agregar al contacto")
        }
    }

    private fun insertContact(contact : Contact) {
        viewModelScope.launch {
            contactDao.insert(contact)
        }
    }

    private fun isValidEmail(email: String): Boolean {
        val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,4}")
        return emailRegex.matches(email)
    }

    fun resetContactResult(){
        _contactResult = MutableLiveData<ContactResult>()
        contactResult = _contactResult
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


sealed class ContactResult {
    object Success : ContactResult()
    data class Error(val message: String) : ContactResult()
}