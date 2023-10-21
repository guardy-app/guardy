package com.guardy.guardyapp.ui.routines

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.LocationManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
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
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolygonOptions
import com.google.android.gms.maps.model.PolylineOptions
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.transition.MaterialContainerTransform
import com.google.maps.android.PolyUtil
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentRoutineCreateSelectSafeLocationsBinding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.RoutineSafeLocation
import com.guardy.guardyapp.utils.GeometryUtils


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

    private var currentMode = ZoneMarkupMode.ROUTE
    private lateinit var googleMap: GoogleMap

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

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
                        handleZoneClick(null)
                    }
                }
                ZoneMarkupMode.ROUTE -> {
                    if (routePoints.size > 0) {
                        routePoints.removeLast()
                        drawRoute()
                    }
                }
            }
        }

        binding.buttonCancel.setOnClickListener {
            closeSheetMenu()
        }


        binding.buttonRoute.setOnClickListener {

            if (currentMode == ZoneMarkupMode.ROUTE ) {
                closeSheetMenu()
                return@setOnClickListener
            }

            if (currentMode == ZoneMarkupMode.ZONE && zonePoints.size > 0) {
                // Show dialog to inform user that previous drawing will be deleted
                val builder = AlertDialog.Builder(requireContext())
                builder.setTitle("Reiniciar dibujo")
                builder.setMessage("Cambiar de modo borrará el dibujo actual. ¿Deseas continuar?")
                builder.setPositiveButton("Si") { _, _ ->
                    clearMap()
                    binding.instructionTextView.text =
                        getString(R.string.zone_selection_route_prompt)
                    currentMode = ZoneMarkupMode.ROUTE
                    updateButtons()
                    closeSheetMenu()
                }
                builder.setNegativeButton("Cancelar") { dialog, _ ->
                    dialog.dismiss()
                }
                builder.show()
            } else {
                binding.instructionTextView.text =
                    getString(R.string.zone_selection_route_prompt)
                currentMode = ZoneMarkupMode.ROUTE
                updateButtons()
                closeSheetMenu()
            }
        }

        binding.buttonZone.setOnClickListener {
            if (currentMode == ZoneMarkupMode.ZONE ) {
                closeSheetMenu()
                return@setOnClickListener
            }

            if (currentMode == ZoneMarkupMode.ROUTE && routePoints.size > 0) {
                // Show dialog to inform user that previous drawing will be deleted
                val builder = AlertDialog.Builder(requireContext())
                builder.setTitle("Reiniciar dibujo")
                builder.setMessage("Cambiar de modo borrará el dibujo actual. ¿Deseas continuar?")
                builder.setPositiveButton("Si") { _, _ ->
                    clearMap()
                    binding.instructionTextView.text =
                        getString(R.string.zone_selection_zone_prompt, REQUIRED_POINTS)
                    currentMode = ZoneMarkupMode.ZONE
                    updateButtons()
                    closeSheetMenu()
                }
                builder.setNegativeButton("Cancelar") { dialog, _ ->
                    dialog.dismiss()
                }
                builder.show()

            } else {
                binding.instructionTextView.text =
                    getString(R.string.zone_selection_zone_prompt, REQUIRED_POINTS)
                currentMode = ZoneMarkupMode.ZONE
                updateButtons()
                closeSheetMenu()
            }
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            mapsFragment = this@RoutineCreateSelectSafeLocations
        }

        TokenManager.isTokenValid.observe(viewLifecycleOwner) { tokenIsValid ->
            if (!tokenIsValid) {
                exitSession()
            }
        }


    }

    private fun exitSession(){
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        guardyAlertDialog.showErrorMessage("Sesión expirada","Se ha vencido la sesión, por favor inicie sesión nuevamente", requireContext())
        val navController = findNavController()
        navController.popBackStack(navController.graph.startDestinationId, false)
        navController.navigate(R.id.navigation_login)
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

        when (currentMode){
            ZoneMarkupMode.ZONE -> binding.instructionTextView.text =
                getString(R.string.zone_selection_zone_prompt)
            ZoneMarkupMode.ROUTE -> binding.instructionTextView.text =
                getString(R.string.zone_selection_route_prompt)
        }
    }


    private fun handleZoneClick(latLng: LatLng?) {

        if (zonePoints.size == REQUIRED_POINTS) {
            Toast.makeText(requireContext(), "Solo puedes seleccionar $REQUIRED_POINTS puntos", Toast.LENGTH_SHORT).show()
            return
        }

        if (latLng != null) {
            zonePoints.add(latLng)
        }

        googleMap.clear()
        drawMarkersOnPoints(zonePoints)

        val pointsRemaining = REQUIRED_POINTS - zonePoints.size

        if (pointsRemaining == REQUIRED_POINTS) {
            binding.instructionTextView.text = getString(R.string.zone_selection_zone_prompt)
            return
        }

        if (pointsRemaining == 1) {
            binding.instructionTextView.text = getString(R.string.zone_selection_1_remaining)
            return
        }

        if (pointsRemaining > 0) {
            binding.instructionTextView.text =
                getString(R.string.zone_selection_N_remaining, pointsRemaining)
            return
        }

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

        val sortedPoints = GeometryUtils.findValidPermutation(zonePoints)

        // Create a PolygonOptions object
        val polygonOptions = PolygonOptions()
        polygonOptions.addAll(sortedPoints!!)

        // Set some properties (optional)
        polygonOptions.strokeWidth(5f)
        polygonOptions.strokeColor(ContextCompat.getColor(requireContext(), R.color.green_trigger))
        polygonOptions.fillColor(Color.argb(70, 50, 150, 50))  // This fills the trapezoid with a semi-transparent red color


        // Add the polygon to the map
        googleMap.addPolygon(polygonOptions)

        binding.instructionTextView.text = getString(R.string.zone_selection_selected)

    }

    private fun handleRouteClick(latLng: LatLng) {
        // Add point to routePoints
        routePoints.add(latLng)
        drawRoute()
    }

    private fun drawRoute() {
        // Clear previous drawings
        googleMap.clear()

        drawMarkersOnPoints(routePoints)

        // Create a PolylineOptions object
        val polylineOptions = PolylineOptions()
        polylineOptions.addAll(routePoints)

        // Set some properties (optional)
        polylineOptions.width(10f)
        polylineOptions.color(ContextCompat.getColor(requireContext(), R.color.green_trigger))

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

        if (currentMode == ZoneMarkupMode.ZONE && zonePoints.size < REQUIRED_POINTS) {
            Toast.makeText(requireContext(), "Debes seleccionar $REQUIRED_POINTS puntos", Toast.LENGTH_SHORT).show()
            return
        }

        if (currentMode == ZoneMarkupMode.ROUTE && routePoints.size < 2) {
            Toast.makeText(requireContext(), "Debes seleccionar al menos 2 puntos", Toast.LENGTH_SHORT).show()
            return
        }

        val routineSafeLocation = RoutineSafeLocation(
            currentMode,
            200.0, // TODO: Change this to a user defined value
            when (currentMode) {
                ZoneMarkupMode.ZONE -> zonePoints
                ZoneMarkupMode.ROUTE -> routePoints
            }
        )

        viewModel.setRoutineSafeLocation(routineSafeLocation)

        val action = RoutineCreateSelectSafeLocationsDirections.actionRoutineCreateSelectSafeLocationsToNavigationRoutineCreate2()
        findNavController().navigate(action)
    }


    companion object {
        private const val REQUEST_LOCATION_PERMISSION_CODE = 1
        private const val REQUIRED_POINTS = 4
    }
}