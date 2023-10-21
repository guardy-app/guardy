package com.guardy.guardyapp.ui.passwordAndDoubleFactor

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentForbiddenPasswordBinding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.RoutineSensibleData
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import com.guardy.guardyapp.ui.menu.MenuFragmentDirections


class ForbiddenPasswordFragment : Fragment() {
    private var _binding: FragmentForbiddenPasswordBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DoubleFactorViewModel by activityViewModels {
        DoubleFactorViewModelFactory()
    }

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentForbiddenPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            forbiddenPasswordFragment = this@ForbiddenPasswordFragment
        }

    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun saveForgotPasswordButtonPressed(){
        val email = binding.inputEmailForgotPwd.text.toString()

        if(isValidEmail(email)) {
            submitForgotPassword(email)
            Log.d("ForbiddenPasswordFragment", "saveForgotPasswordButtonPressed: $email")
        }
        else
            binding.inputEmailForgotPwd.error = "Debes ingresar un mail válido para continuar"

    }

    private fun isValidEmail(email: String): Boolean {
        val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,4}")
        return emailRegex.matches(email)
    }

    private fun submitForgotPassword(email: String) {
        viewModel.submitForgotPassword(email)

        viewModel.saveStatusForgotPassword.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    goToEnterCode()
                }
                is GuardyTransactionResult.Error -> {
                    goToLogin()
                    guardyAlertDialog.showErrorMessage("Error", "No se ha podido realizar la operación.",requireContext())
                }
                is GuardyTransactionResult.UserError -> {
                    goToLogin()
                    guardyAlertDialog.showErrorMessage("Error", "No se ha podido realizar la operación.",requireContext())
                }
                else -> {}
            }
        }
    }

    private fun goToLogin(){
        val navController = findNavController()
        navController.navigate(R.id.navigation_login)
    }

    private fun goToEnterCode(){
        /**
         * TODO no se si esta bien cambiar una variable global desde aca mmmm
         */
        ARG_IS_FROM_FORBBIDEN_PASSWORD_LAYOUT = true
        findNavController().navigate(R.id.action_navigation_forbidden_password_to_navigation_double_factor)
    }

}