package com.guardy.guardyapp.ui.contacts

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.transition.MaterialFadeThrough
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentContactsBinding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.ui.contacts.recyclerView.ContactAdapter
import com.guardy.guardyapp.ui.menu.MenuFragmentDirections

class ContactsFragment : Fragment() {

    private val viewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    private var _binding: FragmentContactsBinding? = null
    private val binding get() = _binding!!

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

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
            R.id.action_menu -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                goToMenu()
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
        viewModel.loadContacts()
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

        viewModel.allContacts.observe(this.viewLifecycleOwner) { contacts ->
            contacts.let {
                adapter.submitList(it)
            }
        }

        TokenManager.tokenExpiredStatus.observe(viewLifecycleOwner) { tokenValid ->
            if (!tokenValid) {
                guardyAlertDialog.showTokenExpiredMessage(
                    "Sesión expirada",
                    "Su sesión ha expirado, por favor vuelva a iniciar sesión",
                    requireContext(),
                    findNavController())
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
                    Toast.makeText(context, "An error occurred: ${status.exception.message}", Toast.LENGTH_LONG).show()
                }
                else -> {
                    progressBar.visibility = View.GONE
                    Toast.makeText(context, "An error occurred: Unknown error", Toast.LENGTH_LONG).show()
                }
            }
        }

        TokenManager.isTokenValid.observe(viewLifecycleOwner) { tokenIsValid ->
            if (!tokenIsValid) {
                exitSession()
            }
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            contactsFragment = this@ContactsFragment
            contactsViewModel = viewModel
        }
    }

    private fun exitSession(){
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        guardyAlertDialog.showErrorMessage("Sesión expirada","Se ha vencido la sesión, por favor inicie sesión nuevamente", requireContext())
        val navController = findNavController()
        navController.popBackStack(navController.graph.startDestinationId, false)
        navController.navigate(R.id.navigation_login)
    }

    fun expandSearchView(view: View) {
        val searchView = view.findViewById<SearchView>(R.id.searchContacts)
        searchView.isIconified = false
    }

    fun goToAddContact(){
        val addContactDialog = AddContactDialog()
        addContactDialog.show(childFragmentManager, "addContactDialog")
    }

    fun goToContactDetail(contactId: String) {
        val contactDetailDialog = ContactDetailDialog.newInstance(contactId)
        contactDetailDialog.show(childFragmentManager, "contactDetailDialog")
    }

    fun goToMenu(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_contacts_to_navigation_menu)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}
