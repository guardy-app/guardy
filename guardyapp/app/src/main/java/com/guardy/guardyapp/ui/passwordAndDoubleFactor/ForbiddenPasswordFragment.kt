package com.guardy.guardyapp.ui.passwordAndDoubleFactor

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentForbiddenPasswordBinding
import com.guardy.guardyapp.model.GuardyAlertDialog


class ForbiddenPasswordFragment : Fragment() {
    private var _binding: FragmentForbiddenPasswordBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DoubleFactorViewModel by viewModels()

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
        hideMenu()

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            forbiddenPasswordFragment = this@ForbiddenPasswordFragment
        }

    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun submitForgotPassword() {
        viewModel.submitForgotPassword()
        goToEnterCode()
    }

    private fun goToEnterCode(){
        /**
         * TODO no se si esta bien cambiar una variable global desde aca mmmm
         */
        ARG_IS_FROM_FORBBIDEN_PASSWORD_LAYOUT = true
        findNavController().navigate(R.id.action_navigation_forbidden_password_to_navigation_double_factor)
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