package com.guardy.guardyapp.ui.routines

import android.animation.ObjectAnimator
import android.os.Bundle
import android.os.CountDownTimer
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentRoutineActivatedBinding
import com.guardy.guardyapp.model.Alarm
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.StateType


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
            val trascurredTimeInSeconds = trascurredTime / 1000
            val remainingTimeInSeconds = alarm.minutesUntilActivation * 60 - trascurredTimeInSeconds
            startCountdownTimer(remainingTimeInSeconds)

            if(alarm.stateType == StateType.ALARMED) {
                goToRoutinePostActivated()
            }
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineActivatedFragment = this@RoutineActivatedFragment
        }
        binding.myseek.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                if (progress > 95){
                    Toast.makeText(context, "Desactivando alarma", Toast.LENGTH_SHORT).show()
                    desactiveAlarm()
                }
            }

            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {

            }

            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {
                // return to initial position if not dragged enough, smooth animation
                if (seekBar?.progress!! < 95) {
                    val animation = ObjectAnimator.ofInt(seekBar, "progress", seekBar.progress, 0)
                    animation.duration = 300 // 0.3 second
                    animation.interpolator = DecelerateInterpolator()
                    animation.start()
                } else {
                    Toast.makeText(context, "Desactivando alarma2", Toast.LENGTH_SHORT).show()
                    desactiveAlarm()
                }
            }
        })
        /*Log.d("RoutinActivatedFragmet", "FLAG ${needHistoryLocation}")
        if (needHistoryLocation) {
            Log.d("RoutinActivatedFragmet", "FLAG ${needHistoryLocation}")*/
        val ac = activity as MainActivity
        if (activity is MainActivity) {
            Log.d("RoutinActivatedFragmet", "Init Location on ActiveAlarm")
            ac.initializeLocation(alarmId)
        }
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
                    goToRoutinePostActivated()
                    Log.d("RoutineActivatedFragment", "Go to routine post activated")
                    //goToHome()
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
    private fun goToRoutinePostActivated(){
        val currentFragmentId = findNavController().currentDestination?.id
        Log.d("CurrentDestination", "Current fragment ID: $currentFragmentId")
        if (currentFragmentId == R.id.navigation_routine_activated) {
            Log.d("CurrentDestination", "Current fragment is RoutineActivatedFragment")
        } else {
            Log.d("CurrentDestination", "Current fragment is NOT RoutineActivatedFragment")
        }
        val action = RoutineActivatedFragmentDirections.actionNavigationRoutineActivatedToRoutinePostActivated(alarm.alarmId)
        findNavController().navigate(action)
    }

}