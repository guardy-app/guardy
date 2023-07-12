package com.guardy.guardyapp.model

import com.squareup.moshi.Json

enum class TriggerType {
    MANUAL, SCHEDULED
}
data class Routine(
    @Json(name = "name")                val name:String,
    @Json(name = "designated_contact")  var designatedContact: String,
    @Json(name = "trigger_type")        var triggerType: TriggerType,
    @Json(name = "text_information")    var textInformation:String,
    @Json(name = "minutes")             var minutes: Int,
    @Json(name = "id")                  var id: Int,
)