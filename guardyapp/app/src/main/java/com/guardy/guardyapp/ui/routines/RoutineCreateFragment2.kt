package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentRoutineCreate2Binding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine

class RoutineCreateFragment2 : Fragment() {
    private var _binding: FragmentRoutineCreate2Binding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!
    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentRoutineCreate2Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineCreateFragment2 = this@RoutineCreateFragment2
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun saveRoutineButtonPressed(){
        val textShared = binding.infoToShare.text

        val routine = viewModel.partialRoutine.value
        routine!!.textInformation = textShared.toString()

        createRoutine(routine)
        }

    private fun createRoutine(routine: Routine) {
        viewModel.saveRoutine(routine)

        viewModel.saveRoutineStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Loading -> {
                    binding.loadingSpinner.visibility = ProgressBar.VISIBLE
                    Log.d("CreateRoutineFragment2", "Loading...")
                }
                is GuardyTransactionResult.Success -> {
                    binding.loadingSpinner.visibility = ProgressBar.GONE
                    goToAllRoutines()
                    guardyAlertDialog.showErrorMessage("Aviso", "Rutina ${routine.name} creada.",requireContext())

                }
                is GuardyTransactionResult.Error -> {
                    binding.loadingSpinner.visibility = ProgressBar.GONE
                    Log.d("CreateRoutineFragment2", "Error creating routine: ${result.exception.message}")
                    guardyAlertDialog.showErrorMessage("Error", "La rutina no se pudo crear.",requireContext())

                }
                is GuardyTransactionResult.UserError -> TODO()
            }
        }
    }


    private fun goToAllRoutines(){
        val action = RoutineCreateFragment2Directions.actionNavigationRoutineCreate2ToNavigationRoutines()
        findNavController().navigate(action)
    }

    fun returnToRoutineCreateFragment1(){
        viewModel.deletePartialRoutine()
        findNavController().navigateUp()
    }

}