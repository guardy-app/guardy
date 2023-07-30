package com.guardy.guardyapp.ui.routine

import androidx.lifecycle.ViewModelProvider
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.get
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.DbApplication
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentRoutineBinding
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.ui.dashboard.DashboardFragment
import com.guardy.guardyapp.ui.dashboard.DashboardViewModel
import com.guardy.guardyapp.ui.dashboard.DashboardViewModelFactory
import com.guardy.guardyapp.ui.dashboard.routineElements

class RoutineFragment : Fragment() {

    companion object {
        fun newInstance() = RoutineFragment()
    }
    private var _binding: FragmentRoutineBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    //private lateinit var viewModel : DashboardViewModel
    private val viewModel: DashboardViewModel by activityViewModels {
        DashboardViewModelFactory(
            (activity?.application as DbApplication).database.routineDao()
        )
    }

    /*override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Retrieve the LETTER from the Fragment arguments
       arguments?.let {
            routineName = it.getString("routineName").toString()

            Log.d("RoutineFragment", "que es lo que tiene itemRoutine: $routineName")
        }
    }*/
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentRoutineBinding.inflate(inflater, container, false)
        return binding.root
    }


    /*override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        val dashboarFragment = activity as DashboardFragment
        viewModel = ViewModelProvider(dashboarFragment).get(DashboardViewModel::class.java)

        // TODO: Use the ViewModel
    }*/
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        /*binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineFragment = this@RoutineFragment
        }*/
        val routineName = view.findViewById<TextView>(R.id.routine_name_detail)
        val routineAlarm = view.findViewById<TextView>(R.id.alarm_options_detail)
        val routineInfo = view.findViewById<TextView>(R.id.info_to_share_detail)
        val routineContact = view.findViewById<TextView>(R.id.designated_contact_detail)
        viewModel.routineSelected.observe(viewLifecycleOwner) { routine ->
            routineName.text = routine.name
            Log.d("Detalle de rutina ", "nombre: $routine.name")
            routineAlarm.text = routine.triggerType.toString()
            routineInfo.text = routine.textInformation
            routineAlarm.text = routine.triggerType.toString()
            routineContact.text = routine.designatedContact
        }
        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineFragment = this@RoutineFragment
        }

        //routineName.text = itemRoutine.routineName
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}