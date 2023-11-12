package com.guardy.guardyapp.model

import com.guardy.guardyapp.model.active_routine.AlarmStatus
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

sealed class NotificationItem {
    data class Header(val title: String) : NotificationItem()

    @JsonClass(generateAdapter = true)
    data class IncomingAlarm(
        @Json(name = "alarm_id") val alarmId: String,
        @Json(name = "routine_name") val routineName: String,
        @Json(name = "routine_user_name") val routineUserName: String,
        @Json(name = "routine_user_last_name") val routineUserLastName: String,
        @Json(name = "routine_user_email") val routineUserEmail: String,
        @Json(name = "routine_is_time_based") val routineIsTimeBased: Boolean,
        @Json(name = "routine_is_location_based") val routineIsLocationBased: Boolean,
        @Json(name = "routine_share_location_history") val routineShareLocationHistory: Boolean,
        @Json(name = "routine_share_events") val routineShareEvents: Boolean,
        @Json(name = "alarm_status") val alarmStatus: AlarmStatus,
        @Json(name = "execution_time") val executionTime: String,
        @Json(name = "encrypted_data") val encryptedData: String,
        @Json(name = "encrypted_secret_key") val encryptedSecretKey: String,
        @Json(name = "encrypted_iv") val encryptedIv: String,
        var routineSensibleData: RoutineSensibleData? = null
    ): NotificationItem() {
        override fun toString(): String {
            return "IncomingAlarm(alarmId='$alarmId', routineName='$routineName', routineUserName='$routineUserName', routineUserLastName='$routineUserLastName', routineUserEmail='$routineUserEmail', routineIsTimeBased=$routineIsTimeBased, routineIsLocationBased=$routineIsLocationBased, routineShareLocationHistory=$routineShareLocationHistory, routineShareEvents=$routineShareEvents, alarmStatus=$alarmStatus, executionTime='$executionTime', encryptedDataLen='${encryptedData.length}', encryptedSecretKeyLen='${encryptedSecretKey.length}', encryptedIvLen='${encryptedIv.length}', routineSensibleData=$routineSensibleData)"
        }
    }


    @JsonClass(generateAdapter = true)
    data class FriendRequest (@Json(name = "friendship_request_id") var friendshipRequestId: String,
                                  @Json(name = "from_email") var fromEmail: String,
                                  @Json(name = "from_first_name") var fromFirstName: String,
                                  @Json(name = "from_last_name") var fromLastName: String,
                                  @Json(name = "created_at") var createdAt: String,
                                  @Json(name = "status") var status: String): NotificationItem()
}