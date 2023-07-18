package com.guardy.guardyapp.model.login

import com.squareup.moshi.Json
import java.util.UUID


data class LoginResponse (@Json(name = "id") var id: UUID,
                          @Json(name = "token") var token: String)