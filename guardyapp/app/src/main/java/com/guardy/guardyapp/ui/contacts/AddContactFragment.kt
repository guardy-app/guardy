package com.guardy.guardyapp.ui.contacts

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentAddContactBinding
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.TriggerType
import kotlin.random.Random

class AddContactFragment  : Fragment(){

    private val viewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    private var _binding: FragmentAddContactBinding? = null
    private val binding get() = _binding!!


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddContactBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            addContactFragment = this@AddContactFragment
            addContactViewModel = viewModel
        }
    }

    private fun isValidEmail(email: String): Boolean {
        val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,4}")
        return emailRegex.matches(email)
    }

    private fun validateFields(): Boolean{
        // Validate fields here, if fields are empty show error message to the user
        val contactMail = binding.emailAdded.text
        var valid = true
        if (contactMail.isEmpty() || !isValidEmail(contactMail.toString()) ){
            binding.emailAdded.error = "El mail indicado es incorrecto"
            valid = false
        }
        return valid
    }

    fun saveAddContactButtonPressed(){
        if (validateFields()) {
            val mail = binding.emailAdded.text

            val contact = Contact(mail.toString(),"${Random.nextInt(1001)}","Juan","Rodriguez")
           Log.d("AddContactFragment", "New contact created: $mail")

            addContact(contact)
        }
    }

    fun addContact(contact: Contact) {

        viewModel.addContact(contact)
        viewModel.saveContactStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("AddContactFragment", "Success")
                    goToAllContacts()
                    showErrorMessage("Aviso", "Contacto ${binding.emailAdded.text} agregado.")
                }

                is GuardyTransactionResult.Error -> {
                    Log.d("AddContactFragment", "Error")
                    showErrorMessage(
                        "Error",
                        "El contacto ${binding.emailAdded.text} no se pudo agregar."
                    )
                }

                is GuardyTransactionResult.UserError -> {
                    Log.d("AddContactFragment", "UserError")
                    showErrorMessage("Error", result.reason)
                }

                else -> {}
            }
        }
    }

    private fun goToAllContacts(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_add_contact_to_navigation_contacts)
    }

    private fun showErrorMessage(title : String, errorMessage: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(errorMessage)
            .setPositiveButton("Aceptar", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}