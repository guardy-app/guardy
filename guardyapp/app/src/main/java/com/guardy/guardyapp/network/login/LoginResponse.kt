package com.guardy.guardyapp.network.login

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.UUID

/**
 * TODO -> Esto deberia devolver el usuario
 */
@JsonClass(generateAdapter = true)
data class LoginResponse (@Json(name = "access_token") var access_token: String,
                          @Json(name = "token_type") var token_type: String)