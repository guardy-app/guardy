package com.guardy.guardyapp.ui.login

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentLoginBinding
import com.guardy.guardyapp.model.Usuario.RepoUsuarios

class LoginFragment:Fragment(){
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private lateinit var loginViewModel: LoginViewModel
    private val viewModel: LoginViewModel by viewModels()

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
        loginViewModel = ViewModelProvider(this).get(LoginViewModel::class.java)

        val ac = activity as MainActivity
        ac.showNavigationOptions(false)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            loginViewModel = viewModel
            loginFragment = this@LoginFragment
        }

    }

    override fun onDestroyView() {

        val ac = activity as MainActivity
        ac.showNavigationOptions(true)

        super.onDestroyView()
        _binding = null
    }


    fun login(){

        val username = binding.inputUsernameLogin.text.toString()
        val password = binding.inputPasswordLogin.text.toString()

        loginViewModel.login(username, password)

        // Observa el resultado del login
        loginViewModel.loginResult.observe(viewLifecycleOwner, Observer { loginResult ->
            // Realiza las acciones correspondientes según el resultado del inicio de sesión
            when (loginResult) {
                is LoginResult.Success -> {
                    // El inicio de sesión fue exitoso
                    // Realiza las acciones necesarias, como navegar a la siguiente pantalla
                    val navController = findNavController()
                    navController.navigate(R.id.action_navigation_login_to_navigation_notifications)
                }
                is LoginResult.Error -> {
                    var errorMessage : String
                    // El inicio de sesión falló
                    // Muestra un mensaje de error o realiza las acciones necesarias
                    if (!RepoUsuarios.existeElUsuario(username)) {
                        errorMessage = "No tienes una cuenta creada. Por favor, regístrate."
                    } else {
                        errorMessage = "Contraseña incorrecta. Inténtalo nuevamente."
                    }
                    showErrorMessage(errorMessage)
                }
            }
        })
        }

    private fun showErrorMessage(errorMessage: String) {
        AlertDialog.Builder(requireContext())
            .setTitle("Error de inicio de sesión")
            .setMessage(errorMessage)
            .setPositiveButton("Aceptar", null)
            .show()
    }
    fun goToCreateAccount(){
        findNavController().navigate(R.id.action_navigation_login_to_navigation_signup)
    }
}