package com.guardy.guardyapp.network.firebase_token

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FirebaseTokenUpdateResponse(@Json(name = "message") var id: String)