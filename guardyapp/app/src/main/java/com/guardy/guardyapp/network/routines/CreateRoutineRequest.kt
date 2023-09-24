package com.guardy.guardyapp.network.routines

import androidx.room.ColumnInfo
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CreateRoutineRequest(
    @Json(name = "name") var name: String,
    @Json(name = "friends_ids") var friendsIds: List<String>,
    @Json(name = "is_favourite") var isFavourite: Boolean,
    @Json(name = "is_time_based") var isTimeBased: Boolean,
    @Json(name = "is_ubication_based") var isUbicationBased: Boolean,
)