package com.guardy.guardyapp.ui.contacts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentContactsBinding
import com.guardy.guardyapp.ui.contacts.recyclerView.ContactAdapter

class ContactsFragment : Fragment() {

    private val viewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    private var _binding: FragmentContactsBinding? = null
    private val binding get() = _binding!!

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
            val action = ContactsFragmentDirections.actionNavigationContactsToNavigationContactsDetail(it.id)
            this.findNavController().navigate(action)
        }

        binding.recyclerViewContacts.layoutManager = LinearLayoutManager(this.context)
        binding.recyclerViewContacts.adapter = adapter

        viewModel.allContacts.observe(this.viewLifecycleOwner) { contacts ->
            contacts.let {
                adapter.submitList(it)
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

    fun goToAddContact(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_contacts_to_navigation_add_contact)
    }

    private fun goToAllContacts(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_add_contact_to_navigation_contacts)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}
