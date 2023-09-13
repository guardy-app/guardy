package com.guardy.guardyapp.ui.routines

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
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.TriggerType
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

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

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
            /**
             * TODO -> HAY QUE MOSTRAR EL HORARIO NO LOS MINUTOS
             */
            timeToAlarm.text = routine.minutes.toString()
            infoToShareDetail.text = routine.textInformation
            designatedContactDetail.text =
                contactsViewModel.getContactsByIds(routine.designatedContacts)!!
                    .joinToString(", ") { contact -> contact.mail }

            if(!routine.isFavourite){
                val emptyHeartDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_empty)
                favoriteButton.setImageDrawable(emptyHeartDrawable)
            } else{
                val emptyHeartDrawable = ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_filled)
                favoriteButton.setImageDrawable(emptyHeartDrawable)
            }

            if(alarmOptionsDetail.text.toString() == TriggerType.SCHEDULED.toString()){
                binding.timeToAlarmTitle.visibility = View.VISIBLE
                binding.timeToAlarm.visibility = View.VISIBLE
            }

        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun activateAlarm() {
        Log.d("RoutineDetailFragment", "activateAlarm")

        viewModel.activateAlarm(routine)
        viewModel.saveAlarmStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("RoutineDetailFragment", "Success")
                    guardyAlertDialog.showErrorMessage("Aviso", "Rutina ${routine.name} activada.",requireContext())
                    goToActivatedRoutine(result.data.alarmId)

                }
                is GuardyTransactionResult.Error -> {
                    Log.d("RoutineDetailFragment", "Error")
                    guardyAlertDialog.showErrorMessage("Error", "La rutina ${routine.name} no se pudo activar.",requireContext())
                }
                is GuardyTransactionResult.UserError -> {
                    Log.d("RoutineDetailFragment", "UserError")
                    guardyAlertDialog.showErrorMessage("Error", result.reason,requireContext())

                }
                else -> {}
            }
        }

    }


    fun deleteRoutine(){
        Log.d("RoutineDetailFragment", "deleteRoutine")
        Log.d("RoutineDetailFragment", "$routine")

        val routineDeleted= viewModel.dropRoutine(routine)

        if(routineDeleted){
            goToAllRoutines()
            guardyAlertDialog.showErrorMessage("Aviso","La rutina fue eliminada.",requireContext())

        } else
            guardyAlertDialog.showErrorMessage("Aviso","La rutina no se pudo eliminar.",requireContext())


    }

    private fun goToAllRoutines(){
        val action = RoutineDetailFragmentDirections.actionNavigationRoutineDetailsToNavigationRoutines()
        findNavController().navigate(action)
    }

    private fun goToActivatedRoutine(alarm_id: String){
        val action = RoutineDetailFragmentDirections.actionNavigationRoutineDetailToNavigationRoutineActivated(routine.routineId, alarm_id)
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
                guardyAlertDialog.showErrorMessage("Aviso","Puedes tener solo 6 rutinas favoritas como máximo.",requireContext())

            }
        } else {
            val emptyHeartDrawable =
                ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_empty)
            binding.apply { favoriteButton.setImageDrawable(emptyHeartDrawable) }
            viewModel.removeFromFavorites(routine)
        }
    }

}