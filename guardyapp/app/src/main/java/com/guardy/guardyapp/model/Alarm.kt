package com.guardy.guardyapp.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.squareup.moshi.Json

@Entity(
    tableName = "alarms",
    foreignKeys = [
        ForeignKey(
            entity = Routine::class,
            parentColumns = ["routine_id"],
            childColumns = ["routine_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Alarm(
    @Json(name = "id")
    @PrimaryKey
    @ColumnInfo(name = "alarm_id")
    var alarmId: String,

    @Json(name = "state_type")
    @ColumnInfo(name = "state_type")
    var stateType : StateType,

    @Json(name = "routine_id")
    @ColumnInfo(name = "routine_id")
    val routineId : String,

    @Json(name = "minutes_until_activation")
    @ColumnInfo(name = "minutes_until_activation")
    var minutesUntilActivation: Int,

    @Json(name = "creation_time")
    @ColumnInfo(name = "creation_time")
    var creationTime: Long = System.currentTimeMillis(),

    @Json(name = "update_time")
    @ColumnInfo(name = "update_time")
    var updateTime: Long = System.currentTimeMillis()



)

enum class StateType {
    ACTIVE, ALARMED, DEACTIVATED, CANCELED
}
