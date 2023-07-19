package com.guardy.guardyapp.model.signUp

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SignupRequest(@Json(name = "email")  var mail: String,
                         @Json(name = "password")    var password: String)