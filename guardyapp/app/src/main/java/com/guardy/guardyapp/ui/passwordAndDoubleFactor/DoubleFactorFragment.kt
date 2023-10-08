package com.guardy.guardyapp.ui.passwordAndDoubleFactor

import android.os.Bundle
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
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentDoubleFactorBinding
import com.guardy.guardyapp.model.GuardyAlertDialog

var ARG_IS_FROM_FORBBIDEN_PASSWORD_LAYOUT = false

class DoubleFactorFragment : Fragment() {
    private var _binding: FragmentDoubleFactorBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DoubleFactorViewModel by viewModels()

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
        hideMenu()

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

    fun submitVerificationForbiddenPassword() {
        viewModel.submitVerificationForbiddenPassword()
        goToChangePassword()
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

}