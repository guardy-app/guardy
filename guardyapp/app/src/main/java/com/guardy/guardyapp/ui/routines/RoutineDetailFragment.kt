package com.guardy.guardyapp.ui.routines

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentRoutineDetailBinding
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory

class RoutineDetailFragment : Fragment() {

    lateinit var routine: Routine
    private val navigationArgs: RoutineDetailFragmentArgs by navArgs()

    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }

    private val contactsViewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    private var _binding: FragmentRoutineDetailBinding? = null
    private val binding get() = _binding!!


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutineDetailBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val id = navigationArgs.routineId

        viewModel.getRoutineById(id).asLiveData().observe(this.viewLifecycleOwner) { selectedItem ->
            if (selectedItem != null) {
                routine = selectedItem
                bind(routine)
            } else {
                goToAllRoutines()
            }
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineDetailFragment = this@RoutineDetailFragment
        }
    }


    private fun bind(routine: Routine) {
        binding.apply {
            routineNameDetail.text = routine.name
            routineTitle.text = routine.name
            alarmOptionsDetail.text = routine.triggerType.toString()
            infoToShareDetail.text = routine.textInformation
            designatedContactDetail.text = contactsViewModel.getContactById(routine.designatedContact)?.mail

            if(!routine.isFavourite){
                val emptyHeartDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_empty)
                favoriteButton.setImageDrawable(emptyHeartDrawable)
            } else{
                val emptyHeartDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_filled)
                favoriteButton.setImageDrawable(emptyHeartDrawable)
            }

        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun activateAlarmOld() {
        Log.d("RoutineDetailFragment", "activateAlarm")

        // Check if there are any active alarms
        // TODO: aca tengo un problema,
        //   yo estoy observando activealarms
        //   si no hay ninguna entonces puedo activar sin problemas
        //   pero al activarlo se vuelve a actualizar activateAlarm y el observer se vuelve a ejecutar
        //   entonces cuando activo primero printea "Rutina ${routine.name} activada" y despues "Ya hay una rutina activada"
        viewModel.hasActiveAlarms().asLiveData().observe(viewLifecycleOwner) { hasActive ->
            if (!hasActive) {
                // No active alarms, proceed to activate
                viewModel.activateAlarm(routine)
                viewModel.saveAlarmStatus.observe(viewLifecycleOwner) { result ->
                    when (result) {
                        is GuardyTransactionResult.Success -> {
                            Log.d("RoutineDetailFragment", "Success")
                            showErrorMessage("Aviso", "Rutina ${routine.name} activada.")
                        }
                        is GuardyTransactionResult.Error -> {
                            Log.d("RoutineDetailFragment", "Error")
                            showErrorMessage("Error", "La rutina ${routine.name} no se pudo activar.")
                        }
                        else -> {}
                    }
                }
            } else {
                // There is an active alarm, show an error message
                showErrorMessage("Error", "Ya hay una rutina activada.")
            }
        }
    }

    fun activateAlarm() {
        Log.d("RoutineDetailFragment", "activateAlarm")

        viewModel.activateAlarm(routine)
        viewModel.saveAlarmStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("RoutineDetailFragment", "Success")
                    showErrorMessage("Aviso", "Rutina ${routine.name} activada.")
                }
                is GuardyTransactionResult.Error -> {
                    Log.d("RoutineDetailFragment", "Error")
                    showErrorMessage("Error", "La rutina ${routine.name} no se pudo activar.")
                }
                is GuardyTransactionResult.UserError -> {
                    Log.d("RoutineDetailFragment", "UserError")
                    showErrorMessage("Error", result.reason)
                }
                else -> {}
            }
        }

    }


    fun deleteRoutine(){
        Log.d("RoutineDetailFragment", "deleteRoutine")

        val routineDeleted= viewModel.dropRoutine(routine)

        if(routineDeleted){
            goToAllRoutines()
            showErrorMessage("Aviso","La rutina fue eliminada.")
        } else
            showErrorMessage("Aviso","La rutina no se pudo eliminar.")

    }

    private fun goToAllRoutines(){
        val action = RoutineDetailFragmentDirections.actionNavigationRoutineDetailsToNavigationRoutines()
        findNavController().navigate(action)
    }
    fun favouriteRoutine() {

        if (!routine.isFavourite) {
            if(viewModel.allFavouritesRoutines.value?.size!! < 6) {
                val emptyHeartDrawable =
                    ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_filled)
                binding.apply { favoriteButton.setImageDrawable(emptyHeartDrawable) }
                viewModel.addToFavorites(routine)}
            else {
                showErrorMessage("Aviso","Puedes tener solo 6 rutinas favoritas como máximo.")
            }
        } else {
            val emptyHeartDrawable =
                ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_empty)
            binding.apply { favoriteButton.setImageDrawable(emptyHeartDrawable) }
            viewModel.removeFromFavorites(routine)
        }
    }

    private fun showErrorMessage(title : String, errorMessage: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(errorMessage)
            .setPositiveButton("Aceptar", null)
            .show()
    }

}