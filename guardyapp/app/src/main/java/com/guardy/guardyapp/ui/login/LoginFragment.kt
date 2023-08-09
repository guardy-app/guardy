package com.guardy.guardyapp.ui.login

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentLoginBinding

class LoginFragment:Fragment(){
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LoginViewModel by viewModels{
        LoginViewModelFactory(
            (activity?.application as DbApplication).authRoomDatabase.userDao()
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observa el resultado del login
        viewModel.loginResult.observe(viewLifecycleOwner, Observer { loginResult ->
            // Realiza las acciones correspondientes según el resultado del inicio de sesión
            when (loginResult) {
                is LoginResult.Success -> {
                    // El inicio de sesión fue exitoso
                    // Realiza las acciones necesarias, como navegar a la siguiente pantalla
                    goToHome()
                }
                is LoginResult.Error -> {
                    // El inicio de sesión falló
                    // Muestra un mensaje de error o realiza las acciones necesarias
                    showErrorMessage(loginResult.message)
                }
            }
        })

        // Agregar un callback para interceptar el evento de retroceso
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Aquí puedes mostrar un cuadro de diálogo de confirmación o tomar otras acciones.
                // Por ejemplo:
                // showExitConfirmationDialog()
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            loginViewModel = viewModel
            loginFragment = this@LoginFragment
        }

    }

    override fun onStart() {
        super.onStart()
        Log.d("LoginFragment", "onStart")
        // Desactivar barra de navegación y boton de atras
        val ac = activity as MainActivity
        ac.showNavigationOptions(false)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun goToHome() {
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_login_to_navigation_routines)

        val ac = activity as MainActivity
        ac.showNavigationOptions(true)
    }

    fun goToCreateAccount(){
        findNavController().navigate(R.id.action_navigation_login_to_navigation_signup)
    }

    fun login(){
        val mail = binding.inputMailLogin.text.toString()
        val password = binding.inputPasswordLogin.text.toString()

        viewModel.login(mail, password)
        }

    private fun showErrorMessage(errorMessage: String) {
        AlertDialog.Builder(requireContext())
            .setTitle("Error de inicio de sesión")
            .setMessage(errorMessage)
            .setPositiveButton("Aceptar", null)
            .show()
    }

}