package com.guardy.guardyapp.ui.signup

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.Toast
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
import com.guardy.guardyapp.data.GuardyTransactionResult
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

    private var guardyAlertDialog: GuardyAlertDialog = GuardyAlertDialog()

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
        val spinner = binding.myLoadingSpinner

        viewModel.signUpResult.observe(viewLifecycleOwner) {
            when (it) {
                is GuardyTransactionResult.Error -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    guardyAlertDialog.showErrorMessage(
                        "Error",
                        it.exception.message.toString(),
                        requireContext()
                    )
                }

                is GuardyTransactionResult.Loading -> {
                    spinner.loadingSpinnerLayout.visibility = View.VISIBLE
                    spinner.loadingTextView.text = it.description
                }

                is GuardyTransactionResult.Success -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    goToLogin()
                    Toast.makeText(context, "Registro exitoso!", Toast.LENGTH_SHORT).show()
                }

                is GuardyTransactionResult.UserError -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    guardyAlertDialog.showErrorMessage("Error", it.reason, requireContext())
                }
            }
        }

        // Agregar un callback para interceptar el evento de retroceso
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goToLogin()
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)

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
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        datePicker.addOnPositiveButtonClickListener { selectedDate ->
            // Use the Calendar to convert UTC milliseconds to local time zone
            val calendar = Calendar.getInstance().apply {
                timeInMillis = selectedDate
                timeZone = TimeZone.getDefault()
            }

            // Format the calendar's time to the ISO format
            val formattedDate = isoFormat.format(calendar.time)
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun goToLogin() {
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_signup_to_navigation_login)
    }

    private fun goToEnterCode() {
        /**
         * TODO no se si esta bien cambiar una variable global desde aca mmmm
         */
        ARG_IS_FROM_FORBBIDEN_PASSWORD_LAYOUT = false
        findNavController().navigate(R.id.action_navigation_signup_to_navigation_double_factor)
    }

    fun showTermsAndConditions() {
        val terms = """
1. Aceptación de los Términos
Al descargar y utilizar la aplicación Guardy, el usuario acepta y se compromete a cumplir con los siguientes términos y condiciones. Si no está de acuerdo con estos términos, por favor absténgase de utilizar la aplicación.
2. Registro y Datos del Usuario
Para utilizar Guardy, es necesario que el usuario se registre proporcionando información como mail, fecha de nacimiento, nombre y apellido. Esta información se utiliza exclusivamente para la gestión de usuarios dentro de la aplicación.
3. Compartición de Información
El usuario tiene la opción de compartir su ubicación en tiempo real, historial de llamadas y cualquier texto o video que considere necesario para recibir asistencia. Esta información es compartida únicamente con los contactos de confianza seleccionados por el usuario en caso de una emergencia. Es importante destacar que toda esta información es encriptada de extremo a extremo, lo que significa que la información compartida no puede ser leída por nuestro backend ni por terceros.
4. Privacidad
Guardy pone especial énfasis en la protección de la privacidad del usuario. Aunque recopilamos ciertos datos para el funcionamiento de la aplicación, no vendemos, alquilamos ni compartimos estos datos con terceros para fines comerciales. Consulte nuestra Política de Privacidad para obtener más detalles.
5. Servicios de Terceros
Guardy utiliza el servicio de maps de Android Kotlin para obtener la ubicación en tiempo real del usuario. Por este motivo, solicitamos permisos de ubicación, notificaciones y acceso al historial de llamadas. No nos conectamos ni compartimos información con otras plataformas o servicios externos.
6. Limitación de Responsabilidad
Aunque hacemos todo lo posible por ofrecer un servicio seguro y fiable, Guardy no puede garantizar que el servicio funcionará en todas las situaciones de emergencia. El usuario es responsable de su propia seguridad y debe utilizar Guardy como una herramienta adicional y no como su única fuente de asistencia.
7. Cambios en los Términos
Nos reservamos el derecho de modificar estos términos y condiciones en cualquier momento. Los cambios entrarán en vigencia inmediatamente después de su publicación en la aplicación.
8. Contacto
Para cualquier consulta o inquietud relacionada con estos términos, por favor contáctenos a ayuda@guardyapp.com
"""
        guardyAlertDialog.showErrorMessage("Términos y condiciones", terms, requireContext())
    }

    private fun validateFields(
        name: String,
        lastName: String,
        mail: String,
        password: String,
        bornDate: String,
        termsAndConditionsCheckbox: Boolean
    ): Boolean {
        val fieldsToValidate = listOf(
            Pair(name, binding.txtNameSignUp),
            Pair(lastName, binding.txtLastNameSignUp),
            Pair(password, binding.txtPasswordSignUp),
            Pair(
                bornDate,
                binding.datePickerFechaNacimientoTitle
            ) // Usamos el TextInputLayout en lugar del TextInputEditText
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

        if (!termsAndConditionsCheckbox) {
            binding.termsAndConditionsTextView.error =
                "Tenés que aceptar los términos y condiciones para continuar"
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

    fun register() {
        val bornDate = binding.datePickerFechaNacimiento.text.toString()
        val name = binding.inputNameSignUp.text.toString()
        val lastName = binding.inputLastNameSignUp.text.toString()
        val mail = binding.inputEmailSignUp.text.toString()
        val password = binding.inputPasswordSignUp.text.toString()
        val termsAndConditionsCheckBox = binding.termsAndConditionsCheckBox

        if (validateFields(
                name,
                lastName,
                mail,
                password,
                bornDate,
                termsAndConditionsCheckBox.isChecked
            )
        )
            viewModel.signUp(name, lastName, bornDate, mail, password)
    }

    fun changePinDialog() {
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.dialog_change_pin, null)
        val newPIN: EditText = view.findViewById(R.id.newPinEditText)
        val newPIN2: EditText = view.findViewById(R.id.newPin2EditText)

        val alertDialog = AlertDialog.Builder(context)
            .setTitle("Configurar PIN")
            .setMessage("Ingrese un pin de 4 dígitos")
            .setView(view)
            .setPositiveButton("Aceptar") { dialog, _ ->
                val pin1 = newPIN.text.toString().trim()
                val pin2 = newPIN2.text.toString().trim()

                if (!pin1.equals(pin2)) {
                    Toast.makeText(context, "Los PINs no coinciden!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (pin1.length != 4) {
                    Toast.makeText(context, "El PIN debe tener 4 dígitos!", Toast.LENGTH_SHORT)
                        .show()
                    return@setPositiveButton
                }
                val sharedPreferences =
                    requireContext().getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE)
                val editor = sharedPreferences?.edit()
                editor?.putString("pin", pin1)
                editor?.apply()
                val savedPIN = sharedPreferences?.getString("pin", "")
                Log.d("MenuFragmentPin", "PINNNNNN : ${savedPIN}")
                dialog.dismiss()
                register()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        alertDialog.show()
    }

}