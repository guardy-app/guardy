package com.guardy.guardyapp.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.guardy.guardyapp.model.active_routine.Alarm
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.RoutineSensibleData
import com.guardy.guardyapp.model.RoutineWithContacts
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Query("SELECT * from routines WHERE owner_user_id = :userId")
    fun getRoutinesForUser(userId: String): Flow<List<Routine>>

    @Query("SELECT * from routines WHERE isFavourite=1 AND owner_user_id = :userId")
    fun getFavouritesRoutinesForUser(userId: String): Flow<List<Routine>>

    @Transaction
    @Query("SELECT * FROM routines WHERE routine_id = :routineId")
    fun getRoutineWithContacts(routineId: String): Flow<RoutineWithContacts>

    @Query("SELECT * from routines WHERE routine_id = :id")
    fun getRoutine(id: String): Flow<Routine>

    @Query("SELECT * from routine_sensible_data WHERE routine_id = :id")
    fun getRoutineSensibleData(id: String): Flow<RoutineSensibleData>

    @Query("SELECT * from alarms WHERE alarm_id = :id")
    fun getAlarm(id: String): Flow<Alarm>

    @Query("SELECT * from alarms JOIN routines ON alarms.routine_id = routines.routine_id WHERE (alarms.state_type='ACTIVE' OR alarms.state_type='MANUALLY_TRIGGERED' OR alarms.state_type='TIME_TRIGGERED' OR alarms.state_type='LOCATION_TRIGGERED' OR alarms.state_type='LOCATION_TRIGGERED_HOLD') AND routines.owner_user_id = :userId")
    fun getActiveOrTriggeredAlarms(userId: String): Flow<List<Alarm>>

    @Query("SELECT * from routine_sensible_data JOIN alarms ON routine_sensible_data.routine_id = alarms.routine_id WHERE alarms.alarm_id = :alarmId")
    fun getRoutineSensibleDataForAlarm(alarmId: String): Flow<RoutineSensibleData>

    @Query("SELECT * from routines JOIN alarms ON routines.routine_id = alarms.routine_id WHERE alarms.alarm_id = :alarmId")
    fun getRoutineFromAlarmId(alarmId: String): Flow<Routine>

    @Insert
    suspend fun insert(routine: Routine)

    @Upsert
    suspend fun insertRoutineSensibleData(routineSensibleData: RoutineSensibleData)

    @Update
    suspend fun update(routine: Routine)

    @Delete
    suspend fun delete(routine: Routine)

    @Insert
    suspend fun insertAlarm(alarm: Alarm)

    @Update
    suspend fun updateAlarm(alarm: Alarm)

    @Delete
    suspend fun deleteAlarm(alarm: Alarm)

}

