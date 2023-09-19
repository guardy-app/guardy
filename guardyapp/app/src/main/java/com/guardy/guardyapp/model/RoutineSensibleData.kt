package com.guardy.guardyapp.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RoutineSensibleData(
    @Json(name = "description")
    val description: String,
    @Json(name = "number")
    val number: Int
)