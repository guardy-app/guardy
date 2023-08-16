package com.guardy.guardyapp.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.guardy.guardyapp.model.routine.Routine
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Query("SELECT * from routines")
    fun getRoutines(): Flow<List<Routine>>

    @Query("SELECT * from routines WHERE isFavourite=1")
    fun getFavouritesRoutines(): Flow<List<Routine>>

    @Query("SELECT * from routines WHERE state_stateType='ACTIVE'")
    fun getActiveRoutines(): Flow<List<Routine>>

    @Query("SELECT * from routines WHERE id = :id")
    fun getRoutine(id: String): Flow<Routine>

    @Insert
    suspend fun insert(routine: Routine)

    @Update
    suspend fun update(routine: Routine)

    @Delete
    suspend fun delete(routine: Routine)
}

