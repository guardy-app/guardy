package com.guardy.guardyapp.data

import android.app.Application
import com.guardy.guardyapp.data.dbs.GuardyRoomDatabase

class DbApplication : Application() {
    // Using by lazy so the database is only created when needed
    // rather than when the application starts
    val guardyRoomDatabase: GuardyRoomDatabase by lazy { GuardyRoomDatabase.getDatabase(this) }

}
