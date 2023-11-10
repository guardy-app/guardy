package com.guardy.guardyapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.guardy.guardyapp.data.converters.Converters
import com.guardy.guardyapp.data.converters.FileConverter
import com.guardy.guardyapp.data.converters.PointsConverter
import com.guardy.guardyapp.data.daos.ContactDao
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.data.daos.ServiceDao
import com.guardy.guardyapp.data.daos.UserDao
import com.guardy.guardyapp.model.active_routine.Alarm
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.model.RoutineContactCrossRef
import com.guardy.guardyapp.model.RoutineSensibleData
import com.guardy.guardyapp.model.User


@Database(entities = [Routine::class, User::class, Contact::class, Alarm::class, RoutineContactCrossRef::class, RoutineSensibleData::class, FileData::class ], version = 5, exportSchema = false)
@TypeConverters(Converters::class, FileConverter::class, PointsConverter::class)
abstract class GuardyRoomDatabase: RoomDatabase() {

    abstract fun routineDao(): RoutineDao
    abstract fun userDao(): UserDao
    abstract fun contactDao(): ContactDao
    abstract fun serviceDao(): ServiceDao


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