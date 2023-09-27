package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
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
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.transition.MaterialContainerTransform
import com.google.maps.android.heatmaps.HeatmapTileProvider.Builder
import com.google.maps.android.heatmaps.HeatmapTileProvider.DEFAULT_RADIUS
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentRoutineCreateSelectSafeLocationsBinding


class RoutineCreateSelectSafeLocations : Fragment(), OnMapReadyCallback {

    private var _binding: FragmentRoutineCreateSelectSafeLocationsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }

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

        val fab: FloatingActionButton = binding.undoFab
        val sheet: MaterialCardView = binding.sheet

        fab.setOnClickListener {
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

        val cancel = binding.buttonCancel
        cancel.setOnClickListener {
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


        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            mapsFragment = this@RoutineCreateSelectSafeLocations
        }


    }


    private val points = mutableListOf<LatLng>()


    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        // Add a marker in Sydney and move the camera
        val sydney = LatLng(-34.0, 151.0)
        googleMap.addMarker(MarkerOptions().position(sydney).title("Marker in Sydney"))
        googleMap.moveCamera(CameraUpdateFactory.newLatLng(sydney))

        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(sydney, 18f), 4000, null)


        // Set up touch event to add points to the Heatmap
        googleMap.setOnMapClickListener { latLng ->
            points.add(latLng)
            addHeatMap()
        }

    }

    private fun addHeatMap() {
        // Create the HeatmapTileProvider, passing it the latlngs of the police stations.
        val provider = Builder()
            .data(points)
            .radius(DEFAULT_RADIUS)
            .build()

        // Add the tile overlay to the map.
        val overlay = googleMap.addTileOverlay(com.google.android.gms.maps.model.TileOverlayOptions().tileProvider(provider))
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