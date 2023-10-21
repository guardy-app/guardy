package com.guardy.guardyapp.ui.contacts

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.DialogContactDetailBinding
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.GuardyAlertDialog

class ContactDetailDialog : DialogFragment() {

    lateinit var contact: Contact

    private val viewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (requireActivity().application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    private var _binding: DialogContactDetailBinding? = null
    private val binding get() = _binding!!

    private var guardyAlertDialog: GuardyAlertDialog = GuardyAlertDialog()

    var contactId : String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        contactId = requireArguments().getString("contactId")
        // Usa contactId según tus necesidades
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return activity?.let {
            val inflater = requireActivity().layoutInflater
            _binding = DialogContactDetailBinding.inflate(inflater)

            val builder = AlertDialog.Builder(it)
            builder.setView(binding.root)

            val dialog = builder.create()
            dialog.show()

            dialog.window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

            dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

            dialog.setCancelable(true)
            dialog.setCanceledOnTouchOutside(true)

            dialog
        } ?: throw IllegalStateException("Activity cannot be null")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogContactDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        contact = contactId?.let { viewModel.getContactById(it) }!!
        bind(contact)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            contactDetailDialogFragment = this@ContactDetailDialog
            contactsViewModel = viewModel
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun bind(contact: Contact) {
        binding.apply {
            contactName.text = contact.name
            contactLastname.text = contact.lastName
            contactMail.text = contact.mail
        }
    }

    fun showDeleteContactDialog() {
        var alertDialog: AlertDialog?
        alertDialog = AlertDialog.Builder(context)
            .setTitle("Borrar contacto")
            .setMessage("¿Estás seguro de que deseas eliminar este contacto?")
            .setPositiveButton("eliminar") { dialog, _ ->
                deleteContact()
                dialog.dismiss()
                alertDialog = null // Destruye el diálogo después de aceptar
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                goToAllContacts()
                dialog.dismiss()
                alertDialog = null // Destruye el diálogo después de aceptar
            }
            .create()

        alertDialog?.show()
    }

    fun deleteContact() {
        viewModel.removeContact(contact)
        viewModel.saveContactStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("ContactDetailFragment", "Success")
                    goToAllContacts()
                    guardyAlertDialog.showErrorMessage("Aviso", "Contacto eliminado.",requireContext())

                }

                is GuardyTransactionResult.Error -> {
                    Log.d("ContactDetailFragment", "Error")
                    guardyAlertDialog.showErrorMessage("Error","El contacto no se pudo eliminar.",requireContext())

                }

                is GuardyTransactionResult.UserError -> {
                    Log.d("ContactDetailFragment", "UserError")
                    guardyAlertDialog.showErrorMessage("Error", result.reason,requireContext())

                }

                else -> {}
            }
        }

    }

    private fun goToAllContacts(){
        val navController = findNavController()
        navController.navigate(R.id.navigation_contacts)
    }

    companion object {
        fun newInstance(contactId: String): ContactDetailDialog {
            val dialog = ContactDetailDialog()
            val args = Bundle()
            args.putString("contactId", contactId)
            dialog.arguments = args
            return dialog
        }
    }

}