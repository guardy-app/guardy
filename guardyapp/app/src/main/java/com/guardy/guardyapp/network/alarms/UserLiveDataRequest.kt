package com.guardy.guardyapp.network.alarms

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Json

@JsonClass(generateAdapter = true)
data class UserLiveDataRequest(
    @Json(name = "alarm_id")
    val alarmId: String,

    @Json(name = "ignore_uuids")
    val ignoreUUIDs : List<String>
)