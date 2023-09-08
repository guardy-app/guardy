package com.guardy.guardyapp.network.signup

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SignupRequest(@Json(name = "email") var mail: String,
                         @Json(name = "password") var password: String,
                         @Json(name = "first_name") var name: String,
                         @Json(name = "last_name") var lastName: String,
                         @Json(name = "born_date") var bornDate: String // ISO 8601 format "1998-11-25T00:00:00"
)