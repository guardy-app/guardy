package com.guardy.guardyapp.model.active_routine

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.guardy.guardyapp.model.Routine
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
    var stateType : AlarmStatus,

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
    var updateTime: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "friend_id_to_public_key")
    val friendIdToPublicKey: MutableMap<String, String> = mutableMapOf(),

){
    fun isTriggered(): Boolean {
        return stateType == AlarmStatus.MANUALLY_TRIGGERED || stateType == AlarmStatus.TIME_TRIGGERED || stateType == AlarmStatus.LOCATION_TRIGGERED
    }

    fun isActive(): Boolean {
        return stateType == AlarmStatus.ACTIVE
    }

    fun isDeactivated(): Boolean {
        return stateType == AlarmStatus.CANCELED || stateType == AlarmStatus.SOLVED
    }

    fun isPendingLocationTrigger(): Boolean {
        return stateType == AlarmStatus.LOCATION_TRIGGERED_HOLD
    }

}

enum class AlarmStatus {
    ACTIVE,
    CANCELED,
    MANUALLY_TRIGGERED,
    TIME_TRIGGERED,
    LOCATION_TRIGGERED,
    SOLVED,
    LOCATION_TRIGGERED_HOLD
}