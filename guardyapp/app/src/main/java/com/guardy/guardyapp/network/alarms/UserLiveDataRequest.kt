package com.guardy.guardyapp.network.alarms

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserLiveDataRequest(val alarmId: String, val ignoreUUIDs : List<String>)