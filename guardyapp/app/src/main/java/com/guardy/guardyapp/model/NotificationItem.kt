package com.guardy.guardyapp.model

sealed class NotificationItem {
    data class Header(val title: String) : NotificationItem()
    data class Alert(val details: String) : NotificationItem()
    data class FriendRequest(val details: String) : NotificationItem()
}