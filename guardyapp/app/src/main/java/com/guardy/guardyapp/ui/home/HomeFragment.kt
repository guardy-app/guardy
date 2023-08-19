package com.guardy.guardyapp.ui.home

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentHomeBinding
import com.guardy.guardyapp.databinding.FragmentRoutinesBinding
import com.guardy.guardyapp.model.routine.StateType
import com.guardy.guardyapp.ui.routines.RoutinesFragmentDirections
import com.guardy.guardyapp.ui.routines.RoutinesViewModel
import com.guardy.guardyapp.ui.routines.RoutinesViewModelFactory
import com.guardy.guardyapp.ui.routines.recyclerview.RoutineAdapter

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by activityViewModels()

    private val routinesViewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).routineRoomDatabase.routineDao()
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d("HomeFragment", "onViewCreated")

        // If token is not valid, go to login screen
        if (!TokenManager.tokenIsValid()) {
            Log.d("HomeFragment", "Token is not valid")
            findNavController().navigate(R.id.action_navigation_home_to_navigation_login)
        }

        routinesViewModel.allRoutines.observe(viewLifecycleOwner) { routines ->
            if (routines.any { it.state.stateType == StateType.ACTIVE }) {
                findNavController().navigate(R.id.action_navigation_home_to_navigation_routine_activated)
            }
        }

        if(routinesViewModel.areActiveRoutines()){
            findNavController().navigate(R.id.action_navigation_home_to_navigation_routine_activated)
        }

        /**
         * CODIGO PARA RECYCLER VIEW DEL GRID
         */
        val adapter = RoutineAdapter(true) {
            val action = HomeFragmentDirections.actionNavigationHomeToNavigationRoutineDetail(it.id)
            this.findNavController().navigate(action)
        }

        binding.recyclerViewFavouritesRoutines.layoutManager = GridLayoutManager(this.context,3)
        binding.recyclerViewFavouritesRoutines.adapter = adapter

        routinesViewModel.allFavouritesRoutines.observe(this.viewLifecycleOwner) { routines ->
            routines.let {
                adapter.submitList(it)
            }
        }
        /**
         */

        binding?.apply {
            lifecycleOwner = viewLifecycleOwner
            homeViewModel = viewModel
            homeFragment = this@HomeFragment
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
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