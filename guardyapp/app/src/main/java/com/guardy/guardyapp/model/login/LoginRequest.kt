package com.guardy.guardyapp.model.login

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRequest(@Json(name = "username") var mail: String,
                   @Json(name = "password")      var password: String) {
}