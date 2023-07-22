package com.guardy.guardyapp

import android.app.Application
import com.guardy.guardyapp.data.RoutineRoomDatabase

class DbApplication : Application() {
    // Using by lazy so the database is only created when needed
    // rather than when the application starts
    val database: RoutineRoomDatabase by lazy { RoutineRoomDatabase.getDatabase(this) }
}
