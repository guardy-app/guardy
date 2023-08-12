package com.guardy.guardyapp.data.dbs

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.guardy.guardyapp.model.user.User
import com.guardy.guardyapp.data.daos.UserDao

@Database(entities = [User::class], version = 1, exportSchema = false)
abstract class AuthRoomDatabase : RoomDatabase(){

    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: AuthRoomDatabase? = null
        fun getDatabase(context: Context): AuthRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AuthRoomDatabase::class.java,
                    "auth_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                return instance
            }
        }
    }
}