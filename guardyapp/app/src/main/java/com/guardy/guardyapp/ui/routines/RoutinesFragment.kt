package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentRoutinesBinding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.ui.routines.recyclerview.RoutineAdapter

class RoutinesFragment : Fragment() {
    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }

    private var _binding: FragmentRoutinesBinding? = null
    private val binding get() = _binding!!

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutinesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d("DashboardFragment", "onViewCreated")

        val adapter = RoutineAdapter(false) {
            val action = RoutinesFragmentDirections.actionNavigationRoutinesToNavigationRoutineDetail(it.routineId)
            this.findNavController().navigate(action)
        }

        binding.recyclerView.layoutManager = LinearLayoutManager(this.context)
        binding.recyclerView.adapter = adapter

        viewModel.allRoutines.observe(this.viewLifecycleOwner) { routines ->
            routines.let {
                adapter.submitList(it)
            }
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routinesFragment = this@RoutinesFragment
            routinesViewModel = viewModel
        }

        TokenManager.isTokenValid.observe(viewLifecycleOwner) { tokenIsValid ->
            if (!tokenIsValid) {
                exitSession()
            }
        }
    }

    private fun exitSession(){
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        guardyAlertDialog.showErrorMessage("Sesión expirada","Se ha vencido la sesión, por favor inicie sesión nuevamente", requireContext())
        val navController = findNavController()
        navController.popBackStack(navController.graph.startDestinationId, false)
        navController.navigate(R.id.navigation_login)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTrigger.value = Unit
    }


    fun createNewRoutine(){
        Log.d("DashboardFragment", "floating button pressed")
        Log.d("DashboardFragment", "Current token is ${TokenManager.getToken()}")
        val action = RoutinesFragmentDirections.actionNavigationRoutinesToNavigationRoutineCreate()
        findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}