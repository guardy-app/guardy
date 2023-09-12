package com.guardy.guardyapp.ui.notifications

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.databinding.FragmentContactDetailBinding
import com.guardy.guardyapp.databinding.FragmentNotificationAlertDetailBinding
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.NotificationItem
class NotificationDetailFragment : Fragment() {
    lateinit var alert: NotificationItem.Alert
    private val navigationArgs: NotificationDetailFragmentArgs by navArgs()

    private lateinit var notificationsViewModel: NotificationsViewModel

    private var _binding: FragmentNotificationAlertDetailBinding? = null
    private val binding get() = _binding!!

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()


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

        // alert = notificationsViewModel.notificationItems.value?.find { notificationItem -> notificationItem. }

        alert = NotificationItem.Alert(
            "asdsadsaas",
            "Morning Routine",
            "Wake up and get ready",
            "Time-based",
            "Dummy1",
            "alice@email.com",
            "ACTIVE",
            "2023-01-01T00:00:00.000Z",
            "2023-01-01T08:00:00.000Z"

        )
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
            textAlertName.text = alert.routineName
            textAlertInformation.text = alert.routineInformation
            textAlertTriggerType.text = alert.routineTriggerType
            textAlertUsername.text = alert.routineUserName
            textAlertUserEmail.text = alert.routineUserEmail
            textAlertStatus.text = alert.alarmStatus
        }
    }
}