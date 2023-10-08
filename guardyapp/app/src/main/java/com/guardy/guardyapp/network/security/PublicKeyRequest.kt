package com.guardy.guardyapp.network.security

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PublicKeyRequest(@Json(name = "public_key") var publicKey: String)