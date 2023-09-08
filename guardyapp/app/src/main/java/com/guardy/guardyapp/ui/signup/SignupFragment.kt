package com.guardy.guardyapp.ui.signup

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentSignupBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.TimeZone

class SignupFragment : Fragment() {

    private var _binding: FragmentSignupBinding? = null
    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    private val viewModel: SignUpViewModel by viewModels()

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
                    goToLogin()
                    Toast.makeText(requireContext(), "Registro exitoso", Toast.LENGTH_SHORT).show()
                }

                is SignUpResult.Error -> {
                    // El registro falló
                    // Muestra un mensaje de error o realiza las acciones necesarias
                    Toast.makeText(requireContext(), signUpResult.message, Toast.LENGTH_SHORT)
                        .show()
                }

                else -> {}
            }
        }

        binding.datePickerFechaNacimiento.maxDate = System.currentTimeMillis()

        val ac = activity as MainActivity
        ac.showNavigationOptions(false)

        // Agregar un callback para interceptar el evento de retroceso
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goToLogin()
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)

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



    @SuppressLint("SimpleDateFormat")
    fun register(){

        val calendar = Calendar.getInstance()
        calendar.set(
            binding.datePickerFechaNacimiento.year,
            binding.datePickerFechaNacimiento.month,
            binding.datePickerFechaNacimiento.dayOfMonth
        )

        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss")
        isoFormat.timeZone = TimeZone.getTimeZone("UTC")
        val bornDate = isoFormat.format(calendar.time)

        val name = binding.inputNameSignUp.text.toString()
        val lastName = binding.inputLastNameSignUp.text.toString()
        val mail = binding.inputEmailSignUp.text.toString()
        val password = binding.inputPasswordSignUp.text.toString()

        viewModel.signUp(name, lastName, bornDate, mail, password)
    }

}