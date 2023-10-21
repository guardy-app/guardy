package com.guardy.guardyapp.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserLiveData(@Json(name = "latitude") var latitude: Double,
                        @Json(name = "longitude") var longitude: Double,
                        @Json(name = "timestamp") var timestamp: Long,
                        @Json(name = "alarm_id") var alarmId: String,
                        @Json(name = "battery_percentage") var batteryPercentage: Int,
                        //@Json(name = "events") var events: UserLiveDataEvent? = null,
                        // For now separated, i will put it back when i encrypt the data and i dont care about the server side
                        @Json(name = "event_type") var eventType: EVENT? = null,
                        @Json(name = "event_sub_type") var eventSubType: String? = null,
                        @Json(name = "event_data") var eventData: String? = null,

                        )


enum class EVENT{
    WIFI,
    INTERNET_CONNECTION,
    BATTERY_CHARGING,
    CALL,
    SCREEN,
    ROUTINE,
}

data class UserLiveDataEvent(@Json(name="type") val type: EVENT, @Json(name="sub_type") val subType: String?,  @Json(name="data") val data: String)