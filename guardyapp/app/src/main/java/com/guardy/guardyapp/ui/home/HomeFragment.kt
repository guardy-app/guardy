package com.guardy.guardyapp.ui.home

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentHomeBinding

class HomeFragment : Fragment() {

    private var binding: FragmentHomeBinding? = null

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val homeBinding = FragmentHomeBinding.inflate(inflater, container, false)
        binding = homeBinding
        Log.d("HomeFragment", "onCreateView")
        return homeBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d("HomeFragment", "onViewCreated")

        // If token is not valid, go to login screen
        if (!TokenManager.tokenIsValid()) {
            Log.d("HomeFragment", "Token is not valid")
            findNavController().navigate(R.id.action_navigation_home_to_navigation_login)
        }

        binding?.apply {
            lifecycleOwner = viewLifecycleOwner
            homeViewModel = viewModel
            homeFragment = this@HomeFragment
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Log.d("HomeFragment", "onDestroyView")
        binding = null
    }

    fun goToViewAllRoutines(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_navigation_routines)
    }

    fun goToCreateRoutines(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_navigation_routine_create)
    }
/*
    fun signupScreen(){
        Log.d("HomeFragment", "Called signupScreen()")
        findNavController().navigate(R.id.action_navigation_home_to_navigation_signup)
    }
    fun loginScreen(){
        Log.d("HomeFragment", "Called loginScreen()")
        findNavController().navigate(R.id.action_navigation_home_to_navigation_login)
    }

 */
}