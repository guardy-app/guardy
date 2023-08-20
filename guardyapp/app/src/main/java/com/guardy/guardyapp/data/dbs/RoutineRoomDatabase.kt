package com.guardy.guardyapp.data.dbs

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.data.daos.UserDao
import com.guardy.guardyapp.model.user.User

@Database(entities = [Routine::class, User::class], version = 6, exportSchema = false)
abstract class RoutineRoomDatabase: RoomDatabase() {

    abstract fun routineDao(): RoutineDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: RoutineRoomDatabase? = null
        fun getDatabase(context: Context): RoutineRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RoutineRoomDatabase::class.java,
                    "routine_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                return instance
            }
        }
    }
}