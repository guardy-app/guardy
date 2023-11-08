package com.guardy.guardyapp.ui.passwordAndDoubleFactor

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentDoubleFactorBinding
import com.guardy.guardyapp.model.GuardyAlertDialog

var ARG_IS_FROM_FORBBIDEN_PASSWORD_LAYOUT = false

class DoubleFactorFragment : Fragment() {
    private var _binding: FragmentDoubleFactorBinding? = null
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
        _binding = FragmentDoubleFactorBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


        if (ARG_IS_FROM_FORBBIDEN_PASSWORD_LAYOUT) {
            view.findViewById<Button>(R.id.buttonSubmitVerificationFromForbiddenPassword).visibility = View.VISIBLE
        } else {
            view.findViewById<Button>(R.id.buttonSubmitVerificationFromSignUp).visibility = View.VISIBLE
        }


        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            doubleFactorViewModel = viewModel
            doubleFactorFragment = this@DoubleFactorFragment
        }

    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun saveDoubleFactorButtonPressed() {
        val codeText = binding.inputVerification.text.toString()
        if (codeText.isNotEmpty()) {
            val code = codeText.toInt()
            Log.d("DoubleFactorFragment", "saveDoubleFactorButtonPressed: $code")
            viewModel.setUserCode(code)
            goToChangePassword()
        } else {
            binding.inputVerification.error = "Por favor ingresá un código."
        }
    }


    fun submitVerificationSignUp() {
        viewModel.submitVerificationSignUp()
        goToLogin()
    }

    private fun goToLogin(){
        findNavController().navigate(R.id.action_navigation_double_factor_to_navigation_login)
    }

    private fun goToChangePassword(){
        findNavController().navigate(R.id.action_navigation_double_factor_to_navigation_change_password)
    }

}