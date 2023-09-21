package com.guardy.guardyapp.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.location.Location
import androidx.fragment.app.Fragment

import android.os.Bundle
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest

import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.Circle
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolygonOptions
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions


import com.guardy.guardyapp.R
import java.text.SimpleDateFormat
import java.util.Date

class MapsFragment : Fragment(), GoogleMap.OnMarkerClickListener {

    private lateinit var map: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private lateinit var locationCallback: LocationCallback

    private lateinit var locationRequest: LocationRequest
    private var locationUpdateState = false


    companion object {
        const val REQUEST_CODE_LOCATION = 0
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1
        private const val REQUEST_CHECK_SETTINGS = 2
    }

    fun makeCircleBitmap(diameter: Int, color: Int): Bitmap {
        val output = Bitmap.createBitmap(diameter, diameter, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint()
        paint.isAntiAlias = true
        paint.color = color
        paint.style = Paint.Style.FILL
        canvas.drawCircle((diameter / 2).toFloat(), (diameter / 2).toFloat(), (diameter / 2).toFloat(), paint)
        return output
    }



    @SuppressLint("MissingPermission")
    private val callback = OnMapReadyCallback { googleMap ->

        map = googleMap
        val sydney = LatLng(37.7749, -122.4194)
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(sydney, 18f), 4000, null)
        enableMyLocation()
        map.setOnMarkerClickListener(this)
        //googleMap.moveCamera(CameraUpdateFactory.newLatLng(sydney))
        //map.animateCamera(CameraUpdateFactory.newLatLngZoom(coordinates,18f),4000,null)

        // On map click listener to draw the zone
        map.setOnMapClickListener { latLng ->
            drawZone(latLng)
        }

        val timeSlider: SeekBar = view?.findViewById(R.id.timeSlider) as SeekBar


        // Draw a line connecting all the points in locationHistory
        val polylineOptions = PolylineOptions().apply {
            color(Color.BLUE)
            width(4f)
        }
        locationHistory.forEach { (_, latLng) ->
            polylineOptions.add(latLng)
        }
        map.addPolyline(polylineOptions)

        map.addMarker(
            MarkerOptions()
                .position(locationHistory[0].second)
                .title("Start")
        )

        map.addMarker(
            MarkerOptions()
                .position(locationHistory[locationHistory.size -1].second)
                .title("End")
        )

        val movementTimeMarker = map.addMarker(
            MarkerOptions()
                .position(locationHistory[0].second)
                .title("Start")
        )

        var currentPolyline: Polyline? = null

        timeSlider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            @SuppressLint("SimpleDateFormat")
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val index = (progress / 100.0 * (locationHistory.size - 1)).toInt()
                val selectedLocation = locationHistory[index]

                // Remove the old polyline
                currentPolyline?.remove()

                // Draw a new polyline up to the selected point
                val currentPolylineOptions = PolylineOptions().apply {
                    color(Color.RED)
                    width(10f)
                }
                for (i in 0..index) {
                    currentPolylineOptions.add(locationHistory[i].second)
                }
                currentPolyline = map.addPolyline(currentPolylineOptions)


                // Update marker position and title
                movementTimeMarker!!.position = selectedLocation.second

                movementTimeMarker.title = SimpleDateFormat("hh:mm a").format(Date(selectedLocation.first))
                movementTimeMarker.showInfoWindow()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

    }



    private fun drawZone(latLng: LatLng) {

        Log.d("LastLocation", " ${latLng.latitude}, ${latLng.longitude}")
        val circleBitmap = makeCircleBitmap(100, Color.argb(32, 0, 255, 255))

        map.setOnMarkerClickListener { true }

        map.addMarker(
            MarkerOptions()
                .position(latLng)
                .icon(BitmapDescriptorFactory.fromBitmap(circleBitmap))

        )

    }


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_maps, container, false)
    }

    val locationHistory: List<Pair<Long, LatLng>> = listOf(
        Pair(1633027200000, LatLng(37.7749, -122.4194)),
        Pair(1633027250000, LatLng(37.7750, -122.4192)),
        Pair(1633027300000, LatLng(37.7752, -122.4189)),
        Pair(1633027350000, LatLng(37.7755, -122.4187)),
        Pair(1633027400000, LatLng(37.7758, -122.4185)),
        Pair(1633027450000, LatLng(37.7761, -122.4186)),

        Pair(1633027500000, LatLng(37.7761, -122.4186)),
        Pair(1633027550000, LatLng(37.7761, -122.4186)),
        Pair(1633027600000, LatLng(37.7761, -122.4186)),
        Pair(1633027650000, LatLng(37.7761, -122.4186)),
        Pair(1633027700000, LatLng(37.7761, -122.4186)),

        Pair(1633027750000, LatLng(37.7763, -122.4188)),
        Pair(1633027800000, LatLng(37.7764, -122.4191)),
        Pair(1633027850000, LatLng(37.7763, -122.4194)),
        Pair(1633027900000, LatLng(37.7761, -122.4196)),
        Pair(1633027950000, LatLng(37.7758, -122.4198)),
        Pair(1633028000000, LatLng(37.7755, -122.4200)),
        Pair(1633028050000, LatLng(37.7753, -122.4202)),
        Pair(1633028100000, LatLng(37.7751, -122.4204)),
        Pair(1633028150000, LatLng(37.7750, -122.4206)),
        Pair(1633028200000, LatLng(37.7749, -122.4208)),
        Pair(1633028250000, LatLng(37.7748, -122.4210))
    )



    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as SupportMapFragment?
        mapFragment?.getMapAsync(callback)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
        lastLocation()
        createLocationRequest()
    }

    private fun lastLocation(){
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(p0: LocationResult) {
                super.onLocationResult(p0)

                val lastLocation = p0.lastLocation
                Log.d("LastLocation", " ${lastLocation?.latitude.toString()}, ${lastLocation?.longitude.toString()}")

            }
        }
    }

    private fun startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(requireActivity(),
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE)
            return
        }
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.myLooper())
    }

    private fun isLocationPermissionGranted() =
        ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun enableMyLocation() {
        if (!::map.isInitialized) return
        if (isLocationPermissionGranted()) {
            map.isMyLocationEnabled = true
        } else {
            requestLocationPermission()
        }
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
        val client = LocationServices.getSettingsClient(requireActivity())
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
                    e.startResolutionForResult(requireActivity(),
                        REQUEST_CHECK_SETTINGS)
                } catch (sendEx: IntentSender.SendIntentException) {
                    // Ignore the error.
                }
            }
        }
    }


    private fun requestLocationPermission() {
        if (ActivityCompat.shouldShowRequestPermissionRationale(
                requireActivity(),
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        ) {
            Toast.makeText(
                requireContext(),
                "Acepta los permisos en configuracion",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            ActivityCompat.requestPermissions(
                requireActivity(),
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                REQUEST_CODE_LOCATION
            )
        }
    }

    @SuppressLint("MissingPermission")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        when (requestCode) {
            REQUEST_CODE_LOCATION -> if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                map.isMyLocationEnabled = true
            } else {
                Toast.makeText(
                    requireContext(),
                    "Acepta los permisos en configuracion",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onMarkerClick(p0: Marker) = false

}