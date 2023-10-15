package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentRoutineCreateBinding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import com.guardy.guardyapp.ui.contacts.recyclerView.ContactAdapterDropdown


class RoutineCreateFragment : Fragment() {
    private var _binding: FragmentRoutineCreateBinding? = null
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

    private var designatedContactsIds: List<String> = emptyList()

    // Mapa de contactos a seleccionar
    private var selectedStates = mutableMapOf<String,Boolean>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Inicializa la lista de contactos a seleccionar
        selectedStates.putAll(contactsViewModel.allContacts.value?.associate { it.mail to false } ?: emptyMap())
    }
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

        /**
         * Adaptador para el Spinner
         */
        // Inicializa la lista de contactos a seleccionar
        selectedStates.putAll(
            contactsViewModel.allContacts.value
                ?.associate { it.mail to (selectedStates[it.mail] ?: false) }
                ?: emptyMap()
        )

        // Crea un adaptador para el Spinner
        val adapter = ContactAdapterDropdown(requireContext(), { isChecked, contactMail ->
            // Maneja el cambio en la casilla de verificación si es necesario
            if (isChecked) {
                // Agrega el ID del contacto seleccionado a designatedContactsIds
                val contact = contactsViewModel.allContacts.value?.find { it.mail == contactMail }
                contact?.let {
                    designatedContactsIds = designatedContactsIds + it.id
                    selectedStates[contactMail] = true // Marcar el estado del contacto como verdadero
                }
            } else {
                // Remueve el ID del contacto deseleccionado de designatedContactsIds
                val contact = contactsViewModel.allContacts.value?.find { it.mail == contactMail }
                contact?.let {
                    designatedContactsIds = designatedContactsIds - it.id
                    selectedStates[contactMail] = false // Marcar el estado del contacto como falso
                }
            }
        }, binding.autoCompleteTextView) // Pasa el AutoCompleteTextView al adaptador

        // Establece el adaptador en el falso Spinner
        binding.autoCompleteTextView.setAdapter(adapter)

        adapter.setContacts(selectedStates)

        Log.d("RoutineCreateFrag","${selectedStates.keys}")
        Log.d("RoutineCreateFrag","$selectedStates")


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

        if (routineName != null) {
            if (routineName.isEmpty()){
                binding.routineName.error = "El nombre de la rutina no puede estar vacío"
                valid = false
            } else {
                // Borra el error si el campo no está vacío
                binding.routineName.error = null
            }
        }

        if (designatedContact.isEmpty()){
            binding.autoCompleteTextView.error = "Debe elegir por lo menos un contacto de confianza"
            valid = false
        } else {
            // Borra el error si se ha seleccionado al menos un contacto
            binding.autoCompleteTextView.error = null
        }

        return valid

    }

    fun saveRoutineButtonPressed(){


        if (validateFields() or TokenManager.getDebugMode()) {
            val routineName = binding.routineName.text
            val designatedContacts = designatedContactsIds

            val routine = Routine("", routineName.toString(), designatedContacts,  binding.alarmTypeTimed.isChecked, binding.alarmTypeUbication.isChecked )
            Log.d("CreateRoutineFragment", "New routine created: $routine")

            //createRoutine(routine)
            viewModel.savePartialRoutine(routine)
            if (binding.alarmTypeUbication.isChecked){
                val action = RoutineCreateFragmentDirections.actionNavigationRoutineCreateToRoutineCreateSelectSafeLocations()
                findNavController().navigate(action)

            }else{
                goToRoutineCreate2()
            }
        }
    }

    // Método para manejar el cambio de estado de los interruptores
    fun onSwitchCheckedChange(checked: Boolean) {
        if (checked) {
            // El interruptor se activó
            // Realiza la lógica correspondiente aquí
        } else {
            // El interruptor se desactivó
            // Realiza la lógica correspondiente aquí
        }
    }

    fun onInfoImageClicked(){
        guardyAlertDialog.showErrorMessage("Información", "Los disparadores para la alarma son inteligentes y se ejecutan dependiendo de las características de cada uno. \n\n" +
                "La alarma puede ser activada por horario definido o por ubicación: \n\n" +
                "- La alarma por horario definido se activará a la hora que elijas que se dispare. \n\n" +
                "- La alarma por ubicación se activará te desvias del recorrido o zona que podrás marcar mas tarde.",requireContext())
    }

    private fun goToAllRoutines(){
        val action = RoutineCreateFragmentDirections.actionNavigationRoutineCreateToNavigationRoutines()
        findNavController().navigate(action)
    }

    fun goToRoutineCreate2(){
        val action = RoutineCreateFragmentDirections.actionNavigationRoutineCreateToNavigationRoutineCreate2()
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
