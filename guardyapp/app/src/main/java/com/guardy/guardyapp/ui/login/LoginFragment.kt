package com.guardy.guardyapp.ui.login

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentLoginBinding
import com.guardy.guardyapp.ui.home.HomeViewModel
import com.guardy.guardyapp.ui.signup.SignUpResult
import com.guardy.guardyapp.ui.signup.SignUpViewModel

class LoginFragment:Fragment(){
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private lateinit var loginViewModel: LoginViewModel
    private lateinit var signUpViewModel: SignUpViewModel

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
        signUpViewModel = ViewModelProvider(this).get(SignUpViewModel::class.java)

        signUpViewModel.signUpResult.observe(viewLifecycleOwner, Observer { signUpResult ->
            // Realiza las acciones correspondientes según el resultado del registro
            when (signUpResult) {
                is SignUpResult.Success -> {
                    // El registro fue exitoso
                    // Realiza las acciones necesarias, como navegar a la siguiente pantalla
                }
                is SignUpResult.Error -> {
                    // El registro falló
                    // Muestra un mensaje de error o realiza las acciones necesarias
                }
            }
        })

        binding?.apply {
            lifecycleOwner = viewLifecycleOwner
            loginViewModel = viewModel
            loginFragment = this@LoginFragment
        }

    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun login(){
        loginViewModel = ViewModelProvider(this).get(LoginViewModel::class.java)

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
                }
                is LoginResult.Error -> {
                    // El inicio de sesión falló
                    // Muestra un mensaje de error o realiza las acciones necesarias
                }
            }
        })
        }

    fun goToCreateAccount(){
        findNavController().navigate(R.id.action_navigation_login_to_navigation_signup)
    }
}