package com.guardy.guardyapp.ui.notifications

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentNotificationsBinding

class NotificationsFragment : Fragment() {

    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!


    private lateinit var notificationsViewModel: NotificationsViewModel
    private lateinit var notificationAdapter: NotificationAdapter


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
                Toast.makeText(context, "Alert clicked: ${alert.details}", Toast.LENGTH_SHORT).show()
            },
            onAcceptClicked = { friendRequest ->
                // Display Toast for accept click
                Toast.makeText(context, "Accept clicked: ${friendRequest.details}", Toast.LENGTH_SHORT).show()
            },
            onDeclineClicked = { friendRequest ->
                // Display Toast for decline click
                Toast.makeText(context, "Decline clicked: ${friendRequest.details}", Toast.LENGTH_SHORT).show()
            }
        )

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