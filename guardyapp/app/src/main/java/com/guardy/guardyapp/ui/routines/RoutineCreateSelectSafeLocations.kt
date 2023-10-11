package com.guardy.guardyapp.ui.routines

import android.content.Context
import android.graphics.Color
import android.location.LocationManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.transition.TransitionManager
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.PolygonOptions
import com.google.android.gms.maps.model.PolylineOptions
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.transition.MaterialContainerTransform
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentRoutineCreateSelectSafeLocationsBinding

import android.Manifest
import android.content.pm.PackageManager
import com.google.android.gms.maps.model.MarkerOptions
import com.guardy.guardyapp.model.RoutineSafeLocation


enum class ZoneMarkupMode {
    ZONE, ROUTE
}


class RoutineCreateSelectSafeLocations : Fragment(), OnMapReadyCallback {

    private var _binding: FragmentRoutineCreateSelectSafeLocationsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }

    var currentMode = ZoneMarkupMode.ROUTE
    private lateinit var googleMap: GoogleMap

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutineCreateSelectSafeLocationsBinding.inflate(inflater, container, false)

        // Initialize map
        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        val ac = activity as MainActivity
        if (activity is MainActivity) {
            ac.checkAndRequestLocationPermission()
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.sheet.visibility = View.GONE
        updateButtons()

        binding.menuFab.setOnClickListener {
            openSheetMenu()
        }

        binding.undoFab.setOnClickListener {
            when (currentMode) {
                ZoneMarkupMode.ZONE -> {
                    if (zonePoints.size > 0) {
                        zonePoints.removeLast()
                        drawZone()
                    }
                }
                ZoneMarkupMode.ROUTE -> {
                    if (routePoints.size > 0) {
                        routePoints.removeLast()
                        drawPolyLine()
                    }
                }
            }
        }

        binding.buttonCancel.setOnClickListener {
            closeSheetMenu()
        }

        binding.buttonRoute.setOnClickListener {
            if (currentMode == ZoneMarkupMode.ZONE && zonePoints.size > 0) {
                // TODO: Show dialog to inform user that previous drawing will be deleted

                clearMap()
            }

            currentMode = ZoneMarkupMode.ROUTE
            updateButtons()
            closeSheetMenu()
        }

        binding.buttonZone.setOnClickListener {
            if (currentMode == ZoneMarkupMode.ROUTE && routePoints.size > 0) {
                // TODO: Show dialog to inform user that previous drawing will be deleted
                clearMap()
            }

            currentMode = ZoneMarkupMode.ZONE
            updateButtons()
            closeSheetMenu()
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            mapsFragment = this@RoutineCreateSelectSafeLocations
        }


    }

    private fun updateButtons() {
        if (currentMode == ZoneMarkupMode.ROUTE) {
            binding.buttonRoute.setBackgroundColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color.custom_green
                )
            )
            binding.buttonZone.setBackgroundColor(Color.GRAY)
            binding.menuFab.setImageResource(R.drawable.ic_route)
        } else {
            binding.buttonRoute.setBackgroundColor(Color.GRAY)
            binding.buttonZone.setBackgroundColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color.custom_green
                )
            )
            binding.menuFab.setImageResource(R.drawable.ic_zone)
        }
    }

    private fun closeSheetMenu() {

        // If already closed dont do anything
        if (binding.sheet.visibility == View.GONE) {
            return
        }

        val fab: FloatingActionButton = binding.menuFab
        val sheet: MaterialCardView = binding.sheet

        val transform = MaterialContainerTransform().apply {
            startView = sheet
            endView = fab
            duration = 300 // Optional
            // Other customization
        }

        // Cast binding.root to ViewGroup
        TransitionManager.beginDelayedTransition(binding.root as ViewGroup, transform)
        sheet.visibility = View.GONE
        fab.visibility = View.VISIBLE
    }

    private fun openSheetMenu() {
        val fab: FloatingActionButton = binding.menuFab
        val sheet: MaterialCardView = binding.sheet

        val transform = MaterialContainerTransform().apply {
            startView = fab
            endView = sheet
            duration = 300 // Optional
            // Other customization
        }

        // Cast binding.root to ViewGroup
        TransitionManager.beginDelayedTransition(binding.root as ViewGroup, transform)
        sheet.visibility = View.VISIBLE
        fab.visibility = View.GONE
    }


    private val zonePoints = mutableListOf<LatLng>()
    private val routePoints = mutableListOf<LatLng>()


    private fun moveToUserLocation() {
        // Check if permissions are granted
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED || ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            // Permission is granted
            googleMap.isMyLocationEnabled = true

            val locationManager = requireActivity().getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            if (location != null) {
                val userLocation = LatLng(location.latitude, location.longitude)
                googleMap.moveCamera(CameraUpdateFactory.newLatLng(userLocation))
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(userLocation, 18f), 4000, null)
            } else {
                // Handle situation where location is null (e.g., display a message to the user)
            }

        } else {
            // Request location permissions
            ActivityCompat.requestPermissions(
                requireActivity(),
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                REQUEST_LOCATION_PERMISSION_CODE
            )
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        map.uiSettings.isMapToolbarEnabled = false
        moveToUserLocation()

        // Set up touch event to add points to the Heatmap
        googleMap.setOnMapClickListener { latLng ->
            closeSheetMenu()
            when (currentMode) {
                ZoneMarkupMode.ZONE -> handleZoneClick(latLng)
                ZoneMarkupMode.ROUTE -> handleRouteClick(latLng)
            }        
        }
    }

    private fun handleZoneClick(latLng: LatLng) {
        zonePoints.add(latLng)
        drawZone()
    }

    private fun drawMarkersOnPoints(points: List<LatLng>) {
        for (point in points) {
            // draw a marker on the points
            val m = MarkerOptions()
                .position(point)

            googleMap.addMarker(m)

        }
    }

    private fun drawZone() {
        // Clear previous drawings
        googleMap.clear()

        drawMarkersOnPoints(zonePoints)

        // Check if there are enough points to draw a trapezoid
        if (zonePoints.size >= 3) {

            // Create a PolygonOptions object
            val polygonOptions = PolygonOptions()
            polygonOptions.addAll(zonePoints)

            // Set some properties (optional)
            polygonOptions.strokeWidth(5f)
            polygonOptions.strokeColor(Color.RED)

            // Add the polygon to the map
            googleMap.addPolygon(polygonOptions)
        }
    }

    private fun handleRouteClick(latLng: LatLng) {
        // Add point to routePoints
        routePoints.add(latLng)
        drawPolyLine()
    }

    private fun drawPolyLine() {
        // Clear previous drawings
        googleMap.clear()

        drawMarkersOnPoints(routePoints)

        // Create a PolylineOptions object
        val polylineOptions = PolylineOptions()
        polylineOptions.addAll(routePoints)

        // Set some properties (optional)
        polylineOptions.width(5f)
        polylineOptions.color(Color.BLUE)

        // Add the polyline to the map
        googleMap.addPolyline(polylineOptions)
    }

    private fun clearMap() {
        zonePoints.clear()
        routePoints.clear()
        googleMap.clear()  // This clears all drawings on the map
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun onNextClick() {
        val routineSafeLocation = RoutineSafeLocation(
            currentMode,
            0.0,
            when (currentMode) {
                ZoneMarkupMode.ZONE -> zonePoints
                ZoneMarkupMode.ROUTE -> routePoints
            }
        )

        viewModel.setRoutineSafeLocation(routineSafeLocation)

        val action = RoutineCreateSelectSafeLocationsDirections.actionRoutineCreateSelectSafeLocationsToNavigationRoutineCreate2()
        findNavController().navigate(action)
    }

    fun onChangedMyMindClick() {
        val action = RoutineCreateSelectSafeLocationsDirections.actionRoutineCreateSelectSafeLocationsToNavigationRoutineCreate2()
        findNavController().navigate(action)
    }

    companion object {
        private const val REQUEST_LOCATION_PERMISSION_CODE = 1
    }
}