package com.guardy.guardyapp.ui.signup

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.datepicker.MaterialDatePicker
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentSignupBinding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.ui.passwordAndDoubleFactor.ARG_IS_FROM_FORBBIDEN_PASSWORD_LAYOUT
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class SignupFragment : Fragment() {

    private var _binding: FragmentSignupBinding? = null
    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    private val viewModel: SignUpViewModel by viewModels()

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requireActivity().window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSignupBinding.inflate(inflater, container, false)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.signUpResult.observe(viewLifecycleOwner) { signUpResult ->
            when (signUpResult) {
                is SignUpResult.Success -> {
                    // El registro fue exitoso
                    // Realiza las acciones necesarias, como mostrar un mensaje de éxito o navegar a la siguiente pantalla
                    //goToLogin()
                    goToEnterCode()
                    guardyAlertDialog.showErrorMessage("Aviso","Registro exitoso",requireContext())
                }

                is SignUpResult.Error -> {
                    // El registro falló
                    guardyAlertDialog.showErrorMessage("Error",signUpResult.message,requireContext())
                }

                else -> {}
            }
        }

        val ac = activity as MainActivity
        ac.showNavigationOptions(false)

        // Agregar un callback para interceptar el evento de retroceso
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goToLogin()
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)

        hideMenu()

        /**
         * Start Datepicker
         */
        // Accede al TextInputEditText directamente desde 'binding'
        val datePickerEditText = binding.datePickerFechaNacimiento

        // Crea una instancia del selector de fecha
        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Selecciona una fecha")
            .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
            .build()

        // Declara isoFormat con el formato deseado
        val isoFormat = SimpleDateFormat("yyyy-MM-dd")

        datePicker.addOnPositiveButtonClickListener { selectedDate ->
            // Formatea la fecha seleccionada en el formato deseado (yyyy-MM-dd)
            val formattedDate = isoFormat.format(Date(selectedDate))
            // Actualiza el texto en el campo de entrada con la fecha formateada
            datePickerEditText.setText(formattedDate)
        }

        // Asigna un OnClickListener al TextInputLayout para mostrar el selector de fecha
        datePickerEditText.setOnClickListener {
            datePicker.show(parentFragmentManager, "DatePicker")
        }
        /**
         * Fin Datepicker
         */

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            signUpViewModel = viewModel
            signUpFragment = this@SignupFragment
        }

    }

    override fun onStart() {
        super.onStart()
        Log.d("SignUpFragment", "onStart")
        // Desactivar barra de navegación y boton de atras
        val ac = activity as MainActivity
        ac.showNavigationOptions(false)
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun goToLogin() {
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_signup_to_navigation_login)
    }

    private fun goToEnterCode(){
        /**
         * TODO no se si esta bien cambiar una variable global desde aca mmmm
         */
        ARG_IS_FROM_FORBBIDEN_PASSWORD_LAYOUT = false
        findNavController().navigate(R.id.action_navigation_signup_to_navigation_double_factor)
    }

    fun showTermsAndConditions(){
        guardyAlertDialog.showErrorMessage("Aviso","Aqui se muestran los terminos y condiciones",requireContext())
    }

    private fun hideMenu() {
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onPrepareMenu(menu: Menu) {
                val logoutMenuItem = menu.findItem(R.id.action_menu)
                logoutMenuItem.isVisible = false
            }

            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return true
            }

        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    private fun validateFields(name: String, lastName: String, mail: String, password: String, bornDate: String, termsAndConditionsCheckbox : Boolean): Boolean {
        val fieldsToValidate = listOf(
            Pair(name, binding.txtNameSignUp),
            Pair(lastName, binding.txtLastNameSignUp),
            Pair(password, binding.txtPasswordSignUp),
            Pair(bornDate, binding.datePickerFechaNacimientoTitle) // Usamos el TextInputLayout en lugar del TextInputEditText
        )

        var valid = true

        for ((fieldValue, fieldView) in fieldsToValidate) {
            if (fieldValue.isEmpty()) {
                fieldView.isErrorEnabled = true
                fieldView.error = "Este campo es obligatorio"
                valid = false
            } else {
                fieldView.error = null  // Limpia el mensaje de error si el campo es válido
            }
        }

        if (!isValidEmail(mail)) {
            binding.txtEmailSignUp.error = "Correo electrónico no válido"
            valid = false
        }

        if(!termsAndConditionsCheckbox){
            binding.termsAndConditionsTextView.error = "Debes aceptar los términos y condiciones para continuar"
            valid = false
        } else {
            binding.termsAndConditionsTextView.error = null
        }

        return valid
    }

    private fun isValidEmail(email: String): Boolean {
        val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,4}")
        return emailRegex.matches(email)
    }



    fun register(){
        val bornDate = binding.datePickerFechaNacimiento.text.toString()
        val name = binding.inputNameSignUp.text.toString()
        val lastName = binding.inputLastNameSignUp.text.toString()
        val mail = binding.inputEmailSignUp.text.toString()
        val password = binding.inputPasswordSignUp.text.toString()
        val termsAndConditionsCheckBox = binding.termsAndConditionsCheckBox

        if(validateFields(name,lastName,mail,password,bornDate,termsAndConditionsCheckBox.isChecked))
            viewModel.signUp(name, lastName, bornDate, mail, password)
    }

}