package com.guardy.guardyapp.network.routines

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CreateRoutineResponse (@Json(name = "id") var id: String,
                             @Json(name = "name") var name: String,
                             @Json(name = "trigger_type") var triggerType: String,
                             @Json(name = "information") var information: String,
                             @Json(name = "alarm_minutes") var alarmMinutes: Int,
                             @Json(name = "is_favourite") var isFavourite: Boolean,
                             @Json(name = "friends_ids") var friendsIds: List<String>)