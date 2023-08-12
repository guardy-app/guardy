package com.guardy.guardyapp.model.routine

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.guardy.guardyapp.data.daos.RoutineDao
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

    @ColumnInfo(name = "favorite")
    var favourite: Boolean = false,

)

// Extension function to fetch all states of a routine
suspend fun Routine.getAllStates(routineDao: RoutineDao): List<RoutineState> {
    return routineDao.getAllStatesForRoutine(this.id)
}

// Extension function to fetch the latest state of a routine
suspend fun Routine.getState(routineDao: RoutineDao): RoutineState? {
    return routineDao.getLatestStateForRoutine(this.id)
}

suspend fun Routine.setState(stateEnum: RoutineStateEnum, routineDao: RoutineDao) {
    // Create a new RoutineState instance
    val newState = RoutineState(
        routineStateId = 0,  // Auto-generated
        routineId = this.id,
        state = stateEnum,
        createdAt = System.currentTimeMillis()
    )

    // Persist the state in the database
    routineDao.insertState(newState)

    // Optional: Update the state in the Routine object (if needed)
    // this.state = newState
}


enum class RoutineStateEnum {
    STAND_BY, ACTIVATED, TRIGGERED, ABORTED, DEACTIVATED
}

@Entity(tableName = "routine_states")
data class RoutineState(
    @PrimaryKey(autoGenerate = true)
    val routineStateId: Long,

    val routineId: String,

    @ColumnInfo(name = "state")
    val state: RoutineStateEnum,

    @ColumnInfo(name = "created_at")
    val createdAt: Long, // timestamp

)

// https://developer.android.com/training/data-storage/room/relationships?hl=es-419#one-to-one
data class RoutineWithState(
    @Embedded val routine: Routine,
    @Relation(
        parentColumn = "id",
        entityColumn = "routineId"
    )
    val routineState: RoutineState
)