package com.guardy.guardyapp.model.routine

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.user.User
import com.squareup.moshi.Json

enum class TriggerType {
    MANUAL, SCHEDULED
}

@Entity(
    tableName = "routines",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["owner_user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)data class Routine(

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

    @ColumnInfo(name = "isFavourite")
    var isFavourite: Boolean,

    @Embedded(prefix = "state_")
    var state: State = State(StateType.STAND_BY, System.currentTimeMillis()),

    @ColumnInfo(name = "creation_time")
    var creationTime: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "owner_user_id")
    val ownerUserId: String = TokenManager.getUserId()

    ){
    fun setState(stateType: StateType){
        state = State(stateType, System.currentTimeMillis())
    }

}


enum class StateType {
    STAND_BY, ACTIVE, ALARMED, DESACTIVATED
}

data class State(
    var stateType: StateType,
    val time: Long
)