package com.guardy.guardyapp.ui.contacts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentContactsBinding
import com.guardy.guardyapp.ui.contacts.recyclerView.ContactAdapter
import com.guardy.guardyapp.ui.contacts.recyclerView.FriendshipRequestAdapter
import com.guardy.guardyapp.ui.routines.RoutinesFragmentDirections
import com.guardy.guardyapp.ui.routines.recyclerview.RoutineAdapter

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

        /**
         * SOLICITUDES DE AMISTAD
         */

        val adapterFriendshipRequests = FriendshipRequestAdapter(
            onAcceptClicked = { selectedRequest ->
                viewModel.acceptContact(selectedRequest)
            },
            onDeclineClicked = { selectedRequest ->
                viewModel.declineContact(selectedRequest)
            }
        )

        binding.recyclerViewFriendRequests.layoutManager = LinearLayoutManager(this.context)
        binding.recyclerViewFriendRequests.adapter = adapterFriendshipRequests

        viewModel.getFriendshipRequests().observe(this.viewLifecycleOwner) { friendshipRequests ->
            friendshipRequests.let {
                adapterFriendshipRequests.submitList(it)
            }
        }

        /**
         * CONTACTOS GENERALES
         */

        val adapter = ContactAdapter {
            val action = ContactsFragmentDirections.actionNavigationContactsToNavigationContactsDetail(it.id)
            this.findNavController().navigate(action)
        }

        binding.recyclerViewContacts.layoutManager = LinearLayoutManager(this.context)
        binding.recyclerViewContacts.adapter = adapter

        viewModel.getContacts().observe(this.viewLifecycleOwner) { contacts ->
            contacts.let {
                adapter.submitList(it)
            }
        }

        /**
         * Esto es para el filtrado de contactos
         */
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

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            contactsFragment = this@ContactsFragment
            contactsViewModel = viewModel
        }
    }

    fun goToAddContact(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_contacts_to_navigation_add_contact)
    }
}
