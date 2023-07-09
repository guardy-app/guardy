package com.guardy.guardyapp.ui.home

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentHomeBinding

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DataBindingUtil.inflate(inflater, R.layout.fragment_home, container, false)
        Log.d("HomeFragment", "onCreateView")
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.homeViewModel = viewModel
        Log.d("HomeFragment", "onViewCreated")
/*
        binding.buttonLogin.setOnClickListener {
            Log.d("HomeFragment", "Button Login clicked onViewCreated")
            findNavController().navigate(R.id.action_navigation_home_to_navigation_login)
        }

        val b : Button = view.findViewById(R.id.button_signup)
        b.setOnClickListener {
            Log.d("HomeFragment", "Button Signup clicked onViewCreated")
            findNavController().navigate(R.id.action_navigation_home_to_navigation_signup)
        }
*/

    }

    override fun onDestroyView() {
        super.onDestroyView()
        Log.d("HomeFragment", "onDestroyView")
        _binding = null
    }

    fun signupScreen(){
        Log.d("HomeFragment", "Called signupScreen()")
        findNavController().navigate(R.id.action_navigation_home_to_navigation_signup)
    }
    fun loginScreen(){
        Log.d("HomeFragment", "Called loginScreen()")
        findNavController().navigate(R.id.action_navigation_home_to_navigation_login)
    }
}