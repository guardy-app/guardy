package com.guardy.guardyapp.model.signUp

import com.squareup.moshi.Json
import java.util.UUID

data class SignupResponse (@Json(name = "id") var id: UUID)