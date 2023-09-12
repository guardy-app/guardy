package com.guardy.guardyapp.ui.notifications

import android.util.Log
import android.widget.Toast
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.NotificationEventHolder
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.NotificationItem
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch

class NotificationsViewModel : ViewModel() {

    private val _notificationItems = MutableLiveData<List<NotificationItem>>()
    val notificationItems: LiveData<List<NotificationItem>> get() = _notificationItems

    init {
        fetchNotifications()
        // This observer is triggered when a notification is received that need to update notifications screen
        NotificationEventHolder.newNotificationEvent.observeForever {
            if (it) {
                fetchNotifications()
                NotificationEventHolder.friendRequestAcceptedEvent.postValue(false)
            }
        }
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

    private suspend fun fetchFriendRequestsDummy(): List<NotificationItem> {
        // Dummy hardcoded list of friend requests
        return listOf(
            NotificationItem.FriendRequest(
                "1",
                "adioasndsa.asdsa@gmail.com",
                "Jorge",
                "Perez",
                "2021-05-01T00:00:00.000Z",
                "pending"
            ),
            NotificationItem.FriendRequest(
                "2",
                "example1@gmail.com",
                "Sophia",
                "Perez",
                "2021-05-01T00:00:00.000Z",
                "accepted"
            ),
            NotificationItem.FriendRequest(
                "3",
                "example4@gmail.com",
                "Maria",
                "Perez",
                "2021-05-01T00:00:00.000Z",
                "declined"
            ),
            NotificationItem.FriendRequest(
                "4",
                "example4@gmail.com",
                "Maria",
                "Johnson",
                "2021-06-10T00:00:00.000Z",
                "pending"
            ),
            NotificationItem.FriendRequest(
                "5",
                "example5@gmail.com",
                "Sophia",
                "Johnson",
                "2021-07-21T00:00:00.000Z",
                "accepted"
            )
        )
    }

    private suspend fun fetchFriendRequests(): List<NotificationItem> {
        var ls: List<NotificationItem> = emptyList()
        try {
            ls = ServerApi.retrofitService.getFriendshipRequests("Bearer ${TokenManager.getToken().toString()}")
        } catch (e: Exception) {
            Log.d("NotificationsViewModel", "Error fetching friendship requests")
            e.printStackTrace()
            Toast.makeText(null, "Error fetching friendship requests", Toast.LENGTH_SHORT).show()
        }
        return ls
    }



}
