package com.guardy.guardyapp.data

import android.app.Application
import com.guardy.guardyapp.data.dbs.AuthRoomDatabase
import com.guardy.guardyapp.data.dbs.ContactDatabase
import com.guardy.guardyapp.data.dbs.RoutineRoomDatabase

class DbApplication : Application() {
    // Using by lazy so the database is only created when needed
    // rather than when the application starts
    val routineRoomDatabase: RoutineRoomDatabase by lazy { RoutineRoomDatabase.getDatabase(this) }

    val contactDatabase: ContactDatabase by lazy { ContactDatabase.getDatabase(this) }

    val authRoomDatabase: AuthRoomDatabase by lazy { AuthRoomDatabase.getDatabase(this) }
}
