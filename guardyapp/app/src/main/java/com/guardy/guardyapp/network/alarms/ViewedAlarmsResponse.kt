package com.guardy.guardyapp.network.alarms

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ViewedAlarmsResponse (
    @Json(name = "friends_ids")
    val friendIds: List<String>,
)