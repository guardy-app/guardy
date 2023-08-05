package com.guardy.guardyapp.network.routines

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
class CreateRoutineResponse (@Json(name = "error_code") var errorCode: String,
                             @Json(name = "message") var message: String,
                             @Json(name = "log_message") var logMessage: String)