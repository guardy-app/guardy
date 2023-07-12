package com.guardy.guardyapp.ui.signup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentSignupBinding

class SignupFragment : Fragment() {

    private var _binding: FragmentSignupBinding? = null
    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    private lateinit var signUpViewModel: SignUpViewModel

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

        val ac = activity as MainActivity
        ac.showNavigationOptions(false)

        binding?.apply {
            lifecycleOwner = viewLifecycleOwner
            signUpViewModel = viewModel
            signUpFragment = this@SignupFragment
        }

    }

    override fun onDestroyView() {
        val ac = activity as MainActivity
        ac.showNavigationOptions(false)
        super.onDestroyView()
        _binding = null
    }

    fun register(){
        val name = binding.inputNameSignUp.text.toString()
        val lastname = binding.inputLastNameSignUp.text.toString()
        val mail = binding.inputEmailSignUp.text.toString()
        val username = binding.inputUsernameSignUp.text.toString()
        val password = binding.inputPasswordSignUp.text.toString()


        // Aquí puedes implementar la lógica de registro y manejar el resultado
        // Guarda las credenciales en una base de datos o una API
        var signUpResult : Boolean = viewModel.signUp(name,lastname,mail,username,password)

        if(signUpResult){
            // Por ejemplo, muestra un mensaje de registro exitoso
            Toast.makeText(requireContext(), "Registro exitoso", Toast.LENGTH_SHORT).show()

            // O navega a otra pantalla después del registro
            // val navController = findNavController()
            // navController.navigate(R.id.action_signupFragment_to_anotherFragment)

            val navController = findNavController()
            navController.navigate(R.id.action_navigation_signup_to_navigation_login)
        } else {
            Toast.makeText(requireContext(), "Registro no exitoso, pruebe volviendo a registrarse.", Toast.LENGTH_SHORT).show()
        }
        
    }

    fun backToLogin(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_signup_to_navigation_login)
    }

}