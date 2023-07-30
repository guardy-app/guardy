package com.guardy.guardyapp.network.signup

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SignupResponse (@Json(name = "id") var id: String)