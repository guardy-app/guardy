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
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentContactDetailBinding
import com.guardy.guardyapp.model.Contact

class ContactDetailFragment : Fragment() {

    lateinit var contact: Contact
    private val navigationArgs: ContactDetailFragmentArgs by navArgs()

    private val viewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    private var _binding: FragmentContactDetailBinding? = null
    private val binding get() = _binding!!


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentContactDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val id = navigationArgs.contactId
/*
        viewModel.getContactById(id).observe(this.viewLifecycleOwner) { selectedItem ->
            if (selectedItem != null) {
                contact = selectedItem
                bind(contact)
            } else {
                goToAllContacts()
            }
        }

 */
        contact = viewModel.getContactById(id)!!
        bind(contact)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            contactDetailFragment = this@ContactDetailFragment
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun bind(contact: Contact) {
        binding.apply {
            contactMailDetail.text = contact.mail
        }
    }
    fun deleteContact() {
        viewModel.removeContact(contact)
        viewModel.saveContactStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("ContactDetailFragment", "Success")
                    goToAllContacts()
                    showErrorMessage("Aviso", "Contacto eliminado.")
                }

                is GuardyTransactionResult.Error -> {
                    Log.d("ContactDetailFragment", "Error")
                    showErrorMessage(
                        "Error",
                        "El contacto no se pudo eliminar."
                    )
                }

                is GuardyTransactionResult.UserError -> {
                    Log.d("ContactDetailFragment", "UserError")
                    showErrorMessage("Error", result.reason)
                }

                else -> {}
            }
        }

    }

    private fun goToAllContacts(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_contacts_detail_to_navigation_contacts)
    }

    private fun showErrorMessage(title : String, errorMessage: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(errorMessage)
            .setPositiveButton("Aceptar", null)
            .show()
    }

}