package com.guardy.guardyapp.ui.dashboard

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.DbApplication
import com.guardy.guardyapp.databinding.FragmentDashboardBinding

class DashboardFragment : Fragment() {
    private val viewModel: DashboardViewModel by activityViewModels {
        DashboardViewModelFactory(
            (activity?.application as DbApplication).database.routineDao()
        )
    }

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var recyclerView: RecyclerView
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        val view = binding.root

       /* val textView: TextView = binding.textDashboard
        viewModel.text.observe(viewLifecycleOwner) {
            textView.text = it
        }

        return binding.root*/
        return view
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d("DashboardFragment", "onViewCreated")
        recyclerView = binding.recyclerView
        recyclerView.layoutManager = GridLayoutManager(context, 3)
        recyclerView.adapter = RoutineListAdapter(routineElements.routinesElementsList)
        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            dashboardFragment = this@DashboardFragment
            dashboardViewModel = viewModel
        }
    }

    fun createNewRoutine(){
        Log.d("DashboardFragment", "floating button pressed")
        val action = DashboardFragmentDirections.actionNavigationDashboardToCreateRoutineFragment()
        findNavController().navigate(action)
    }
    fun showAllRoutines(){
        Log.d("DashboardFragment", "show all routines button pressed")
        //val action = DashboardFragmentDirections.actionNavigationDashboardToRoutineListFragment()
        //findNavController().navigate(action)
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}