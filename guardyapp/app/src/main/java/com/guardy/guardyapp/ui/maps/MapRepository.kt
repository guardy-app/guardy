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

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var locationRequest: LocationRequest
    private var locationUpdateState = false


    //const val REQUEST_CODE_LOCATION = 0
    //private const val LOCATION_PERMISSION_REQUEST_CODE = 1
    private const val REQUEST_CHECK_SETTINGS = 2


    fun initializeLocationActivity(activity: Activity){
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(activity)

    }

    fun initializeLocation() {
        lastLocation()
        createLocationRequest()
    }
    private fun lastLocation(){
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(p0: LocationResult) {
                super.onLocationResult(p0)
                val lastLocation = p0.lastLocation
                val ubicacion = LiveData(lastLocation?.latitude.toString(),lastLocation?.longitude.toString(), LocalDateTime.now())
                //viewModel.saveLocation(ubicacion)
                Log.d("LastLocation", " ${lastLocation?.latitude.toString()}, ${lastLocation?.longitude.toString()}")
            }
        }
    }
    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        /*if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(Activity(),
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                MapRepository.LOCATION_PERMISSION_REQUEST_CODE
            )
            return
        }*/
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.myLooper())
    }
    private fun createLocationRequest() {
        // 1
        locationRequest = LocationRequest()
        // 2
        locationRequest.interval = 10000
        // 3
        locationRequest.fastestInterval = 5000
        locationRequest.priority = LocationRequest.PRIORITY_HIGH_ACCURACY

        val builder = LocationSettingsRequest.Builder()
            .addLocationRequest(locationRequest)

        // 4
        val client = LocationServices.getSettingsClient(Activity())
        val task = client.checkLocationSettings(builder.build())

        // 5
        task.addOnSuccessListener {
            locationUpdateState = true
            startLocationUpdates()
        }
        task.addOnFailureListener { e ->
            // 6
            if (e is ResolvableApiException) {
                // Location settings are not satisfied, but this can be fixed
                // by showing the user a dialog.
                try {
                    // Show the dialog by calling startResolutionForResult(),
                    // and check the result in onActivityResult().
                    e.startResolutionForResult(Activity(),
                        REQUEST_CHECK_SETTINGS
                    )
                } catch (sendEx: IntentSender.SendIntentException) {
                    // Ignore the error.
                }
            }
        }
    }

}