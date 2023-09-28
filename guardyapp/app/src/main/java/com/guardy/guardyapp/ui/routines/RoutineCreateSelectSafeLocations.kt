package com.guardy.guardyapp.ui.routines

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolygonOptions
import com.google.android.gms.maps.model.PolylineOptions
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.transition.MaterialContainerTransform
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentRoutineCreateSelectSafeLocationsBinding
import kotlin.math.atan2

enum class DrawingMode {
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

    var currentMode = DrawingMode.ROUTE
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

        updateButtons()

        binding.menuFab.setOnClickListener {
            openSheetMenu()
        }

        binding.undoFab.setOnClickListener {
            when (currentMode) {
                DrawingMode.ZONE -> {
                    if (zonePoints.size > 0) {
                        zonePoints.removeLast()
                        drawZone()
                    }
                }
                DrawingMode.ROUTE -> {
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
            if (currentMode == DrawingMode.ZONE && zonePoints.size > 0) {
                // TODO: Show dialog to inform user that previous drawing will be deleted

                clearMap()
            }

            currentMode = DrawingMode.ROUTE
            updateButtons()
            closeSheetMenu()
        }

        binding.buttonZone.setOnClickListener {
            if (currentMode == DrawingMode.ROUTE && routePoints.size > 0) {
                // TODO: Show dialog to inform user that previous drawing will be deleted
                clearMap()
            }

            currentMode = DrawingMode.ZONE
            updateButtons()
            closeSheetMenu()
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            mapsFragment = this@RoutineCreateSelectSafeLocations
        }


    }

    private fun updateButtons() {
        if (currentMode == DrawingMode.ROUTE) {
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


    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        // Add a marker in Sydney and move the camera
        val sydney = LatLng(-34.0, 151.0)
        googleMap.addMarker(MarkerOptions().position(sydney).title("Marker in Sydney"))
        googleMap.moveCamera(CameraUpdateFactory.newLatLng(sydney))

        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(sydney, 18f), 4000, null)


        // Set up touch event to add points to the Heatmap
        googleMap.setOnMapClickListener { latLng ->
            when (currentMode) {
                DrawingMode.ZONE -> handleZoneClick(latLng)
                DrawingMode.ROUTE -> handleRouteClick(latLng)
            }        
        }
    }

    private fun handleZoneClick(latLng: LatLng) {
        zonePoints.add(latLng)
        drawZone()
    }

    private fun drawZone() {
        // Clear previous drawings
        googleMap.clear()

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

        // Create a PolylineOptions object
        val polylineOptions = PolylineOptions()
        polylineOptions.addAll(routePoints)

        // Set some properties (optional)
        polylineOptions.width(5f)
        polylineOptions.color(Color.BLUE)

        // Add the polyline to the map
        googleMap.addPolyline(polylineOptions)
    }

    fun clearMap() {
        zonePoints.clear()
        routePoints.clear()
        googleMap.clear()  // This clears all drawings on the map
    }





    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun onNextClick() {
        val action = RoutineCreateSelectSafeLocationsDirections.actionRoutineCreateSelectSafeLocationsToNavigationRoutineCreate2()
        findNavController().navigate(action)
    }

    fun onChangedMyMindClick() {
        val action = RoutineCreateSelectSafeLocationsDirections.actionRoutineCreateSelectSafeLocationsToNavigationRoutineCreate2()
        findNavController().navigate(action)
    }
}