package com.guardy.guardyapp.ui.notifications

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.NotificationItem
import kotlinx.coroutines.launch

class NotificationsViewModel : ViewModel() {

    private val _notificationItems = MutableLiveData<List<NotificationItem>>()
    val notificationItems: LiveData<List<NotificationItem>> get() = _notificationItems

    init {
        fetchNotifications()
    }

    fun fetchNotifications() {
        viewModelScope.launch {
            // Fetch dummy data for demonstration
            val alerts = fetchAlerts()
            val friendRequests = fetchFriendRequests()

            val items = mutableListOf<NotificationItem>()
            if (alerts.isNotEmpty()) {
                items.add(NotificationItem.Header("Tus Alertas"))
                items.addAll(alerts)
            }
            if (friendRequests.isNotEmpty()) {
                items.add(NotificationItem.Header("Tus Solicitudes de amistad"))
                items.addAll(friendRequests)
            }

            _notificationItems.value = items
        }
    }

    private suspend fun fetchAlerts(): List<NotificationItem> {
        // Dummy hardcoded list of alerts
        return listOf(
            NotificationItem.Alert("Bla te ha enviado una alerta!"),
            NotificationItem.Alert("Jorge te ha enviado una alerta!"),
            NotificationItem.Alert("Rayo te ha enviado una alerta!")
        )
    }

    private suspend fun fetchFriendRequests(): List<NotificationItem> {
        // Dummy hardcoded list of friend requests
        return listOf(
            NotificationItem.FriendRequest("Jorge quiere ser tu amigo!"),
            NotificationItem.FriendRequest("Pablo quiere ser tu amigo!"),
            NotificationItem.FriendRequest("Jorge quiere ser tu amigo!"),
            NotificationItem.FriendRequest("Jorge quiere ser tu amigo!"),
            NotificationItem.FriendRequest("Jorge quiere ser tu amigo!"),
            NotificationItem.FriendRequest("Jorge quiere ser tu amigo!"),
            NotificationItem.FriendRequest("Maria quiere ser tu amigo!")
        )
    }
}
