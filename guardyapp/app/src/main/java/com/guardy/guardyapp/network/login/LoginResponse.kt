package com.guardy.guardyapp.network.login

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.UUID

/**
 * TODO -> Esto deberia devolver el usuario
 */
@JsonClass(generateAdapter = true)
data class LoginResponse (@Json(name = "access_token") var access_token: String,
                          @Json(name = "email") var email: String,
                          @Json(name = "id") var userId: String,
                          @Json(name = "first_name") var firstName: String,
                          @Json(name = "last_name") var lastName: String,
                          @Json(name = "born_date") var bornDate: String
)