package com.guardy.guardyapp.network.contacts

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FriendResponse (@Json(name = "email") var email: String,
                      @Json(name = "friend_id") var friendId: String,
                      @Json(name = "first_name") var name: String,
                      @Json(name = "last_name") var lastName: String)