package com.guardy.guardyapp.network.routines

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ActiveRoutineRequest(
    @Json(name = "routine_id")  var routineId: String,
    @Json(name = "minutes_until_activation")  var minutesUntilActivation: Int,
    )