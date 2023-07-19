package com.guardy.guardyapp.model.login

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.UUID

@JsonClass(generateAdapter = true)
data class LoginResponse (@Json(name = "id") var id: String,
                          @Json(name = "token") var token: String)