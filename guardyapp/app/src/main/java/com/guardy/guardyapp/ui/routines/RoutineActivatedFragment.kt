package com.guardy.guardyapp.ui.routines

import android.animation.AnimatorInflater
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.button.MaterialButton
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentRoutineActivatedBinding
import com.guardy.guardyapp.model.Alarm
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine


class RoutineActivatedFragment : Fragment() {

    lateinit var routine: Routine
    lateinit var alarm: Alarm
    private val navigationArgs: RoutineActivatedFragmentArgs by navArgs()

    private var ac: MainActivity? = null

    private var _binding: FragmentRoutineActivatedBinding? = null
    private val binding get() = _binding!!

    private val routinesViewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }
    private var countdownTimer: CountDownTimer? = null

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

    override fun onStart() {
        super.onStart()
        Log.d("RoutineActivatedFragment", "onStart")
        // Desactivar barra de navegación y boton de atras
        val ac = activity as MainActivity
        ac.showNavigationOptions(false)
    }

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
                startShareLiveLocation(routine, alarmId)
                bind(routine)
                if (!routine.isTimeBased){
                    binding.isTimeBased.visibility = View.GONE
                    binding.countdownTimer.visibility = View.GONE
                }
                bindTypeOfAlarm(routine)
                bindShareLocationHistory(routine)
            }
        }


        routinesViewModel.getAlarmById(alarmId).asLiveData().observe(this.viewLifecycleOwner) { selectedItem ->
            alarm = selectedItem

            val trascurredTime = System.currentTimeMillis() - alarm.creationTime
            Log.d("RoutineActivatedFragment", "trascurredTime: $trascurredTime")
            val trascurredTimeInSeconds = trascurredTime / 1000
            val remainingTimeInSeconds = alarm.minutesUntilActivation * 60 - trascurredTimeInSeconds
            startCountdownTimer(remainingTimeInSeconds)
            Log.d("RoutineActivatedFragment", "alarm.stateType: $alarm.stateType")

            if(alarm.isTriggered()) {
                goToRoutinePostActivated()
            }
        }
        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineActivatedFragment = this@RoutineActivatedFragment
        }



        val buttonTriggerAlarm: MaterialButton = view.findViewById(R.id.button_trigger_alarm)
        Handler(Looper.getMainLooper())
        AnimatorInflater.loadAnimator(context, R.animator.scale_up)
        var countdownTimer: CountDownTimer? = null
        var isButtonPressed: Boolean   // This flag checks if the button is currently being pressed

        buttonTriggerAlarm.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    isButtonPressed = true

                    countdownTimer = object : CountDownTimer(3000, 100) {
                        override fun onTick(millisUntilFinished: Long) {
                            val secondsLeft = millisUntilFinished / 1000
                            val tenthsLeft = (millisUntilFinished % 1000) / 100
                            buttonTriggerAlarm.text = "Manten $secondsLeft.$tenthsLeft segundos para disparar"
                            buttonTriggerAlarm.animate().scaleX(2f).scaleY(2f).setDuration(3000).start()
                        }

                        override fun onFinish() {
                            if (isButtonPressed) {  // Only trigger if the button is still being pressed after 3 seconds
                                triggerAlarm()
                            }
                        }
                    }.start()

                    return@setOnTouchListener true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isButtonPressed = false
                    countdownTimer?.cancel()
                    buttonTriggerAlarm.animate().scaleX(1f).scaleY(1f).setDuration(300).start()
                    buttonTriggerAlarm.text = "Manten 3 segundos para disparar"  // Reset the text

                    return@setOnTouchListener true
                }
            }
            v.performClick()
            false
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

    private fun startShareLiveLocation(routine: Routine, alarmId: String){
        if (routine.isLocationBased or routine.shareLocationHistory){
            ac = activity as MainActivity  //pasarmelo por argumentos flag para registro de llamadas. mandar string binario
            if (activity is MainActivity) {
                Log.d("RoutinActivatedFragmet", "Init Location on ActiveAlarm")
                ac!!.initializeLocation(alarmId)
            }
        }
    }

    private fun bindShareLocationHistory(routine : Routine) {
        if(routine.shareLocationHistory){
            binding.apply {
                shareCurrentLocationAnswer.text = "Activado"
            }
        } else {
            binding.apply {
                shareCurrentLocationAnswer.text = "Desactivado"
            }
        }
    }

    private fun bindTypeOfAlarm(routine: Routine) {
        if(routine.isLocationBased) {
            binding.apply {
                binding.typeAlarmAnswer.text = "Desvio ubicación"
            }
        } else if(routine.isTimeBased){
            binding.apply {
                binding.typeAlarmAnswer.text = "Automática"
            }
        } else if(routine.isTimeBased && routine.isLocationBased) {
            binding.apply {
                binding.typeAlarmAnswer.text = "Automática - Desvio ubicación"
            }
        } else {
            binding.apply {
                binding.typeAlarmAnswer.text = "Manual"
            }
        }
    }

    private fun startCountdownTimer(secondsToActivation: Long) {
        countdownTimer?.cancel()  // Cancel any existing timers

        countdownTimer = object : CountDownTimer((secondsToActivation * 1000), 1000) {  // Update every second
            override fun onTick(millisUntilFinished: Long) {
                val seconds = (millisUntilFinished / 1000)
                val hours = seconds / 3600
                val minutes = (seconds % 3600) / 60
                val remainingSeconds = seconds % 60
                
                binding.countdownTimer.text = formatCountdownTime(hours,minutes,remainingSeconds)
            }
            override fun onFinish() {
                binding.countdownTimer.text = "00:00"
                // Do something when the timer finishes
            }
        }.start()
    }
    fun formatCountdownTime(hours: Long, minutes: Long, seconds: Long): String {
        val formattedTime = StringBuilder()

        if (hours > 0) {
            formattedTime.append("$hours ${if (hours == 1L) "hora" else "horas"}")
        }
        if (minutes > 0) {
            if (formattedTime.isNotEmpty()) {
                if (seconds == 0L) {
                    formattedTime.append(" y ")
                } else {
                    formattedTime.append(", ")
                }
            }
            formattedTime.append("$minutes ${if (minutes == 1L) "minuto" else "minutos"}")
        }
        if (seconds > 0) {
            if (formattedTime.isNotEmpty()) {
                formattedTime.append(" y ")
            }
            formattedTime.append("$seconds ${if (seconds == 1L) "segundo" else "segundos"}")
        }

        return formattedTime.toString()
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

    fun deactivedAlarm(){
        //ac?.stopLocationUpdates()
        //LocationService.ACTION_STOP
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

    fun triggerAlarm(){

        routinesViewModel.triggerAlarm(alarm)

        routinesViewModel.saveAlarmStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("RoutineActivatedFragment", "Success")
                    Log.d("RoutineActivatedFragment", "Go to routine post activated")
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
    private fun goToRoutinePostActivated(){
        val currentFragmentId = findNavController().currentDestination?.id
        Log.d("CurrentDestination", "Current fragment ID: $currentFragmentId")
        if (currentFragmentId == R.id.navigation_routine_activated) {
            Log.d("CurrentDestination", "Current fragment is RoutineActivatedFragment")
        } else {
            Log.d("CurrentDestination", "Current fragment is NOT RoutineActivatedFragment")
        }
        val action = RoutineActivatedFragmentDirections.actionNavigationRoutineActivatedToRoutinePostActivated(alarm.alarmId, routine.routineId)
        findNavController().navigate(action)
    }

}