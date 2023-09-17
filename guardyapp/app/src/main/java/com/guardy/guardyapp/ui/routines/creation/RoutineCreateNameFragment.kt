package com.guardy.guardyapp.ui.routines.creation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.ui.routines.RoutinesViewModel
import com.guardy.guardyapp.databinding.FragmentRoutineCreateNameBinding
import com.guardy.guardyapp.ui.routines.RoutinesViewModelFactory

class RoutineCreateNameFragment : Fragment() {

    private val sharedViewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }

    private lateinit var binding: FragmentRoutineCreateNameBinding

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(
            inflater, R.layout.fragment_routine_create_name, container, false
        )

        binding.lifecycleOwner = this
        binding.fragment = this

        binding.nextButton.setOnClickListener {
            // Store the routine name in shared ViewModel
            sharedViewModel.creationRoutineName = binding.routineNameEditText.text.toString()

            // Navigate to the next step
            //indNavController().navigate(R.id.action_NewRoutineCreateFragment_to_RoutineDescriptionFragment)
        }

        return binding.root
    }

    fun showMoreInfoDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Más información")
            .setMessage("Un nombre adecuado te ayudará a identificarla más adelante.")
            .setPositiveButton("Entendido", null)
            .show()
    }
}
