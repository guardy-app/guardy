package com.guardy.guardyapp.ui.routines

import android.app.TimePickerDialog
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
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.guardy.guardyapp.services.NotifyRoutineAboutToTriggerWorker
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentRoutineDetailBinding
import com.guardy.guardyapp.model.Alarm
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.services.TriggerTimedAlarmWorker
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import java.util.Calendar
import java.util.concurrent.TimeUnit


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

            if(routine.isTimeBased && routine.isLocationBased){
                alarmOptionsDetail.text = "Por hora y ubicación"
            } else if(routine.isTimeBased){
                alarmOptionsDetail.text = "Por hora"
            } else if(routine.isLocationBased){
                alarmOptionsDetail.text = "Por ubicación"
            } else{
                alarmOptionsDetail.text = "Manual"
            }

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
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun activateAlarmPressed() {
        Log.d("RoutineDetailFragment", "activateAlarm")

        if (routine.isTimeBased) {
            // TODO: UX. initially show time chosen in last alarm maybe?
            val c: Calendar = Calendar.getInstance()
            val hour: Int = (c.get(Calendar.HOUR_OF_DAY) + 1) % 24  // Add 1 and take modulo 24 to handle overflow
            val minute: Int = c.get(Calendar.MINUTE)

            val timePickerDialog = TimePickerDialog(
                requireContext(),
                { _, selectedHour, selectedMinute ->
                    // Do something with the time chosen by the user
                    Log.d("RoutineDetailFragment", "Selected Time: $selectedHour:$selectedMinute")

                    val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) // Hora actual en formato de 24 horas
                    val currentMinute = Calendar.getInstance().get(Calendar.MINUTE) // Minutos actuales

                    var minutesUntilActivation = (selectedHour - currentHour) * 60 + (selectedMinute - currentMinute)

                    // Check if the selected time is earlier than the current time
                    if (minutesUntilActivation < 0) {
                        // Adjust for the next day (24 hours * 60 minutes)
                        minutesUntilActivation += 24 * 60
                    }

                    activateAlarm(routine, minutesUntilActivation)
                },
                hour,
                minute,
                true // 24-hour time
            )

            timePickerDialog.setTitle("Selecciona la hora de disparo automatico")
            timePickerDialog.show()

        }
        else {
            activateAlarm(routine, 0)
        }

    }

    private fun scheduleWarningNotification(routine: Routine, alarm: Alarm, minutesUntilActivation: Int) {
        Log.d("RoutineDetailFragment", "scheduleJob NotifyRoutineAboutToTriggerWorker, minutesUntilActivation: $minutesUntilActivation, alarm: $alarm")

        val data = Data.Builder()
        data.putString("alarmId", alarm.alarmId)
        data.putString("routineId", alarm.routineId)
        data.putString("routineName", routine.name)

        val workRequest = OneTimeWorkRequestBuilder<NotifyRoutineAboutToTriggerWorker>()
            .setInputData(data.build())
            .setInitialDelay(minutesUntilActivation.toLong(), TimeUnit.MINUTES)
            .build()

        context?.let { WorkManager.getInstance(it).enqueue(workRequest) }

    }

    private fun scheduleTrigger(routine: Routine, alarm: Alarm, minutesUntilActivation: Int) {
        Log.d("RoutineDetailFragment", "scheduleJob TriggerTimedAlarmWorker, minutesUntilActivation: $minutesUntilActivation, alarm: $alarm")

        val data = Data.Builder()
        data.putString("alarmId", alarm.alarmId)
        data.putString("routineId", alarm.routineId)
        data.putString("routineName", routine.name)

        val workRequest = OneTimeWorkRequestBuilder<TriggerTimedAlarmWorker>()
            .setInputData(data.build())
            .setInitialDelay(minutesUntilActivation.toLong(), TimeUnit.MINUTES)
            .build()

        context?.let { WorkManager.getInstance(it).enqueue(workRequest) }

    }




    private fun activateAlarm(routine: Routine, minutesUntilActivation: Int){
        viewModel.activateAlarm(routine, minutesUntilActivation)
        viewModel.saveAlarmStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("RoutineDetailFragment", "Success")
                    guardyAlertDialog.showErrorMessage("Aviso", "Rutina ${routine.name} activada.",requireContext())

                    val alarm = result.data

                    if (minutesUntilActivation > 5) {
                        scheduleWarningNotification(routine, alarm, minutesUntilActivation - 5)
                    }

                    scheduleTrigger(routine, alarm, minutesUntilActivation)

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