package com.guardy.guardyapp.network.Location

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LocationListResponse (@Json(name = "status") var status: String)