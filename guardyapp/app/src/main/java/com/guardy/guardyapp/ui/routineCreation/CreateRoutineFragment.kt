package com.guardy.guardyapp.ui.routineCreation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.databinding.FragmentCreateRoutineBinding
import com.guardy.guardyapp.model.Alarm.Alarm
import com.guardy.guardyapp.model.Routine


class CreateRoutineFragment : Fragment() {
    private var _binding: FragmentCreateRoutineBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!
    private val viewModel: CreateRoutineViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentCreateRoutineBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            createRoutineViewModel = viewModel
            createRoutineFragment = this@CreateRoutineFragment
        }
    }

    private fun validateFields(): Boolean{
        // Validate fields here, if fields are empty show error message to the user
        val routineName = binding.routineName.text
        val designatedContact = binding.designatedContact.text
        var valid = true
        if (routineName.isEmpty()){
            binding.routineName.error = "Routine name cannot be empty"
            valid = false
        }
        if (designatedContact.isEmpty()){
            binding.designatedContact.error = "Designated contact cannot be empty"
            valid = false
        }
        return valid

    }

    fun showTimePicker(show:Boolean){
        if (show){
            binding.timePicker.visibility = View.VISIBLE
            binding.timeToShoot.visibility = View.VISIBLE
        } else {
            binding.timePicker.visibility = View.GONE
            binding.timeToShoot.visibility = View.GONE
        }

    }

    fun saveRoutineButtonPressed(){
        if (validateFields()) {
            val routineName = binding.routineName.text
            val designatedContact = binding.designatedContact.text

            // navigate to dashboard fragment
            val action = CreateRoutineFragmentDirections.actionCreateRoutineFragmentToNavigationDashboard()
            findNavController().navigate(action)

        }
    }



}