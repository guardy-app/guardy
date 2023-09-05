package com.guardy.guardyapp.network.signup

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SignupResponse (@Json(name = "id") var id: String,
                           @Json(name = "first_name") var name: String,
                           @Json(name = "last_name") var lastName: String,
                           @Json(name = "email") var email: String,
                           @Json(name = "birth_date") var birthDate: String)