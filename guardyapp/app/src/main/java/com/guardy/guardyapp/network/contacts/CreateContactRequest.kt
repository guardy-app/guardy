package com.guardy.guardyapp.network.contacts

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
class CreateContactRequest(@Json(name = "name") var name: String,
                           @Json(name = "lastName") var lastName: String,
                           @Json(name = "mail") var mail: String)