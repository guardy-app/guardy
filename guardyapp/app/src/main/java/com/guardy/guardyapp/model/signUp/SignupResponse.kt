package com.guardy.guardyapp.model.signUp

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.UUID
@JsonClass(generateAdapter = true)
data class SignupResponse (@Json(name = "id") var id: String)