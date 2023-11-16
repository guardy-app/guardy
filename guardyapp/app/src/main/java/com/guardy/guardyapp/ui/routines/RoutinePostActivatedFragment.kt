package com.guardy.guardyapp.ui.routines

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.transition.MaterialSharedAxis
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentRoutinePostActivatedBinding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.active_routine.Alarm
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import com.guardy.guardyapp.ui.home.HomeFragmentDirections
import kotlinx.coroutines.launch

class RoutinePostActivatedFragment : Fragment() {
    private var _binding: FragmentRoutinePostActivatedBinding? = null
    private val binding get() = _binding!!
    lateinit var alarm: Alarm
    lateinit var routine: Routine
    private val navigationArgs: RoutinePostActivatedFragmentArgs by navArgs()
    private var guardyAlertDialog: GuardyAlertDialog = GuardyAlertDialog()

    private val routinesViewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }
    private val contactsViewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    private val serviceViewModel: ServiceViewModel by activityViewModels {
        ServiceViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.serviceDao()
        )
    }


    override fun onStart() {
        super.onStart()
        Log.d("RoutinePostActivatedFragment", "onStart")
        // Desactivar barra de navegación y boton de atras
        val ac = activity as MainActivity
        ac.dontShowBackIcon(false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enterTransition = MaterialSharedAxis(MaterialSharedAxis.X, true)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutinePostActivatedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val alarmId = navigationArgs.alarmId
        val routineId = navigationArgs.routineId

        routinesViewModel.getAlarmById(alarmId).asLiveData()
            .observe(this.viewLifecycleOwner) { selectedItem ->
                alarm = selectedItem
                serviceViewModel.initOnAlarm(alarm)
                if (alarm.isDeactivated()) {
                    val mainActivity = activity as MainActivity
                    mainActivity.stopFrontRunningService()
                    goToHome()
                }
            }

        binding.sharePicturesAnswer.setOnClickListener {
            onSharePicturesAnswerPressed()
        }


        serviceViewModel.alreadySentFiles.observe(viewLifecycleOwner) { files ->
            Log.d(TAG, "alreadySentFiles: $files")
            if (files == null || files.isEmpty()) {
                return@observe
            } else {
                binding.apply {
                    if (files.size == 1) {
                        sharePicturesAnswer.text = "1 foto resguardada (clic para ver)"
                    } else {
                        sharePicturesAnswer.text =
                            "${files.size} fotos resguardadas (clic para ver)"
                    }
                }
            }
        }

        routinesViewModel.getRoutineById(routineId).asLiveData()
            .observe(this.viewLifecycleOwner) { myRoutine ->
                if (myRoutine != null) {
                    routine = myRoutine
                    bind(routine)
                    if (!routine.shareLocationHistory) {
                        binding.shareLocationHistory.visibility = View.GONE
                    }
                    binding.apply {
                        binding.infoRoutinePostActivated.text =
                            "Tu alarma ${typeOfAlarm(routine)} se disparó correctamente, puede anular el envio de su información"
                    }

                    if (routine.sharesLivePictures) {
                        binding.apply {
                            binding.sharePictures.visibility = View.VISIBLE
                            binding.sharePicturesAnswer.visibility = View.VISIBLE
                            binding.sharePicturesAnswer.text = "Activado - 0 imagenes resguardadas"
                        }
                    } else {
                        binding.apply {
                            sharePicturesAnswer.visibility = View.GONE
                            sharePictures.visibility = View.GONE
                        }
                    }

                    // Esto lo hago tambien en este fragment por si se mato el servicio (apagando el celu) y cuando se prende de nuevo entra directamente aca
                    startShareLiveLocation(routine, alarmId)
                }
            }

        // if routine is initialized (lateinit) check location is active
        if (::routine.isInitialized && (routine.isLocationBased or routine.shareLocationHistory)) {
            checkLocationIsActive()
        }

        routinesViewModel.viewModelScope.launch {
            Log.d(TAG, "getSeenAlarms")
            val ls = routinesViewModel.getSeenAlarms(alarmId)
            val contacts = contactsViewModel.getContactsByIds(ls)
            Log.d(TAG, "ls: $ls")
            Log.d(TAG, "contacts: $contacts")

            if (ls.isNullOrEmpty() || contacts.isNullOrEmpty()) {
                binding.seeRoutineDataAnswer.text = "---"
            } else {
                val seenIt = contacts.filter { contact -> ls.contains(contact.id) }
                Log.d(TAG, "seenIt: $seenIt")
                binding.seeRoutineDataAnswer.text =
                    seenIt.joinToString(", ") { contact -> contact.mail }
            }


        }





        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routinePostActivatedFragment = this@RoutinePostActivatedFragment
        }


    }

    private fun checkLocationIsActive() {
        val locationManager =
            requireContext().getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val isGpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val isNetworkEnabled =
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        if (!isGpsEnabled && !isNetworkEnabled) {
            promptForLocationEnable()
        }
    }

    private fun onSharePicturesAnswerPressed() {
        requestPin {
            goToRoutineActivatedFilesFragment()
        }
    }

    private fun promptForLocationEnable() {
        AlertDialog.Builder(requireContext())
            .setMessage("El ajuste de ubicacion esta desactivado, por favor activarlo en ajustes.")
            .setPositiveButton("Ajustes") { _, _ ->
                startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun goToRoutineActivatedFilesFragment() {
        val action =
            RoutinePostActivatedFragmentDirections.actionNavigationRoutinePostActivatedToRoutineActivatedFilesFragment(
            )
        findNavController().navigate(action)
    }

    private fun typeOfAlarm(routine: Routine): String {
        return if (routine.isLocationBased) {
            "desvio ubicación"
        } else if (routine.isTimeBased) {
            "por hora"
        } else {
            "manual"
        }
    }

    private fun bind(routine: Routine) {
        binding.apply {
            routinePostActivated.text = routine.name
            designatedContactsAnswer.text =
                contactsViewModel.getContactsByIds(routine.designatedContacts)!!
                    .joinToString(", ") { contact -> contact.mail }
        }
    }

    private fun startShareLiveLocation(routine: Routine, alarmId: String) {
        Log.d(TAG, "startShareLiveLocation")
        if (routine.isLocationBased or routine.shareLocationHistory or routine.shareEvents) {

            if (routine.isLocationBased or routine.shareLocationHistory) {
                checkLocationIsActive()
            }

            Log.d(TAG, "Init Location on ActiveAlarm")
            val mainActivity =
                activity as MainActivity  //pasarmelo por argumentos flag para registro de llamadas. mandar string binario
            mainActivity.initializeFrontRunningService(alarmId)
        }
    }

    fun onDeactivationPressed() {
        requestPin {
            cancelRoutineActivated()
        }
    }

    private fun requestPin(function: () -> Unit) {

        val savedPIN = TokenManager.getPin()
        if (savedPIN == "") {
            function()
            return
        }

        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.dialog_request_pin, null)
        val pinRequest: EditText = view.findViewById(R.id.PinEditText)
        Log.d("RoutineActivatedFragment", "Peticion de pin para desactivar rutina")
        val alertDialog: AlertDialog = AlertDialog.Builder(context)
            .setTitle("Ingresá tu PIN")
            .setView(view)
            .setPositiveButton("Aceptar") { dialog, _ ->
                val enteredPin = pinRequest.text.toString().trim()

                if (enteredPin != savedPIN) {
                    Toast.makeText(
                        requireContext(),
                        "Pin incorrecto. Vuelva a intentarlo",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton

                } else {
                    dialog.dismiss()
                    function()
                }
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
        alertDialog.show()
    }


    private fun cancelRoutineActivated() {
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

    private fun goToHome() {
        val action =
            RoutinePostActivatedFragmentDirections.actionRoutinePostActivatedToNavigationHome()
        findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }


    private fun exitSession() {
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        val action = HomeFragmentDirections.actionNavigationHomeToNavigationLogin()
        findNavController().navigate(action)
    }

    companion object {
        const val TAG = "RoutinePostActivatedFragment"
    }
}