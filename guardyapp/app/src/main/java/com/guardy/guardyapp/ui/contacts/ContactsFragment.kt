package com.guardy.guardyapp.ui.contacts

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.transition.MaterialFadeThrough
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentContactsBinding
import com.guardy.guardyapp.ui.contacts.recyclerView.ContactAdapter
import com.guardy.guardyapp.ui.menu.SendSuggestionDialog
import com.guardy.guardyapp.ui.menu.SubtleNotificationDialog

class ContactsFragment : Fragment() {

    private val viewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    private var _binding: FragmentContactsBinding? = null
    private val binding get() = _binding!!

    override fun onStart() {
        super.onStart()
        Log.d("ContactsFragment", "onStart")
        // Desactivar barra de navegación y boton de atras
        val ac = activity as MainActivity
        ac.dontShowBackIcon(false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.settings_menu, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                showLogoutDialog()
                true
            }
            R.id.action_change_pin -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                changePinDialog()
                true
            }
            R.id.action_send_suggestion -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                goToSendSuggestion()
                true
            }
            R.id.action_subtle_notification -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                goToSubtleNotification()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentContactsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = ContactAdapter(0) {
            goToContactDetail(it.id)
        }

        binding.recyclerViewContacts.layoutManager = LinearLayoutManager(this.context)
        binding.recyclerViewContacts.adapter = adapter
        binding.recyclerViewContacts.post { startPostponedEnterTransition() }

        viewModel.allContacts.observe(this.viewLifecycleOwner) { contacts ->
            contacts.let {
                adapter.submitList(it)
            }

            if (contacts.isNotEmpty()) {
                binding.emptyTextView.visibility = View.GONE
            } else {
                binding.emptyTextView.visibility = View.VISIBLE
            }
        }


        /**
         * Esto es para el filtrado de contactos
         */
        binding.searchContacts.queryHint = "Buscar..."
        binding.searchContacts.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                if (newText.isNullOrEmpty()) {
                    adapter.submitList(viewModel.allContacts.value)
                } else {
                    val filteredList = viewModel.allContacts.value?.filter { contact ->
                        contact.mail.contains(newText, ignoreCase = true)
                    }
                    adapter.submitList(filteredList)
                }
                return true
            }
        })

        val progressBar: ProgressBar = view.findViewById(R.id.progress_bar)
        progressBar.visibility = View.GONE

        // Observe loadContactsStatus LiveData
        viewModel.loadContactsStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                is GuardyTransactionResult.Loading -> {
                    progressBar.visibility = View.VISIBLE
                }

                is GuardyTransactionResult.Success -> {
                    progressBar.visibility = View.GONE
                }

                is GuardyTransactionResult.Error -> {
                    progressBar.visibility = View.GONE
                    Toast.makeText(
                        context,
                        "An error occurred: ${status.exception.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }

                else -> {
                    progressBar.visibility = View.GONE
                    Toast.makeText(context, "An error occurred: Unknown error", Toast.LENGTH_LONG)
                        .show()
                }
            }
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            contactsFragment = this@ContactsFragment
            contactsViewModel = viewModel
        }
    }

    fun expandSearchView(view: View) {
        val searchView = view.findViewById<SearchView>(R.id.searchContacts)
        searchView.isIconified = false
    }

    fun goToAddContact() {
        val addContactDialog = AddContactDialog()
        addContactDialog.show(childFragmentManager, "addContactDialog")
    }

    fun goToContactDetail(contactId: String) {
        val contactDetailDialog = ContactDetailDialog.newInstance(contactId)
        contactDetailDialog.show(childFragmentManager, "contactDetailDialog")
    }

    fun goToSendSuggestion() {
        val sendSuggestionDialog = SendSuggestionDialog()
        sendSuggestionDialog.show(childFragmentManager, "sendSuggestionDialog")
    }

    fun goToSubtleNotification() {
        val subtleNotificationDialog = SubtleNotificationDialog()
        subtleNotificationDialog.show(childFragmentManager, "subtleNotificationDialog")
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }


    fun changePinDialog() {
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.dialog_change_pin, null)
        val newPIN: EditText = view.findViewById(R.id.newPinEditText)
        val newPIN2: EditText = view.findViewById(R.id.newPin2EditText)

        val alertDialog = AlertDialog.Builder(context)
            .setTitle("Cambiar PIN")
            .setMessage("Ingrese un pin de 4 dígitos")
            .setView(view)
            .setPositiveButton("Aceptar") { dialog, _ ->
                val pin1 = newPIN.text.toString().trim()
                val pin2 = newPIN2.text.toString().trim()

                if (pin1 != pin2) {
                    Toast.makeText(context, "Los PINs no coinciden, intente de nuevo.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (pin1.length != 4) {
                    Toast.makeText(context, "El PIN debe tener 4 dígitos.", Toast.LENGTH_SHORT)
                        .show()
                    return@setPositiveButton
                }
                val sharedPreferences =
                    requireContext().getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE)
                val editor = sharedPreferences?.edit()
                editor?.putString("pin", pin1)
                editor?.apply()
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        alertDialog.show()
    }


    fun showLogoutDialog() {
        var alertDialog: AlertDialog?
        alertDialog = AlertDialog.Builder(context)
            .setTitle("Cerrar Sesión")
            .setMessage("¿Estás seguro de que deseas cerrar sesión?")
            .setPositiveButton("Cerrar Sesión") { dialog, _ ->
                exitSession()
                dialog.dismiss()
                alertDialog = null // Destruye el diálogo después de aceptar
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
                alertDialog = null // Destruye el diálogo después de aceptar
            }
            .create()

        alertDialog?.show()
    }

    private fun exitSession() {
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        val action = ContactsFragmentDirections.actionNavigationContactsToNavigationLogin()
        findNavController().navigate(action)
    }

}
