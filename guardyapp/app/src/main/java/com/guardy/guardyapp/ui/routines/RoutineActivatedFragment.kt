package com.guardy.guardyapp.ui.routines

import android.animation.AnimatorInflater
import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.button.MaterialButton
import com.google.android.material.transition.MaterialSharedAxis
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentRoutineActivatedBinding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.active_routine.Alarm
import com.guardy.guardyapp.ui.home.HomeFragmentDirections


private const val TAG = "RoutineActivatedFragment"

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

    private val serviceViewModel: ServiceViewModel by activityViewModels {
        ServiceViewModelFactory(requireActivity().application)
    }


    private var countdownTimer: CountDownTimer? = null

    private var guardyAlertDialog: GuardyAlertDialog = GuardyAlertDialog()


    override fun onStart() {
        super.onStart()
        Log.d(TAG, "onStart")
        // Desactivar barra de navegación y boton de atras
        val ac = activity as MainActivity
        ac.dontShowBackIcon(false)

    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "onStop")
        serviceViewModel.unbindService(requireContext())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enterTransition = MaterialSharedAxis(MaterialSharedAxis.X, true)
        setHasOptionsMenu(true)
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.settings_menu, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                requestPin(2)
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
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

        Log.d(TAG, "routineId: $routineId")
        Log.d(TAG, "alarmId: $alarmId")

        routinesViewModel.getRoutineById(routineId).asLiveData()
            .observe(this.viewLifecycleOwner) { selectedItem ->
                if (selectedItem == null) {
                    Log.d(TAG, "selectedItem routine is null")
                    return@observe
                }
                routine = selectedItem
                bind(routine)
                if (!routine.isTimeBased) {
                    binding.isTimeBased.visibility = View.GONE
                    binding.countdownTimer.visibility = View.GONE
                }
                bindTypeOfAlarm(routine)
                bindShareLocationHistory(routine)

                startShareLiveLocation(routine, alarmId)
            }

        routinesViewModel.getAlarmById(alarmId).asLiveData()
            .observe(this.viewLifecycleOwner) { selectedItem ->
                if (selectedItem == null) {
                    Log.d(TAG, "selectedItem alarm is null")
                    return@observe
                }

                alarm = selectedItem

                val elapsedTime = System.currentTimeMillis() - alarm.creationTime
                Log.d(TAG, "elapsedTime: $elapsedTime")

                val elapsedTimeInSeconds = elapsedTime / 1000
                val remainingTimeInSeconds =
                    alarm.minutesUntilActivation * 60 - elapsedTimeInSeconds
                startCountdownTimer(remainingTimeInSeconds)
                Log.d(TAG, "alarm.stateType: ${alarm.stateType}")

                if (alarm.isTriggered()) {
                    goToRoutinePostActivated()
                }

                if (alarm.isDeactivated()) {
                    val mainActivity = activity as MainActivity
                    mainActivity.stopFrontRunningService()
                    goToHome()
                }

            }

        binding.sharePicturesAnswer.setOnClickListener() {
            val action =
                RoutineActivatedFragmentDirections.actionNavigationRoutineActivatedToRoutineActivatedFilesFragment(
                )
            findNavController().navigate(action)
        }


        serviceViewModel.alreadySentFiles.observe(viewLifecycleOwner) { files ->
            Log.d(TAG, "alreadySentFiles: $files")
            if (files == null || files.isEmpty()) {
                binding.apply {
                    sharePicturesAnswer.visibility = View.GONE
                    sharePictures.visibility = View.GONE

                    // set shareCurrentLocationAnswer to layout_marginBottom 10dp
                    // sharePicturesAnswer is gone, so we can use its layout_marginBottom
                    val params =
                        shareCurrentLocationAnswer.layoutParams as ViewGroup.MarginLayoutParams
                    params.setMargins(0, 0, 0, 10)
                    shareCurrentLocationAnswer.layoutParams = params
                }
                return@observe
            } else {
                binding.apply {
                    sharePicturesAnswer.visibility = View.VISIBLE
                    sharePictures.visibility = View.VISIBLE
                    sharePicturesAnswer.text = "${files.size} fotos almacenadas (clic para ver)"

                    // set shareCurrentLocationAnswer to layout_marginBottom 0dp
                    // sharePicturesAnswer is visible, so we can use its layout_marginBottom
                    val params =
                        shareCurrentLocationAnswer.layoutParams as ViewGroup.MarginLayoutParams
                    params.setMargins(0, 0, 0, 0)
                    shareCurrentLocationAnswer.layoutParams = params

                }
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
                            buttonTriggerAlarm.text =
                                "Manten $secondsLeft.$tenthsLeft segundos para disparar"
                            buttonTriggerAlarm.animate().scaleX(2f).scaleY(2f).setDuration(3000)
                                .start()
                        }

                        override fun onFinish() {
                            if (isButtonPressed) {  // Only trigger if the button is still being pressed after 3 seconds
                                buttonTriggerAlarm.animate().cancel()
                                buttonTriggerAlarm.text = "Manten 3 segundos para disparar"  // Reset the text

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
    }

    private fun startShareLiveLocation(routine: Routine, alarmId: String) {
        if (routine.isLocationBased or routine.shareLocationHistory or routine.shareEvents) {
            Log.d(TAG, "Init Location on ActiveAlarm")
            val mainActivity =
                activity as MainActivity  //pasarmelo por argumentos flag para registro de llamadas. mandar string binario
            mainActivity.initializeFrontRunningService(alarmId)
            serviceViewModel.bindService(requireContext())
        }
    }

    private fun bindShareLocationHistory(routine: Routine) {
        if (routine.shareLocationHistory) {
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
        if (routine.isLocationBased) {
            binding.apply {
                binding.typeAlarmAnswer.text = "Desvio ubicación"
            }
        } else if (routine.isTimeBased) {
            binding.apply {
                binding.typeAlarmAnswer.text = "Automática"
            }
        } else if (routine.isTimeBased && routine.isLocationBased) {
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

        countdownTimer =
            object : CountDownTimer((secondsToActivation * 1000), 1000) {  // Update every second
                override fun onTick(millisUntilFinished: Long) {
                    val seconds = (millisUntilFinished / 1000)
                    val hours = seconds / 3600
                    val minutes = (seconds % 3600) / 60
                    val remainingSeconds = seconds % 60

                    binding.countdownTimer.text =
                        formatCountdownTime(hours, minutes, remainingSeconds)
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

    private fun deactivateAlarm() {
        routinesViewModel.cancelAlarm(alarm)
        val spinner = binding.myLoadingSpinner
        routinesViewModel.saveAlarmStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    Toast.makeText(
                        requireContext(),
                        "Rutina ${routine.name} desactivada.",
                        Toast.LENGTH_SHORT
                    ).show()
                    // No need to do anything as the observer will take care of navigating to the next fragment
                }

                is GuardyTransactionResult.Error -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    Log.d(TAG, "Error")
                    guardyAlertDialog.showErrorMessage(
                        "Error",
                        "La rutina ${routine.name} no se pudo desactivar.",
                        requireContext()
                    )
                }

                is GuardyTransactionResult.Loading -> {
                    spinner.loadingSpinnerLayout.visibility = View.VISIBLE
                    spinner.loadingTextView.text = result.description
                }

                is GuardyTransactionResult.UserError -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    guardyAlertDialog.showErrorMessage(
                        "Error",
                        result.reason,
                        requireContext()
                    )
                }

            }
        }
    }

    fun requestPin(number: Int) {
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.dialog_request_pin, null)
        val pinRequest: EditText = view.findViewById(R.id.PinEditText)
        Log.d("RoutineActivatedFragment", "Peticion de pin para desactivar rutina")
        val alertDialog: AlertDialog = AlertDialog.Builder(context)
            .setTitle("Ingresá tu PIN")
            .setView(view)
            .setPositiveButton("Aceptar") { dialog, _ ->
                val enteredPin = pinRequest.text.toString().trim()
                val sharedPreferences =
                    requireContext().getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE)
                val savedPIN = sharedPreferences.getString("pin", "")

                if (enteredPin != savedPIN) {
                    Toast.makeText(
                        requireContext(),
                        "Pin incorrecto. Vuelva a intentarlo",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton

                } else if (number == 1) {
                    dialog.dismiss()
                    deactivateAlarm()
                } else if (number == 2) {
                    dialog.dismiss()
                    exitSession()
                }
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
        alertDialog?.show()
    }


    fun triggerAlarm() {

        routinesViewModel.triggerAlarm(alarm)

        val spinner = binding.myLoadingSpinner
        routinesViewModel.saveAlarmStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    Toast.makeText(
                        requireContext(),
                        "Rutina ${routine.name} disparada.",
                        Toast.LENGTH_SHORT
                    ).show()
                    // No need to do anything as the observer will take care of navigating to the next fragment
                }

                is GuardyTransactionResult.Error -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    Log.d(TAG, "Error")
                    guardyAlertDialog.showErrorMessage(
                        "Error",
                        "La rutina ${routine.name} no se pudo disparar.",
                        requireContext()
                    )
                }

                is GuardyTransactionResult.Loading -> {
                    spinner.loadingSpinnerLayout.visibility = View.VISIBLE
                    spinner.loadingTextView.text = result.description
                }

                is GuardyTransactionResult.UserError -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    guardyAlertDialog.showErrorMessage(
                        "Error",
                        result.reason,
                        requireContext()
                    )
                }

            }
        }
    }

    private fun goToHome() {
        Log.d(TAG, "Go to home")
        val action =
            RoutineActivatedFragmentDirections.actionNavigationRoutineActivatedToNavigationHome()
        findNavController().navigate(action)
    }

    private fun goToRoutinePostActivated() {
        Log.d(TAG, "Go to routine post activated")
        val action =
            RoutineActivatedFragmentDirections.actionNavigationRoutineActivatedToRoutinePostActivated(
                alarm.alarmId,
                routine.routineId
            )
        findNavController().navigate(action)
    }

    private fun exitSession() {
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        val action = HomeFragmentDirections.actionNavigationHomeToNavigationLogin()
        findNavController().navigate(action)
    }

}