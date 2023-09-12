package com.guardy.guardyapp.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

sealed class NotificationItem {
    data class Header(val title: String) : NotificationItem()

    @JsonClass(generateAdapter = true)
    data class Alert(
        @Json(name = "alarm_id") val alarmId: String,
        @Json(name = "routine_name") val routineName: String,
        @Json(name = "routine_information") val routineInformation: String,
        @Json(name = "routine_trigger_type") val routineTriggerType: String,
        @Json(name = "routine_user_name") val routineUserName: String,
        @Json(name = "routine_user_email") val routineUserEmail: String,
        @Json(name = "alarm_status") val alarmStatus: String,
        @Json(name = "alarm_created_time") val alarmCreatedTime: String,
        @Json(name = "alarm_triggered_time") val alarmTriggeredTime: String
    ): NotificationItem()


    @JsonClass(generateAdapter = true)
    data class FriendRequest (@Json(name = "friendship_request_id") var friendshipRequestId: String,
                                  @Json(name = "from_email") var fromEmail: String,
                                  @Json(name = "from_first_name") var fromFirstName: String,
                                  @Json(name = "from_last_name") var fromLastName: String,
                                  @Json(name = "created_at") var createdAt: String,
                                  @Json(name = "status") var status: String): NotificationItem()
}