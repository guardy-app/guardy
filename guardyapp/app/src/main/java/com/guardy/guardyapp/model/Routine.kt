package com.guardy.guardyapp.model

import com.guardy.guardyapp.model.Alarm.Alarm

enum class TriggerType {
    MANUAL, SCHEDULED
}
data class Routine(
    var name:String, var designatedContact: String, var triggerType: TriggerType, var textInformation:String, var minutes: Int
)


