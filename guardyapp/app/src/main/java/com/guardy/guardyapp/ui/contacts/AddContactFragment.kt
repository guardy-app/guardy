package com.guardy.guardyapp.ui.contacts

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentAddContactBinding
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

    fun addContact(){
        var addContact = viewModel.addContact(binding.emailAdded.text.toString())

        if(addContact){
            goToAllContacts()
            showErrorMessage("Aviso","Contacto ${binding.emailAdded.text} agregado.")
        } else
            showErrorMessage("Error","No se ha podido agregar al contacto.")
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

}