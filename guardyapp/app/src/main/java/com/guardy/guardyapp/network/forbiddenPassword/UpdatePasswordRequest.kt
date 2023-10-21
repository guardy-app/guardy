package com.guardy.guardyapp.network.forbiddenPassword

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UpdatePasswordRequest (@Json(name = "code") var code: Int,
                                  @Json(name = "new_password") var newPassword: String,
                                  @Json(name = "email") var email: String)