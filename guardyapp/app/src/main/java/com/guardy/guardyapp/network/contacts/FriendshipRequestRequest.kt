package com.guardy.guardyapp.network.contacts

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FriendshipRequestRequest (@Json(name = "email") var email: String)