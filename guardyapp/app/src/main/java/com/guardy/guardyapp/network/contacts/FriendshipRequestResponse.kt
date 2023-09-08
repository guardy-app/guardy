package com.guardy.guardyapp.network.contacts

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FriendshipRequestResponse(@Json(name = "friend_email") var friendEmail: String,
                                @Json(name = "status") var status: String,
                                @Json(name = "updated_time") var updateTime: String)