package com.guardy.guardyapp.ui.notifications

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentNotificationsBinding
import com.guardy.guardyapp.ui.contacts.ContactsFragmentDirections
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import kotlinx.coroutines.launch

class NotificationsFragment : Fragment() {

    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!


    private lateinit var notificationsViewModel: NotificationsViewModel
    private lateinit var notificationAdapter: NotificationAdapter

    private val contactsViewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        notificationsViewModel =
            ViewModelProvider(this).get(NotificationsViewModel::class.java)
        _binding = FragmentNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize Adapter
        // Initialize Adapter with lambda functions for click handling
        notificationAdapter = NotificationAdapter(
            emptyList(),
            onAlertClicked = { alert ->
                // Display Toast for alert click
                Toast.makeText(context, "Alert clicked: ${alert.routineUserName}", Toast.LENGTH_SHORT).show()
                val action = NotificationsFragmentDirections.actionNavigationNotificationsToNavigationNotificationDetail(alert.alarmId)
                this.findNavController().navigate(action)
            },
            onAcceptClicked = { friendRequest ->
                // Display Toast for accept click
                Toast.makeText(context, "Accept clicked: ${friendRequest.fromFirstName}", Toast.LENGTH_SHORT).show()

                // Launch a coroutine to execute suspend functions
                notificationsViewModel.viewModelScope.launch {
                    contactsViewModel.acceptContact(friendRequest)
                    // Fetch notifications again to update the UI
                    notificationsViewModel.fetchNotifications()
                    contactsViewModel.loadContacts()
                }
            },

            onDeclineClicked = { friendRequest ->
                // Display Toast for decline click
                Toast.makeText(context, "Decline clicked: ${friendRequest.fromFirstName}", Toast.LENGTH_SHORT).show()
                // Launch a coroutine to execute suspend functions
                notificationsViewModel.viewModelScope.launch {
                    contactsViewModel.declineContact(friendRequest)
                    // Fetch notifications again to update the UI
                    notificationsViewModel.fetchNotifications()
                    contactsViewModel.loadContacts()
                }
            }
        )

        // Observe friendship status changes
        contactsViewModel.saveFriendshipStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Toast.makeText(context, "Operation successful for ${result.data.fromFirstName}", Toast.LENGTH_SHORT).show()
                }
                is GuardyTransactionResult.Error -> {
                    Toast.makeText(context, "Operation failed: ${result.exception.message}", Toast.LENGTH_SHORT).show()
                }
                else -> {
                    Toast.makeText(context, "Operation failed: Unknown error", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val progressBar: ProgressBar = view.findViewById(R.id.progress_bar)
        progressBar.visibility = View.GONE

        // Observe notificationStatus LiveData
        notificationsViewModel.notificationStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                is GuardyTransactionResult.Loading -> {
                    // Show the ProgressBar
                    progressBar.visibility = View.VISIBLE
                }
                is GuardyTransactionResult.Success -> {
                    // Hide the ProgressBar
                    progressBar.visibility = View.GONE
                }
                is GuardyTransactionResult.Error -> {
                    // Hide the ProgressBar and show an error Toast
                    progressBar.visibility = View.GONE
                    Toast.makeText(context, "An error occurred: ${status.exception.message}", Toast.LENGTH_LONG).show()
                }
                else -> {
                    // Hide the ProgressBar and show an error Toast
                    progressBar.visibility = View.GONE
                    Toast.makeText(context, "An error occurred: Unknown error", Toast.LENGTH_LONG).show()
                }
            }
        }

        binding.recyclerViewNotifications.layoutManager = LinearLayoutManager(context)
        binding.recyclerViewNotifications.adapter = notificationAdapter

        // Observe LiveData
        notificationsViewModel.notificationItems.observe(viewLifecycleOwner) { items ->
            notificationAdapter.updateItems(items)

            // Show "No notifications" text if there are no items
            if (items.isEmpty()) {
                binding.emptyTextView.visibility = View.VISIBLE
                binding.recyclerViewNotifications.visibility = View.GONE
            } else {
                binding.emptyTextView.visibility = View.GONE
                binding.recyclerViewNotifications.visibility = View.VISIBLE
            }

        }

        notificationsViewModel.fetchNotifications()
    }

}