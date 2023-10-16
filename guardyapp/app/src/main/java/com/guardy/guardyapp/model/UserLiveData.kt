package com.guardy.guardyapp.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserLiveData(@Json(name = "latitude") var latitude: Double,
                        @Json(name = "longitude") var longitude: Double,
                        @Json(name = "timestamp") var timestamp: Long,
                        @Json(name = "alarm_id") var alarm_id: String,
                        @Json(name = "battery_percentage") var battery_percentage: Int? = null,
                        @Json(name = "events") var events: List<UserLiveDataEvent>? = null,

    )


enum class EVENT{
    WIFI,
    INTERNET_CONNECTION,
    BATTERY_CHARGING,
    CALL,
}

data class UserLiveDataEvent(@Json(name="type") val type: EVENT, @Json(name="data") val data: String)