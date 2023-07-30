package com.guardy.guardyapp.network.signup

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SignupRequest(@Json(name = "email")  var mail: String,
                         @Json(name = "password")    var password: String)