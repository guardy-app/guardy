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
            parentColumns = ["routineId"],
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

    @Json(name = "creation_time")
    @ColumnInfo(name = "creation_time")
    var creationTime: Long = System.currentTimeMillis(),

    @Json(name = "update_time")
    @ColumnInfo(name = "update_time")
    var updateTime: Long = System.currentTimeMillis()
){
    fun setState(stType: StateType){
        stateType = stType
    }

    fun updateTime(){
        updateTime = System.currentTimeMillis()
    }
}
enum class StateType {
    ACTIVE, ALARMED, DESACTIVATED
}
