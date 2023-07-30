package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.activityViewModels
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentRoutineDetailBinding

class RoutineDetailFragment : Fragment() {

    companion object {
        fun newInstance() = RoutineDetailFragment()
    }
    private var _binding: FragmentRoutineDetailBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    //private lateinit var viewModel : DashboardViewModel
    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).routineRoomDatabase.routineDao()
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentRoutineDetailBinding.inflate(inflater, container, false)
        return binding.root
    }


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
            routineDetailFragment = this@RoutineDetailFragment
        }

        //routineName.text = itemRoutine.routineName
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}