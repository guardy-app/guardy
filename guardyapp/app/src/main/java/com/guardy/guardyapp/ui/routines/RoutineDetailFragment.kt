package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.FragmentRoutineDetailBinding
import com.guardy.guardyapp.model.routine.Routine

class RoutineDetailFragment : Fragment() {

    lateinit var routine: Routine
    private val navigationArgs: RoutineDetailFragmentArgs by navArgs()

    private var _binding: FragmentRoutineDetailBinding? = null


    private val binding get() = _binding!!

    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).routineRoomDatabase.routineDao()
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutineDetailBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        /*binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineFragment = this@RoutineFragment
        }*/

        super.onViewCreated(view, savedInstanceState)
        val id = navigationArgs.routineId

        viewModel.getRoutineById(id).observe(this.viewLifecycleOwner) { routine ->
            bind(routine)
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineDetailFragment = this@RoutineDetailFragment
        }

        //routineName.text = itemRoutine.routineName
    }

    private fun bind(routine: Routine) {
        binding.apply {
            routineNameDetail.text = routine.name
            alarmOptionsDetail.text = routine.triggerType.toString()
            infoToShareDetail.text = routine.textInformation
            designatedContactDetail.text = routine.designatedContact
        }
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}