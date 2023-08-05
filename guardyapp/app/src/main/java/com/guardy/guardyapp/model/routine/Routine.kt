package com.guardy.guardyapp.model.routine

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.Json

enum class TriggerType {
    MANUAL, SCHEDULED
}

@Entity(tableName = "routines")
data class Routine(

    @Json(name = "id")
    @PrimaryKey
    var id: String,

    @Json(name = "name")
    @ColumnInfo(name = "name")
    val name:String,

    @Json(name = "designated_contact")
    @ColumnInfo(name = "designated_contact")
    var designatedContact: String,

    @ColumnInfo(name = "trigger_type")
    @Json(name = "trigger_type")
    var triggerType: TriggerType,

    @Json(name = "text_information")
    @ColumnInfo(name = "text_information")
    var textInformation:String,

    @Json(name = "minutes")
    @ColumnInfo(name = "minutes")
    var minutes: Int,


    )