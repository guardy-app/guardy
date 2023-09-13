package com.guardy.guardyapp.ui.notifications

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentContactDetailBinding
import com.guardy.guardyapp.databinding.FragmentNotificationAlertDetailBinding
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.NotificationItem
import com.guardy.guardyapp.ui.routines.RoutinesViewModel
import com.guardy.guardyapp.ui.routines.RoutinesViewModelFactory

class NotificationDetailFragment : Fragment() {
    lateinit var alert: NotificationItem.Alert
    private val navigationArgs: NotificationDetailFragmentArgs by navArgs()

    private val notificationsViewModel: NotificationsViewModel by activityViewModels()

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

        alert = notificationsViewModel.alerts?.find { notificationItem -> notificationItem.alarmId == id}!!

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