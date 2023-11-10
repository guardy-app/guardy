package com.guardy.guardyapp.ui.routines

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentRoutineCreateBinding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import com.guardy.guardyapp.ui.contacts.recyclerView.ContactAdapterDropdown

private const val SHARE_UBICATION_REQUEST_CODE = 12345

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

        binding.alarmTypeUbication.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                shareUbication()
            }
        }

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
            binding.autoCompleteTextView.error = "Tenés que elegir por lo menos un contacto de confianza"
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
                viewModel.toggleStateIsLocationBased.value = true
            }else{
                goToRoutineCreate2()
                viewModel.toggleStateIsLocationBased.value = false
            }
        }
    }

    fun shareUbication(){
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        val granted = PackageManager.PERMISSION_GRANTED

        val permissionNotGranted = permissions.any {
            ContextCompat.checkSelfPermission(requireContext(), it) != granted
        }

        if (permissionNotGranted) {
            if (shouldShowRequestPermissionRationale(permissions)) {
                binding.alarmTypeUbication.isChecked = false
                showPermissionExplanationDialog(permissions, SHARE_UBICATION_REQUEST_CODE, "Necesitamos acceder a tu ubicacion para poder activar tus alarmas si te desvias del recorrido marcado.")
            } else {
                binding.alarmTypeUbication.isChecked = false
                requestPermissions(permissions, SHARE_UBICATION_REQUEST_CODE)
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            SHARE_UBICATION_REQUEST_CODE -> {
                if (!(grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED })) {
                    binding.alarmTypeUbication.isChecked = false
                    showPermissionDeniedDialog()
                }
            }
        }
    }

    private fun shouldShowRequestPermissionRationale(permissions: Array<String>): Boolean {
        return permissions.any { shouldShowRequestPermissionRationale(it) }
    }

    private fun showPermissionExplanationDialog(permissions: Array<String>, requestCode: Int, message : String) {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Necesitamos permisos")
            .setMessage(message)
            .setPositiveButton("Solicitar Permisos") { _, _ ->
                requestPermissions(
                    permissions,
                    requestCode
                )
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun showPermissionDeniedDialog() {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Permisos Denegados")
            .setMessage("No se otorgaron los permisos necesarios.")
            .setPositiveButton("Abrir Configuración") { _, _ ->
                val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                intent.data = Uri.parse("package:" + requireContext().packageName)
                startActivity(intent)
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    fun onInfoImageClicked(){
        guardyAlertDialog.showErrorMessage(
            "Información sobre los disparadores de alarma:",
            "Los disparadores de la alarma son inteligentes y se ejecutan según las características específicas de cada uno.\n\n" +
                    "Puedes configurar la alarma para que se active en función del horario o la ubicación:\n\n" +
                    "- Alarma por horario definido: Se activará en el momento específico que hayas establecido.\n\n" +
                    "- Alarma por ubicación: Se activará si te sales del recorrido o la zona que has definido. Si te encuentras sin conexión a internet, la alerta no se activará ante un desvío. Te recomendamos activarla junto con el disparador automático para evitar posibles interrupciones en caso de pérdida de conexión.",
            requireContext()
        )
    }


    fun goToRoutineCreate2(){
        val action = RoutineCreateFragmentDirections.actionNavigationRoutineCreateToNavigationRoutineCreate2()
        findNavController().navigate(action)
    }

    fun cancelButtonPressed(){
        // navigate to routines fragment
        val action =
            RoutineCreateFragmentDirections.actionNavigationRoutineCreateToNavigationHome()
        findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}
