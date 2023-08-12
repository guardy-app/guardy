package com.guardy.guardyapp.network.routines

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlin.reflect.jvm.internal.impl.name.ClassId

@JsonClass(generateAdapter = true)
data class NotifyAlarmResponse (@Json(name = "id") var id: String,
                                @Json(name = "status") var status: String)