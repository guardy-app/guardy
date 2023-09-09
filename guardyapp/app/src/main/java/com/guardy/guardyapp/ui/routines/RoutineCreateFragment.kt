package com.guardy.guardyapp.ui.routines

import android.R
import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ProgressBar
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentRoutineCreateBinding
import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.TriggerType
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import com.guardy.guardyapp.ui.contacts.recyclerView.ContactAdapter
import java.util.Calendar
import kotlin.math.min


class RoutineCreateFragment : Fragment() {
    private var _binding: FragmentRoutineCreateBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!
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

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

    private var designatedContactsIds : List<String> = mutableListOf()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentRoutineCreateBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        /*
        contactsViewModel.allContacts.observe(viewLifecycleOwner) { contacts ->
                val listaDeContactos = contacts.map { contact -> contact.mail }

                Log.d("RoutineCreateFragment","$listaDeContactos")

                // ArrayAdapter con la lista de mails de los contactos
                val adapter = ArrayAdapter(requireContext(), R.layout.simple_spinner_item, listaDeContactos)

                // Establecer el diseño de la lista desplegable
                adapter.setDropDownViewResource(R.layout.simple_spinner_dropdown_item)

                // Vincular el adaptador al Spinner
                binding.designatedContact.adapter = adapter
        }

        */

        val adapter = ContactAdapter(1) { _ ->
            // Aquí puedes manejar la acción cuando se hace clic en un elemento
            // Por ejemplo, puedes mostrar información sobre el contacto o realizar otras acciones.
        }

        binding.designatedContactRecyclerView.layoutManager = LinearLayoutManager(this.context)
        binding.designatedContactRecyclerView.adapter = adapter

        contactsViewModel.allContacts.observe(this.viewLifecycleOwner) { contacts ->
            contacts.let {
                adapter.submitList(it)
            }
        }

        adapter.selectedContacts.observe(this.viewLifecycleOwner){contacts ->
            contacts.let {
                designatedContactsIds = adapter.selectedContacts.value!!.map { contact -> contact.id  }
            }

        }

        Log.d("boca1","$designatedContactsIds")

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineCreateFragment = this@RoutineCreateFragment
        }
    }

    private fun validateFields(): Boolean{
        // Validate fields here, if fields are empty show error message to the user
        val routineName = binding.routineName.text
        val designatedContact = designatedContactsIds
        var valid = true
        if (routineName.isEmpty()){
            binding.routineName.error = "El nombre de la rutina no puede estar vacío"
            valid = false
        }
        if (designatedContact.isEmpty()){
            //binding.designatedContact.error = "El contacto designado no puede estar vacío"
            valid = false
        }
        return valid

    }

    fun showTimePicker(show:Boolean){
        if (show){
            binding.timePicker.visibility = View.VISIBLE
            binding.timeToShoot.visibility = View.VISIBLE
        } else {
            binding.timePicker.visibility = View.GONE
            binding.timeToShoot.visibility = View.GONE
        }

    }

    fun saveRoutineButtonPressed(){
        if (validateFields()) {
            val routineName = binding.routineName.text
            val designatedContacts = designatedContactsIds
            // val designatedContact = contactsViewModel.getContactByEmail(binding.designatedContact.selectedItem.toString())?.id
            val alarm: TriggerType = when (binding.alarmOptions.checkedRadioButtonId) {
                binding.alarmTypeAutomatic.id -> TriggerType.SCHEDULED
                else -> TriggerType.MANUAL
            }
            val textShared = binding.infoToShare.text
            var minutes = 0

            if(alarm == TriggerType.SCHEDULED){
                val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) // Hora actual en formato de 24 horas
                val currentMinute = Calendar.getInstance().get(Calendar.MINUTE) // Minutos actuales

                val selectedHour = binding.timePicker.hour
                val selectedMinute = binding.timePicker.minute

                Log.d("boca","$selectedHour $selectedMinute")

                minutes = (selectedHour - currentHour) * 60 + (selectedMinute - currentMinute)

                // Si el resultado es negativo, significa que la hora seleccionada es anterior a la hora actual,
                // por lo que agregamos 24 horas en minutos (1440) para obtener el tiempo hasta la próxima alarma.
                if (minutes < 0) {
                    minutes += 1440 // 24 horas en minutos
                }

                // Ahora 'minutesUntilAlarm' contiene los minutos hasta la hora programada de la alarma,
                // incluso si la hora seleccionada es anterior a la hora actual.
            }



            val routine = Routine("", routineName.toString(), designatedContacts, alarm, textShared.toString(), minutes,false)
            Log.d("CreateRoutineFragment", "New routine created: $routine")

            createRoutine(routine)
        }
    }

    private fun createRoutine(routine: Routine) {
        viewModel.saveRoutine(routine)

        viewModel.saveRoutineStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Loading -> {
                    binding.loadingSpinner.visibility = ProgressBar.VISIBLE
                    Log.d("CreateRoutineFragment", "Loading...")
                }
                is GuardyTransactionResult.Success -> {
                    binding.loadingSpinner.visibility = ProgressBar.GONE
                    goToAllRoutines()
                    guardyAlertDialog.showErrorMessage("Aviso", "Rutina ${routine.name} creada.",requireContext())

                }
                is GuardyTransactionResult.Error -> {
                    binding.loadingSpinner.visibility = ProgressBar.GONE
                    Log.d("CreateRoutineFragment", "Error creating routine: ${result.exception.message}")
                    guardyAlertDialog.showErrorMessage("Error", "La rutina no se pudo crear.",requireContext())

                }
                is GuardyTransactionResult.UserError -> TODO()
            }
        }
    }



    private fun goToAllRoutines(){
        val action = RoutineCreateFragmentDirections.actionNavigationRoutineCreateToNavigationRoutines()
        findNavController().navigate(action)
    }
    fun cancelButtonPressed(){
        // navigate to routines fragment
        val action =
            RoutineCreateFragmentDirections.actionNavigationRoutineCreateToNavigationRoutines()
        findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}