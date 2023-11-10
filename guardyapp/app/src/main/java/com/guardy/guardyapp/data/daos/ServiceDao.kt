package com.guardy.guardyapp.data.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.guardy.guardyapp.model.FileData
import kotlinx.coroutines.flow.Flow


@Dao
interface ServiceDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSentFile(sentFile: FileData)

    @Query("DELETE FROM file_data WHERE id = :id")
    suspend fun deleteSentFile(id: Int)

    @Query("SELECT * FROM file_data WHERE alarm_id = :alarmId")
    fun getFilesSentToServerForAlarm(alarmId: String): Flow<List<FileData>>

    @Query("DELETE FROM file_data WHERE alarm_id = :alarmId")
    fun deleteAllAssociatedWithAlarm(alarmId: String)
}