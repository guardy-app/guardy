package com.guardy.guardyapp.network.routines

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class StateRoutineResponse (@Json(name = "id") var id: String,
                                 @Json(name = "status") var status: String)