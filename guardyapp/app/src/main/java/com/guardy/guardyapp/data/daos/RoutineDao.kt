package com.guardy.guardyapp.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.model.routine.RoutineState
import com.guardy.guardyapp.model.routine.RoutineWithState
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Query("SELECT * from routines ORDER BY name ASC")
    fun getRoutines(): Flow<MutableList<Routine>> // TODO: esto era FLOW<LIST>

    @Query("SELECT * FROM routine_states WHERE routineId = :routineId ORDER BY created_at DESC")
    fun getAllStatesOfRoutine(routineId: String): List<RoutineState>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :routineId")
    suspend fun getRoutineWithActiveState(routineId: String): RoutineWithState


    @Query("SELECT * from routines WHERE id = :id")
    fun getRoutine(id: String): Flow<Routine>

    @Insert
    suspend fun insert(routine: Routine)

    @Update
    suspend fun update(routine: Routine)

    @Delete
    suspend fun delete(routine: Routine)


    // Get all states for a routine
    @Query("SELECT * FROM routine_states WHERE routineId = :routineId ORDER BY created_at")
    suspend fun getAllStatesForRoutine(routineId: String): List<RoutineState>

    // Get the latest state for a routine
    @Query("SELECT * FROM routine_states WHERE routineId = :routineId ORDER BY created_at DESC LIMIT 1")
    fun getLatestStateForRoutine(routineId: String): RoutineState?

    @Insert
    suspend fun insertState(state: RoutineState)

}

