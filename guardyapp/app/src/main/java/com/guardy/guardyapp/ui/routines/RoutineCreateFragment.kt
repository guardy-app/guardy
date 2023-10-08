package com.guardy.guardyapp.ui.routines

import android.media.session.MediaSession.Token
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ProgressBar
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentRoutineCreateBinding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import com.guardy.guardyapp.ui.contacts.recyclerView.ContactAdapter
import com.guardy.guardyapp.ui.contacts.recyclerView.ContactAdapter2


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

    private var designatedContactsIds : List<String> = emptyList()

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

        setupAutoCompleteTextView()
        setupObservers()

        // Restaurar los contactos seleccionados si hay datos guardados en el Bundle
        savedInstanceState?.let { savedState ->
            designatedContactsIds =
                savedState.getStringArrayList(KEY_SELECTED_CONTACTS) ?: emptyList()
        }

        // Actualiza el texto en el campo de texto cuando se carga la vista
        updateSelectedContactsText()

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineCreateFragment = this@RoutineCreateFragment
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        // Guardar los IDs de los contactos seleccionados en el Bundle
        outState.putStringArrayList(KEY_SELECTED_CONTACTS, ArrayList(designatedContactsIds))
        super.onSaveInstanceState(outState)
    }

    private fun setupAutoCompleteTextView() {
        val adapter = ContactAdapter2(requireContext()) { isChecked, contactMail ->
            handleContactSelection(isChecked, contactMail)
        }
        binding.autoCompleteTextView.setAdapter(adapter)

        val contactList = contactsViewModel.allContacts.value?.map { contact -> contact.mail }
        adapter.setContacts(contactList ?: emptyList())
    }

    private fun updateSelectedContactsText() {
        val selectedContactNames = designatedContactsIds
            .mapNotNull { contactId ->
                contactsViewModel.allContacts.value?.find { it.id == contactId }?.name
            }
        val selectedContactsText = selectedContactNames.joinToString(", ")
        binding.selectedContactsTextView.setText(selectedContactsText)
        binding.selectedContactsTextView.visibility = if (selectedContactsText.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun handleContactSelection(isChecked: Boolean, contactMail: String) {
        val contact = contactsViewModel.allContacts.value?.find { it.mail == contactMail }
        contact?.let {
            if (isChecked) {
                designatedContactsIds = designatedContactsIds + it.id
            } else {
                designatedContactsIds = designatedContactsIds - it.id
            }
            // Actualiza el texto en el campo de texto cuando se selecciona/deselecciona un contacto
            updateSelectedContactsText()
        }
    }

    private fun setupObservers() {
        // Aquí puedes configurar observadores para otros componentes si es necesario
        // Por ejemplo, para observar cambios en designatedContactsIds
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

    companion object {
        private const val KEY_SELECTED_CONTACTS = "selected_contacts"
    }

}
