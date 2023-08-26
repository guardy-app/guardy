package com.guardy.guardyapp.ui.routines

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentRoutineActivatedBinding
import com.guardy.guardyapp.model.Alarm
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
            } else {
                goToViewAllRoutines()
            }
        }

        routinesViewModel.getAlarmById(alarmId).asLiveData().observe(this.viewLifecycleOwner) { selectedItem ->
            alarm = selectedItem
            if (alarm.stateType != StateType.ACTIVE){
                // Esto en teoria no deberia ocurrir nunca
                Log.d("RoutineActivatedFragment", "Alarma no activa")
                goToHome()
                showErrorMessage("Error","Ha ocurrido un error.")
            }
        }



        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineActivatedFragment = this@RoutineActivatedFragment
        }
    }

    private fun bind(routine: Routine) {
        binding.apply {
            buttonActiveRoutine.text = routine.name
        }
    }



    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun desactiveAlarm(){

        routinesViewModel.deactivateAlarm(alarm)

        routinesViewModel.saveAlarmStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("RoutineActivatedFragment", "Success")
                    goToHome()
                    showErrorMessage("Aviso", "Rutina ${routine.name} desactivada.")
                }
                is GuardyTransactionResult.Error -> {
                    Log.d("RoutineActivatedFragment", "Error")
                    showErrorMessage("Error", "La rutina ${routine.name} no se pudo desactivar.")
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
                    showErrorMessage("Aviso", "Rutina ${routine.name} disparada.")
                }
                is GuardyTransactionResult.Error -> {
                    Log.d("RoutineActivatedFragment", "Error")
                    showErrorMessage("Error", "La rutina ${routine.name} no se pudo disparar.")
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
        val action = RoutineActivatedFragmentDirections.actionNavigationRoutineActivatedToNavigationHome()
        findNavController().navigate(action)
    }

    private fun showErrorMessage(title : String, errorMessage: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(errorMessage)
            .setPositiveButton("Aceptar", null)
            .show()
    }

}