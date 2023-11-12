package com.guardy.guardyapp.ui.notifications

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.SeekBar
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.navArgs
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolygonOptions
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.model.active_routine.EVENT
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.active_routine.UserLiveData
import com.guardy.guardyapp.ui.routines.ZoneMarkupMode
import com.guardy.guardyapp.utils.GeometryUtils
import com.guardy.guardyapp.utils.TimeFormatterUtil

class NotificationAlertMapFragment : Fragment(), OnMapReadyCallback {

    private lateinit var googleMap: GoogleMap
    private val viewModel: NotificationsViewModel by activityViewModels()

    private var guardyAlertDialog: GuardyAlertDialog = GuardyAlertDialog()
    private val navigationArgs: NotificationAlertMapFragmentArgs by navArgs()

    private var locationHistory : List<UserLiveData> = listOf()

    private var polylineToIndex: Polyline? = null
    private var polylineFromIndex: Polyline? = null
    private var markerAtIndex: Marker? = null

    private var alreadyAdjustedCamera = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_notification_alert_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val mapFragment =
            childFragmentManager.findFragmentById(R.id.map) as com.google.android.gms.maps.SupportMapFragment?
        mapFragment?.getMapAsync(this)

        val id = navigationArgs.alertId

        // Trigger the fetchLocation method from your ViewModel
        viewModel.fetchUserLiveData(id)

        val infoButton = view.findViewById<View>(R.id.moreInfo)
        infoButton.setOnClickListener {
            val alert = viewModel.getAlertById(navigationArgs.alertId)
            val safeLocation = alert?.routineSensibleData?.routineSafeLocation

            val message = when (safeLocation?.zoneMarkupMode) {
                ZoneMarkupMode.ZONE -> "El área verde indica la zona segura marcada por ${alert.routineUserName}.\nEl trayecto en azul muestra el recorrido de ${alert.routineUserName}.\nUtiliza el slider para ver su ubicación en diferentes momentos."
                ZoneMarkupMode.ROUTE -> "El trayecto en verde muestra la ruta segura marcada por ${alert.routineUserName}.\nEl trayecto en azul indica el recorrido de ${alert.routineUserName}.\nUtiliza el slider para ver su ubicación en diferentes momentos."
                else -> "El camino marcado en azul es el que el usuario ha recorrido.\nPuedes mover el slider para ver donde se encontraba el usuario ha recorrido en cada momento."
            }
            guardyAlertDialog.showErrorMessage("Más información", message, requireContext())
        }

        viewModel.getUserLiveDataForAlarm(id).observe(viewLifecycleOwner) { locationHistory ->

            Log.d("NotificationAlertMapFragment", "observe: locationHistory: $locationHistory")
            if (locationHistory.isEmpty()) {
                return@observe
            }

            this.locationHistory = locationHistory
            if (this::googleMap.isInitialized){
                updateMap(locationHistory)
            }

        }


    }


    private fun getPosition(userLiveData: UserLiveData): LatLng {
        return LatLng(userLiveData.latitude, userLiveData.longitude)
    }


    override fun onMapReady(p0: GoogleMap) {
        googleMap = p0

        val progressBar: ProgressBar? = view?.findViewById(R.id.progress_bar)
        showUserSafeZone()

        if (locationHistory.isNotEmpty()) {
            updateMap(locationHistory)
        }

        viewModel.retrieveStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Loading -> {
                    progressBar?.visibility = View.VISIBLE
                }

                is GuardyTransactionResult.Success -> {
                    progressBar?.visibility = View.GONE

                }

                is GuardyTransactionResult.UserError -> {
                    guardyAlertDialog.showErrorMessage("Error", result.reason, requireContext())
                }

                else -> {}
            }
        }
    }

    private fun showUserSafeZone() {
        Log.d("NotificationAlertMapFragment", "showUserSafeZone: ")
        val alert = viewModel.getAlertById(navigationArgs.alertId)
        val safeLocation = alert?.routineSensibleData?.routineSafeLocation

        Log.d("NotificationAlertMapFragment", "showUserSafeZone: safeLocation: $safeLocation")
        if (safeLocation != null) {
            when (safeLocation.zoneMarkupMode) {
                ZoneMarkupMode.ZONE -> drawSafeZone(safeLocation.points)
                ZoneMarkupMode.ROUTE -> drawSafeRoute(safeLocation.points)
            }
        } else {
            Log.d("NotificationAlertMapFragment", "showUserSafeZone: safeLocation is null")
        }
    }

    private fun drawSafeRoute(points: List<LatLng>) {
        // Should be similar to RoutineCreateSelectSafeLocations.kt -> drawRoute()

        // Add start and end markers
        googleMap.addMarker(
            MarkerOptions()
                .position(points[0])
                .title("Comienzo de ruta segura marcada por el usuario") // poner nombre del usuario
        )

        googleMap.addMarker(
            MarkerOptions()
                .position(points[points.size - 1])
                .title("Fin de ruta segura marcada por el usuario") // poner nombre del usuario
        )


        // Create a PolylineOptions object
        val polylineOptions = PolylineOptions()
        polylineOptions.addAll(points)

        // Set some properties (optional)
        polylineOptions.width(10f)
        polylineOptions.color(ContextCompat.getColor(requireContext(), R.color.green_trigger))

        // Add the polyline to the map
        googleMap.addPolyline(polylineOptions)


        // Create a LatLngBounds.Builder
        val builder = LatLngBounds.Builder()

        // Add the points to the LatLngBounds.Builder
        points.forEach { i ->
            builder.include(i)
        }

        // Build the LatLngBounds
        val bounds = builder.build()

        // Create a CameraUpdate with the bounds, and set some padding (e.g., 50 pixels)
        val cameraUpdate = CameraUpdateFactory.newLatLngBounds(bounds, 50)

        // Move and zoom the camera to show the entire polyline
        googleMap.moveCamera(cameraUpdate)



    }

    private fun drawSafeZone(points: List<LatLng>) {
        val sortedPoints = GeometryUtils.findValidPermutation(points)

        // Create a PolygonOptions object
        val polygonOptions = PolygonOptions()
        polygonOptions.addAll(sortedPoints!!)

        // Set some properties (optional)
        polygonOptions.strokeWidth(5f)
        polygonOptions.strokeColor(ContextCompat.getColor(requireContext(), R.color.green_trigger))
        polygonOptions.fillColor(
            Color.argb(
                70,
                50,
                150,
                50
            )
        )  // This fills the trapezoid with a semi-transparent red color


        // Add the polygon to the map
        googleMap.addPolygon(polygonOptions)

        // move the camera to cover the entire polygon
        val builder = LatLngBounds.Builder()
        sortedPoints.forEach { i ->
            builder.include(i)
        }
        val bounds = builder.build()
        val cameraUpdate = CameraUpdateFactory.newLatLngBounds(bounds, 50)
        googleMap.moveCamera(cameraUpdate)

    }

    fun drawMapUntilIndex(index: Int, locationHistory: List<UserLiveData>) {
        Log.d("NotificationAlertMapFragment", "drawMapUntilIndex: index: $index")

        if (!this::googleMap.isInitialized) {
            return
        }


        val selectedLocation = locationHistory[index]

        // Draw the entire location history polyline up to the selected point
        polylineToIndex?.remove()
        val entirePolylineOptions = PolylineOptions().apply {
            color(Color.BLUE)
            width(10f)
        }
        for (i in 0..index) {
            entirePolylineOptions.add(getPosition(locationHistory[i]))
        }
        polylineToIndex = googleMap.addPolyline(entirePolylineOptions)


        // Draw the rest polyline of the location history from the selected point to the end
        polylineFromIndex?.remove()
        val restPolylineOptions = PolylineOptions().apply {
            color(Color.GRAY)
            width(4f)
        }
        for (i in index until locationHistory.size) {
            restPolylineOptions.add(getPosition(locationHistory[i]))
        }

        polylineFromIndex = googleMap.addPolyline(restPolylineOptions)


        // Add a marker for the current point
        markerAtIndex?.remove()
        markerAtIndex = googleMap.addMarker(
            MarkerOptions()
                .position(getPosition(selectedLocation))
                .title(TimeFormatterUtil.unixTimestampToUserTimezone(selectedLocation.timestamp))
        )
        markerAtIndex?.showInfoWindow()

        if (!alreadyAdjustedCamera) {
            moveCameraToCoverLocationHistory(locationHistory)
            alreadyAdjustedCamera = true
        }

    }

    private fun moveCameraToCoverLocationHistory(locationHistory: List<UserLiveData>) {

        // Create a LatLngBounds.Builder
        val builder = LatLngBounds.Builder()
        locationHistory.forEach { i ->
            builder.include(getPosition(i))
        }
        // Build the LatLngBounds
        val bounds = builder.build()
        // Create a CameraUpdate with the bounds, and set some padding (e.g., 50 pixels)
        val cameraUpdate = CameraUpdateFactory.newLatLngBounds(bounds, 50)
        // Move and zoom the camera to show the entire polyline
        googleMap.moveCamera(cameraUpdate)

    }


    private fun updateMap(locationHistory: List<UserLiveData>) {

        Log.d("NotificationAlertMapFragment", "updateMap: locationHistory: $locationHistory")
        // Draw a line connecting all the points in locationHistory
        val polylineOptions = PolylineOptions().apply {
            color(Color.BLUE)
            width(4f)
        }
        locationHistory.forEach { i ->
            val position = getPosition(i)
            polylineOptions.add(position)
        }
        googleMap.addPolyline(polylineOptions)

        googleMap.addMarker(
            MarkerOptions()
                .position(getPosition(locationHistory[0]))
                .title("Comienzo")
        )

        googleMap.addMarker(
            MarkerOptions()
                .position(getPosition(locationHistory[locationHistory.size - 1]))
                .title("Ultima ubicación")
        )

        drawMapUntilIndex(locationHistory.size - 1, locationHistory)

        val sk = view?.findViewById(R.id.timeSlider) as SeekBar

        sk.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, b: Boolean) {
                val index = (progress / 100.0 * (locationHistory.size - 1)).toInt()
                drawMapUntilIndex(index, locationHistory)
            }

            override fun onStartTrackingTouch(p0: SeekBar?) {
                // Optionally, add any logic you want to handle here when tracking starts
            }

            override fun onStopTrackingTouch(p0: SeekBar?) {
                // Optionally, add any logic you want to handle here when tracking stops
            }

        })

    }


}