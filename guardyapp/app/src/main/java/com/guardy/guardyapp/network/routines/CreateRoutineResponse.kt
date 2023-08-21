package com.guardy.guardyapp.network.routines

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
class CreateRoutineResponse (@Json(name = "id") var id: String,
                             @Json(name = "name") var name: String,
                             @Json(name = "trigger_type") var triggerType: String,
                             @Json(name = "information") var information: String,
                             @Json(name = "alarm_minutes") var alarmMinutes: Int,
                             @Json(name = "contacts") var contacts: List<String>)