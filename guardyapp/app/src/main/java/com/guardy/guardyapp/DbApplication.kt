package com.guardy.guardyapp

import android.app.Application
import com.guardy.guardyapp.data.AuthRoomDatabase
import com.guardy.guardyapp.data.RoutineRoomDatabase

class DbApplication : Application() {
    // Using by lazy so the database is only created when needed
    // rather than when the application starts
    val routineRoomDatabase: RoutineRoomDatabase by lazy { RoutineRoomDatabase.getDatabase(this) }

    val authRoomDatabase: AuthRoomDatabase by lazy { AuthRoomDatabase.getDatabase(this) }
}
