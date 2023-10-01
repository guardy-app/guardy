package com.guardy.guardyapp.ui.maps

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.IntentSender
import android.os.Looper
import android.util.Log
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.guardy.guardyapp.model.LiveData
import com.guardy.guardyapp.ui.routines.RoutineDetailFragment
import java.time.LocalDateTime

object MapRepository {

    var locationActive = false

    fun changeState(){
        locationActive = !locationActive
    }
}