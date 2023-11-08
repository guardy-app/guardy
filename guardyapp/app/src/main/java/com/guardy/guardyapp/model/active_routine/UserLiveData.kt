package com.guardy.guardyapp.model.active_routine

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

const val INVALID_LOCATION_VALUE = 0.0

@JsonClass(generateAdapter = true)
data class UserLiveData(
    @Json(name = "latitude") var latitude: Double,
    @Json(name = "longitude") var longitude: Double,
    @Json(name = "timestamp") var timestamp: Long,
    @Json(name = "alarm_id") var alarmId: String,
    @Json(name = "battery_percentage") var batteryPercentage: Int,
    @Json(name = "event") var event: UserLiveDataEvent? = null,
    )


enum class EVENT {
    WIFI,
    INTERNET_CONNECTION,
    BATTERY_CHARGING,
    CALL,
    SCREEN,
    ROUTINE,
    PHOTO
}

data class UserLiveDataEvent(
    @Json(name = "type") val type: EVENT,
    @Json(name = "sub_type") val subType: String?,
    @Json(name = "data") val data: String,
)