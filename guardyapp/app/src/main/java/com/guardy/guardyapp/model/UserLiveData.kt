package com.guardy.guardyapp.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserLiveData(@Json(name = "latitude") var latitude: Double,
                        @Json(name = "longitude") var longitude: Double,
                        @Json(name = "timestamp") var timestamp: Long,
                        @Json(name = "alarm_id") var alarm_id: String)