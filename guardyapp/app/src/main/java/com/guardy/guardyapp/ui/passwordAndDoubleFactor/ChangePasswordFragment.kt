package com.guardy.guardyapp.ui.passwordAndDoubleFactor

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentChangePasswordBinding
import com.guardy.guardyapp.model.GuardyAlertDialog

class ChangePasswordFragment : Fragment() {
    private var _binding: FragmentChangePasswordBinding? = null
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
        _binding = FragmentChangePasswordBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            changePasswordFragment = this@ChangePasswordFragment
        }

    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun saveResetPasswordButtonPressed(){
        val newPassword = binding.inputNewPassword.text.toString()
        val confirmNewPassword = binding.inputConfirmPassword.text.toString()

        if (newPassword.isNotEmpty() && confirmNewPassword.isNotEmpty()) {
            if (newPassword == confirmNewPassword) {
                submitResetPassword(confirmNewPassword)
            } else {
                binding.inputConfirmPassword.error = "Las contraseñas deben coincidir entre sí."
            }
        } else {
            if (newPassword.isEmpty()) {
                binding.inputNewPassword.error = "Por favor ingrese una nueva contraseña."
            }
            if (confirmNewPassword.isEmpty()) {
                binding.inputConfirmPassword.error = "Por favor confirme su nueva contraseña."
            }
        }
    }


    private fun submitResetPassword(confirmNewPassword: String) {
        Log.d("ChangePasswordFragment", "submitResetPassword: $confirmNewPassword")
        viewModel.submitResetPassword(confirmNewPassword)

        viewModel.saveStatusResetPassword.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    goToLogin()
                    guardyAlertDialog.showErrorMessage("Aviso", "Tu contraseña ha sido restablecida con éxito.",requireContext())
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
        findNavController().navigate(R.id.action_navigation_change_password_to_navigation_login)
    }

}