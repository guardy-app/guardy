package com.guardy.guardyapp.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.guardy.guardyapp.model.Alarm
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.RoutineWithContacts
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Query("SELECT * from routines WHERE owner_user_id = :userId")
    fun getRoutinesForUser(userId: String): Flow<List<Routine>>

    @Query("SELECT * from routines WHERE isFavourite=1 AND owner_user_id = :userId")
    fun getFavouritesRoutinesForUser(userId: String): Flow<List<Routine>>
    @Query("SELECT * from routines JOIN alarms ON alarms.routine_id = routines.id " +
            "WHERE alarms.state_type='ACTIVE' AND routines.owner_user_id = :userId ")
    fun getActiveRoutinesForUser(userId: String): Flow<List<Routine>>

    @Query("SELECT * from routines JOIN alarms ON alarms.routine_id = :routineId " +
            "WHERE alarms.state_type='ACTIVE' AND routines.owner_user_id = :userId ")
    fun getRoutineAreActiveForUser(userId: String, routineId : String): Flow<List<Routine>>

    @Query("SELECT * from routines JOIN alarms ON alarms.routine_id = :routineId " +
            "WHERE alarms.state_type='DESACTIVATED' AND routines.owner_user_id = :userId ")
    fun getRoutineAreDesactiveForUser(userId: String, routineId : String): Flow<List<Routine>>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :routineId")
    fun getRoutineWithContacts(routineId : String): Flow<RoutineWithContacts>

    @Query("SELECT * from routines WHERE id = :id")
    fun getRoutine(id: String): Flow<Routine>

    @Query("SELECT * from alarms JOIN routines ON alarms.routine_id = :routineId")
    fun getAlarmWithRoutineId(routineId: String): Flow<Alarm>

    @Insert
    suspend fun insert(routine: Routine)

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

