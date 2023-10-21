package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentRoutinePostActivatedBinding
import com.guardy.guardyapp.model.Alarm
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory

class RoutinePostActivatedFragment : Fragment() {
    private var _binding: FragmentRoutinePostActivatedBinding? = null
    private val binding get() = _binding!!
    lateinit var alarm: Alarm
    lateinit var routine: Routine
    private val navigationArgs: RoutinePostActivatedFragmentArgs by navArgs()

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

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

    override fun onStart() {
        super.onStart()
        Log.d("RoutinePostActivatedFragment", "onStart")
        // Desactivar barra de navegación y boton de atras
        val ac = activity as MainActivity
        ac.showNavigationOptions(false)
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

        routinesViewModel.getAlarmById(alarmId).asLiveData().observe(this.viewLifecycleOwner) { selectedItem ->
            alarm = selectedItem
            if (!alarm.isTriggered()){
                goToHome()
            }
        }
        routinesViewModel.getRoutineById(routineId).asLiveData().observe(this.viewLifecycleOwner) { selectedItem ->
            if (selectedItem != null) {
                routine = selectedItem
                bind(routine)
                if (!routine.shareLocationHistory){
                    binding.shareLocationHistory.visibility = View.GONE
                }
                binding.apply {
                    binding.infoRoutinePostActivated.text = "Su alarma " + "${typeOfAlarm(routine)}" + " se disparó correctamente, puede anular el envio de su información"
                }
            }
        }
        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routinePostActivatedFragment = this@RoutinePostActivatedFragment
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

    private fun typeOfAlarm(routine: Routine): String {
        return if (routine.isLocationBased) {
            "desvio ubicación"
        } else if(routine.isTimeBased){
            "automática"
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

    fun cancelRoutineActivated(){
        routinesViewModel.cancelAlarm(alarm)
    }

    fun goToHome(){
        val action = RoutinePostActivatedFragmentDirections.actionRoutinePostActivatedToNavigationHome()
        findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {

    }
}