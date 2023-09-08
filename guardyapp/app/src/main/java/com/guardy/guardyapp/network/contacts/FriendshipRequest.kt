package com.guardy.guardyapp.network.contacts

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FriendshipRequest (@Json(name = "friendship_request_id") var friendshipRequestId: String,
                         @Json(name = "from_email") var fromEmail: String,
                         @Json(name = "from_first_name") var fromFirstName: String,
                         @Json(name = "from_last_name") var fromLastName: String,
                         @Json(name = "created_at") var createdAt: String,
                         @Json(name = "status") var status: String)