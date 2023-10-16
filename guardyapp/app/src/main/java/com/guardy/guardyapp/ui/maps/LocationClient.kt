package com.guardy.guardyapp.ui.maps

import android.location.Location
import kotlinx.coroutines.flow.Flow
import kotlin.coroutines.suspendCoroutine

interface LocationClient {

    fun getLocationUpdates(interval: Long): Flow<Location>

    class LocationException(message: String): Exception()

    suspend fun getLastLocation(): Location?

    }