package com.guardy.guardyapp.network.routines

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CreateRoutineRequest(
    @Json(name = "name") var name: String,
    @Json(name = "friends_ids") var friendsIds: List<String>,
    @Json(name = "is_time_based") var isTimeBased: Boolean,
    @Json(name = "is_location_based") var isLocationBased: Boolean,
    @Json(name = "is_favourite") var isFavourite: Boolean,
    @Json(name = "share_location_history") var shareLocationHistory: Boolean,
)