package com.guardy.guardyapp.network.login

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.UUID

/**
 * TODO -> Esto deberia devolver el usuario
 */
@JsonClass(generateAdapter = true)
data class LoginResponse (@Json(name = "access_token") var accessToken: String,
                          @Json(name = "email") var email: String,
                          @Json(name = "first_name") var firstName: String,
                          @Json(name = "last_name") var lastName: String,
                          @Json(name = "born_date") var bornDate: String,
                          @Json(name = "id") var id: String,
                          @Json(name = "token_type") var tokenType: String)
