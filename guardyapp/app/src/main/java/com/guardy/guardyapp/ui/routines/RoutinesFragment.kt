package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentRoutinesBinding
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.ui.routines.recyclerview.RoutineListAdapter
import com.guardy.guardyapp.ui.routines.recyclerview.routineElements

class RoutinesFragment : Fragment() {
    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).routineRoomDatabase.routineDao()
        )
    }

    private var _binding: FragmentRoutinesBinding? = null
    private val binding get() = _binding!!
    private lateinit var recyclerView: RecyclerView
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutinesBinding.inflate(inflater, container, false)
        val view = binding.root
       /* val textView: TextView = binding.textDashboard
        viewModel.text.observe(viewLifecycleOwner) {
            textView.text = it
        }*/
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d("DashboardFragment", "onViewCreated")
        recyclerView = binding.recyclerView
        recyclerView.layoutManager = GridLayoutManager(context, 3)
        //aca en vez de traer la lista de elementos que cree hay que traerla de la base de datos
        recyclerView.adapter = RoutineListAdapter(routineElements.routinesElementsList){ routine -> onRoutineSelected(routine)}
        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routinesFragment = this@RoutinesFragment
            routinesViewModel = viewModel
        }
    }
    private fun onRoutineSelected(routine: Routine){
        Log.d("DashboardFragment", "onRoutineSelected")
        viewModel.selectRoutine(routine)
        val action = RoutinesFragmentDirections.actionNavigationRoutinesToNavigationRoutineDetail()
        findNavController().navigate(action)
    }

    fun createNewRoutine(){
        Log.d("DashboardFragment", "floating button pressed")
        Log.d("DashboardFragment", "Current token is ${TokenManager.getToken()}")
        val action = RoutinesFragmentDirections.actionNavigationRoutinesToNavigationRoutineCreate()
        findNavController().navigate(action)
    }
    fun showAllRoutines(){
        Log.d("DashboardFragment", "show all routines button pressed")
        //val action = RoutinesFragmentDirections.actionNavigationDashboardToRoutineListFragment()
        //findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}