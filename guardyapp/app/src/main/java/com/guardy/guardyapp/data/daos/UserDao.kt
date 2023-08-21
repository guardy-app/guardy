package com.guardy.guardyapp.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.guardy.guardyapp.model.user.User
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Query("SELECT * from users where id=:id")
    fun getUser(id:String): Flow<User>

    @Query("SELECT * from users where mail=:mail")
    fun getUserByMail(mail:String): Flow<User>

    @Insert
    suspend fun insert(user: User)

    @Update
    suspend fun update(user: User)

    @Delete
    suspend fun delete(user: User)

    @Upsert
    suspend fun upsert(user: User)
}