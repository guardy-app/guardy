package com.guardy.guardyapp.ui.routines

import android.Manifest
import android.annotation.SuppressLint
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Looper
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentRoutineActivatedBinding
import com.guardy.guardyapp.model.Alarm
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.LiveData
import com.guardy.guardyapp.model.Routine
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class RoutineActivatedFragment : Fragment() {

    lateinit var routine: Routine
    lateinit var alarm: Alarm
    private val navigationArgs: RoutineActivatedFragmentArgs by navArgs()

    private var _binding: FragmentRoutineActivatedBinding? = null
    private val binding get() = _binding!!

    private val routinesViewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }
    private var countdownTimer: CountDownTimer? = null

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

    private val REQUEST_CHECK_SETTINGS = 2
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var locationRequest: LocationRequest
    private var locationUpdateState = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutineActivatedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


        val routineId = navigationArgs.routineId
        val alarmId = navigationArgs.alarmId

        Log.d("RoutineActivatedFragment", "routineId: $routineId")
        Log.d("RoutineActivatedFragment", "alarmId: $alarmId")

        routinesViewModel.getRoutineById(routineId).asLiveData().observe(this.viewLifecycleOwner) { selectedItem ->
            if (selectedItem != null) {
                routine = selectedItem
                bind(routine)

                if (!routine.isTimeBased){
                    binding.isTimeBased.visibility = View.GONE
                    binding.countdownTimer.visibility = View.GONE
                }
            } else {
                goToViewAllRoutines()
            }
        }

        routinesViewModel.getAlarmById(alarmId).asLiveData().observe(this.viewLifecycleOwner) { selectedItem ->
            alarm = selectedItem

            val trascurredTime = System.currentTimeMillis() - alarm.creationTime
            Log.d("RoutineActivatedFragment", "trascurredTime: $trascurredTime")
            startCountdownTimer(alarm.minutesUntilActivation * 60 - trascurredTime / 1000)

        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineActivatedFragment = this@RoutineActivatedFragment
        }

    }

    override fun onStart(){
        super.onStart()
        initializeLocation()
    }

    override fun onPause() {
        super.onPause()
        lifecycleScope.launch {
            lastLocation()
            createLocationRequest()
        }
    }
    private fun initializeLocation(){
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
        lifecycleScope.launch {
            lastLocation()
            createLocationRequest()
        }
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
        if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(requireActivity(),
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                MainActivity.LOCATION_PERMISSION_REQUEST_CODE
            )
            return
        }
        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback, Looper.myLooper())
    }
    private fun createLocationRequest() {

        locationRequest = LocationRequest()
        locationRequest.interval = 10000
        locationRequest.fastestInterval = 5000
        locationRequest.priority = LocationRequest.PRIORITY_HIGH_ACCURACY

        val builder = LocationSettingsRequest.Builder()
            .addLocationRequest(locationRequest)

        val client = LocationServices.getSettingsClient(requireActivity())
        val task = client.checkLocationSettings(builder.build())

        task.addOnSuccessListener {
            locationUpdateState = true
            startLocationUpdates()
        }
        task.addOnFailureListener { e ->
            if (e is ResolvableApiException) {
                // Location settings are not satisfied, but this can be fixed
                // by showing the user a dialog.
                try {
                    // Show the dialog by calling startResolutionForResult(),
                    // and check the result in onActivityResult().
                    e.startResolutionForResult(
                        requireActivity(),
                        REQUEST_CHECK_SETTINGS
                    )
                } catch (sendEx: IntentSender.SendIntentException) {
                    // Ignore the error.
                }
            }
        }
    }

    private fun stopLocationUpdates() {
        // Stop location updates when they are no longer needed
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }


    private fun startCountdownTimer(secondsToActivation: Long) {

        countdownTimer?.cancel()  // Cancel any existing timers

        countdownTimer = object : CountDownTimer((secondsToActivation * 1000), 1000) {  // Update every second
            override fun onTick(millisUntilFinished: Long) {
                val minutes = (millisUntilFinished / 1000) / 60
                val seconds = (millisUntilFinished / 1000) % 60
                binding.countdownTimer.text = String.format("%02d:%02d", minutes, seconds)
            }

            override fun onFinish() {
                binding.countdownTimer.text = "00:00"
                // Do something when the timer finishes
            }
        }.start()
    }

    private fun bind(routine: Routine) {
        binding.apply {
            buttonActiveRoutine.text = routine.name
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        countdownTimer?.cancel()
        _binding = null
    }

    fun desactiveAlarm(){

        routinesViewModel.deactivateAlarm(alarm)

        routinesViewModel.saveAlarmStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("RoutineActivatedFragment", "Success")
                    goToHome()
                    guardyAlertDialog.showErrorMessage("Aviso", "Rutina ${routine.name} desactivada.",requireContext())

                }
                is GuardyTransactionResult.Error -> {
                    Log.d("RoutineActivatedFragment", "Error")
                    guardyAlertDialog.showErrorMessage("Error", "La rutina ${routine.name} no se pudo desactivar.",requireContext())
                }
                else -> {}
            }
        }


    }

    fun showDetailRoutine(){
        val action = RoutineActivatedFragmentDirections.actionNavigationRoutineActivatedToNavigationRoutineDetail(routine.routineId)
        findNavController().navigate(action)
    }

    fun triggerAlarm(){

        routinesViewModel.triggerAlarm(alarm)

        routinesViewModel.saveAlarmStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("RoutineActivatedFragment", "Success")
                    goToHome()
                    guardyAlertDialog.showErrorMessage("Aviso", "Rutina ${routine.name} disparada.",requireContext())

                }
                is GuardyTransactionResult.Error -> {
                    Log.d("RoutineActivatedFragment", "Error")
                    guardyAlertDialog.showErrorMessage("Error", "La rutina ${routine.name} no se pudo disparar.",requireContext())
                }
                else -> {}
            }
        }
    }

    fun goToViewAllRoutines(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_routine_activated_to_navigation_routines)
    }

    private fun goToHome(){
        val currentFragmentId = findNavController().currentDestination?.id
        Log.d("CurrentDestination", "Current fragment ID: $currentFragmentId")
        if (currentFragmentId == R.id.navigation_routine_activated) {
            Log.d("CurrentDestination", "Current fragment is RoutineActivatedFragment")
        } else {
            Log.d("CurrentDestination", "Current fragment is NOT RoutineActivatedFragment")
        }

        val action = RoutineActivatedFragmentDirections.actionNavigationRoutineActivatedToNavigationHome()
        findNavController().navigate(action)
    }

}