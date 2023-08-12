package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentRoutineCreateBinding
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.model.routine.TriggerType


class RoutineCreateFragment : Fragment() {
    private var _binding: FragmentRoutineCreateBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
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
        // Inflate the layout for this fragment
        _binding = FragmentRoutineCreateBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


        /**
         ** ESTO LO HAGO PARA VER COMO FUNCIONA EL DISPARO, SI DA BIEN O MAL
         */
        viewModel.routineCreateResult.observe(viewLifecycleOwner) { routineResult ->
            when (routineResult) {
                is RoutineCreateResult.Success -> {
                    // Realiza las acciones necesarias, como mostrar un mensaje de éxito o navegar a la siguiente pantalla
                    goToAllRoutines()
                    Toast.makeText(requireContext(), "Creación exitosa", Toast.LENGTH_SHORT).show()
                    viewModel.resetRoutineCreateResult()
                }

                is RoutineCreateResult.Error -> {
                    // El registro falló
                    // Muestra un mensaje de error o realiza las acciones necesarias
                    Toast.makeText(requireContext(), routineResult.message, Toast.LENGTH_SHORT)
                        .show()
                    viewModel.resetRoutineCreateResult()
                }
            }
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineCreateFragment = this@RoutineCreateFragment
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

            val routine = Routine("", routineName.toString(), designatedContact.toString(), alarm, textShared.toString(), binding.timePicker.hour * 60 + binding.timePicker.minute)
            Log.d("CreateRoutineFragment", "New routine created: $routine")

            viewModel.addRoutine(routine)
        }
    }

    private fun goToAllRoutines(){
        val action = RoutineCreateFragmentDirections.actionNavigationRoutineCreateToNavigationRoutines()
        findNavController().navigate(action)
    }
    fun cancelButtonPressed(){
        // navigate to routines fragment
        val action =
            RoutineCreateFragmentDirections.actionNavigationRoutineCreateToNavigationRoutines()
        findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }



}