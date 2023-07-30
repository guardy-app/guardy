package com.guardy.guardyapp.ui.dashboard

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.databinding.FragmentCreateRoutineBinding
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.TriggerType
import com.guardy.guardyapp.DbApplication
import com.guardy.guardyapp.ui.dashboard.CreateRoutineFragmentDirections


class CreateRoutineFragment : Fragment() {
    private var _binding: FragmentCreateRoutineBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!
    private val viewModel: DashboardViewModel by activityViewModels {
        DashboardViewModelFactory(
            (activity?.application as DbApplication).database.routineDao()
        )
    }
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
            createRoutineFragment = this@CreateRoutineFragment
        }
    }

    private fun validateFields(): Boolean{
        // Validate fields here, if fields are empty show error message to the user
        val routineName = binding.routineName.text
        val designatedContact = binding.designatedContact.text
        var valid = true
        if (routineName.isEmpty()){
            binding.routineName.error = "El nombre de la rutina no puede estar vacío"
            valid = false
        }
        if (designatedContact.isEmpty()){
            binding.designatedContact.error = "El contacto designado no puede estar vacío"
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
            val textShared = binding.infoToShare.text

            val alarm: TriggerType = when (binding.alarmOptions.checkedRadioButtonId) {
                binding.alarmTypeAutomatic.id -> TriggerType.SCHEDULED
                else -> TriggerType.MANUAL
            }

            val routine = Routine(0, routineName.toString(), designatedContact.toString(), alarm, textShared.toString(), binding.timePicker.hour * 60 + binding.timePicker.minute)
            Log.d("CreateRoutineFragment", "New routine created: $routine")

            viewModel.addRoutine(routine)


            // navigate to dashboard fragment
            val action =
                CreateRoutineFragmentDirections.actionCreateRoutineFragmentToNavigationDashboard()
            findNavController().navigate(action)


        }
    }
    fun cancelButtonPressed(){
        // navigate to dashboard fragment
        val action =
            CreateRoutineFragmentDirections.actionCreateRoutineFragmentToNavigationDashboard()
        findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }



}