package com.guardy.guardyapp.network.contacts

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
class CreateContactResponse (@Json(name = "id") var id: String)