package com.guardy.guardyapp.ui.contacts

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.DialogAddContactBinding
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.GuardyAlertDialog
import kotlin.random.Random

class AddContactDialog : DialogFragment() {

    private val viewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (requireActivity().application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    private var _binding: DialogAddContactBinding? = null
    private val binding get() = _binding!!

    private var guardyAlertDialog: GuardyAlertDialog = GuardyAlertDialog()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return activity?.let {
            val inflater = requireActivity().layoutInflater
            _binding = DialogAddContactBinding.inflate(inflater)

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
        _binding = DialogAddContactBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            addContactDialogFragment = this@AddContactDialog
            addContactViewModel = viewModel
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }


    private fun isValidEmail(email: String): Boolean {
        val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,4}")
        return emailRegex.matches(email)
    }

    private fun validateFields(): Boolean {
        // Validate fields here, if fields are empty show error message to the user
        val contactMail = binding.emailAdded.text
        var valid = true
        if (contactMail != null) {
            if (contactMail.isEmpty() || !isValidEmail(contactMail.toString())) {
                binding.emailAdded.error = "El mail es incorrecto"
                valid = false
            }
        } else {
            binding.emailAdded.error = "El mail es incorrecto"
            valid = false
        }
        return valid
    }

    fun saveAddContactButtonPressed() {
        if (validateFields()) {
            val mail = binding.emailAdded.text

            val contact = Contact(mail.toString(), "${Random.nextInt(1001)}", "Juan", "Rodriguez")
            Log.d("AddContactFragment", "New friend request sent: $mail")

            addContact(contact)
        }
    }

    private fun addContact(contact: Contact) {


        viewModel.addContact(contact)

        val button = binding.buttonSave
        viewModel.saveContactStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("AddContactFragment", "Success")
                    goToAllContacts()
                    Toast.makeText(
                        context,
                        "Solicitud de amistad enviada a ${binding.emailAdded.text}.",
                        Toast.LENGTH_LONG
                    ).show()
                }

                is GuardyTransactionResult.Error -> {
                    button.isEnabled = true
                    button.text = "Enviar solicitud"

                    Log.d("AddContactFragment", "Error")
                    guardyAlertDialog.showErrorMessage(
                        "Error",
                        "No se pudo enviar la solicitud de amistad a ${binding.emailAdded.text}.",
                        requireContext()
                    )
                }

                is GuardyTransactionResult.UserError -> {
                    button.isEnabled = true
                    button.text = "Enviar solicitud"
                    Log.d("AddContactFragment", "UserError")
                    guardyAlertDialog.showErrorMessage("Error", result.reason, requireContext())

                }

                is GuardyTransactionResult.Loading -> {
                    button.isEnabled = false
                    button.text = "Enviando..."
                }
            }
        }
    }

    private fun goToAllContacts() {
        val navController = findNavController()
        navController.navigate(R.id.navigation_contacts)
    }
}
