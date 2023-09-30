package com.guardy.guardyapp.network.Location

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LocationResponse (@Json(name = "id") var id: String,
                             @Json(name = "latitude") var latitude: String,
                             @Json(name = "longitude") var longitude: String,
                             @Json(name = "timestamp") var timestamp: String,
                             @Json(name = "alarm_id") var alarm_id: String,)