package com.guardy.guardyapp.ui.login

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.Observer
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentLoginBinding
import com.guardy.guardyapp.model.GuardyAlertDialog

class LoginFragment:Fragment(){
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LoginViewModel by viewModels{
        LoginViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.userDao()
        )
    }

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
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hideMenu()
        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            loginViewModel = viewModel
            loginFragment = this@LoginFragment
        }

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
        navController.navigate(R.id.action_navigation_login_to_navigation_home)

        val ac = activity as MainActivity
        ac.showNavigationOptions(true)
        ac.checkAndRequestNotificationPermission()
    }

    fun goToCreateAccount(){
        findNavController().navigate(R.id.action_navigation_login_to_navigation_signup)
    }

    fun goToResetPassword(){
        findNavController().navigate(R.id.action_navigation_login_to_navigation_forbidden_password)
    }

    private fun validateFields(mail : String, password : String): Boolean{
        // Validate fields here, if fields are empty show error message to the user
        var valid = true

        if (mail.isEmpty()){
            binding.txtMailLogin.error = "Indique su correo electronico"
            valid = false
        }
        if (password.isEmpty()){
            binding.txtPasswordLogin.error = "Indique su contraseña"
            valid = false
        }

        return valid
    }

    fun login(){
        val mail = binding.inputMailLogin.text.toString()
        val password = binding.inputPasswordLogin.text.toString()

        if(validateFields(mail,password)){
            viewModel.login(mail, password)

            // Observa el resultado del login
            viewModel.loginResult.observe(viewLifecycleOwner, Observer { loginResult ->
                // Realiza las acciones correspondientes según el resultado del inicio de sesión
                when (loginResult) {
                    /**
                     * TODO -> Aca podemos poner una barra de loading
                     */
                    is GuardyTransactionResult.Loading -> {
                        Log.d("CreateRoutineFragment", "Loading...")
                    }
                    is GuardyTransactionResult.Success -> {
                        // El inicio de sesión fue exitoso
                        // Realiza las acciones necesarias, como navegar a la siguiente pantalla
                        goToHome()
                    }
                    is GuardyTransactionResult.Error -> {
                        // El inicio de sesión falló
                        // Muestra un mensaje de error o realiza las acciones necesarias
                        guardyAlertDialog.showErrorMessage("Error",loginResult.exception.message.toString(),requireContext())

                    }

                    is GuardyTransactionResult.UserError -> TODO()
                }
            })
        }

    }

}