package com.guardy.guardyapp.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
class GetUserResponse (@Json(name = "id") var id: String,
                      @Json(name = "first_name") var firstName: String,
                      @Json(name = "last_name") var lastName: String,
                      @Json(name = "email") var email: String,
                       @Json(name = "born_date") var bornDate: String)