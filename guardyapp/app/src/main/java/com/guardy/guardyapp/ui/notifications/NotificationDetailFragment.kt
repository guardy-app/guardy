package com.guardy.guardyapp.ui.notifications

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentNotificationAlertDetailBinding
import com.guardy.guardyapp.model.NotificationItem

class NotificationDetailFragment : Fragment() {
    private lateinit var alert: NotificationItem.Alert
    private val navigationArgs: NotificationDetailFragmentArgs by navArgs()

    private val notificationsViewModel: NotificationsViewModel by activityViewModels()

    private var _binding: FragmentNotificationAlertDetailBinding? = null
    private val binding get() = _binding!!


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationAlertDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val id = navigationArgs.notificationId

        Log.d("NotificationDetailFragment", "onViewCreated, notificationId: $id")
        alert = notificationsViewModel.getAlertById(id)!!

        bind(alert)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            notificationDetailFragment = this@NotificationDetailFragment
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun bind(alert: NotificationItem.Alert) {
        binding.apply {
            textAlertUsername.text = getString(R.string.alert_username_format, alert.routineUserName, alert.routineUserLastName)
            textAlertUserEmail.text = alert.routineUserEmail


            textAlertName.text = alert.routineName
            alertActivationTime.text = alert.executionTime
            alertActivationType.text = alert.alarmStatus

            // TODO:
            // 1. Decrypt the data using the AES key and IV
            // 2. Display the decrypted data in the UI
            // 3. Add a button to the UI to allow the user to delete/dismiss the alert

            alertSpecificDetailsText.text = alert.routineSensibleData?.description
        }
    }
}