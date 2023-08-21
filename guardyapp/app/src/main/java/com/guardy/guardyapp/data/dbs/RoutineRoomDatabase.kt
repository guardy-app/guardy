package com.guardy.guardyapp.data.dbs

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.guardy.guardyapp.data.daos.ContactDao
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.data.daos.UserDao
import com.guardy.guardyapp.model.contact.Contact
import com.guardy.guardyapp.model.user.User

@Database(entities = [Routine::class, User::class, Contact::class], version = 7, exportSchema = false)
abstract class GuardyRoomDatabase: RoomDatabase() {

    abstract fun routineDao(): RoutineDao
    abstract fun userDao(): UserDao
    abstract fun contactDao(): ContactDao


    companion object {
        @Volatile
        private var INSTANCE: GuardyRoomDatabase? = null
        fun getDatabase(context: Context): GuardyRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GuardyRoomDatabase::class.java,
                    "guardy_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                return instance
            }
        }
    }
}