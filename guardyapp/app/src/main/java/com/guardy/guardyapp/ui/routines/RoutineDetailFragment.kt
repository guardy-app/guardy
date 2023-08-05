package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentRoutineDetailBinding
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.ui.signup.SignUpResult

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


        /**
        ** ESTO LO HAGO PARA VER COMO FUNCIONA EL DISPARO, SI DA BIEN O MAL
         */
        viewModel.signUpResult.observe(viewLifecycleOwner) { signUpResult ->
            when (signUpResult) {
                is SignUpResult.Success -> {
                    // El registro fue exitoso
                    // Realiza las acciones necesarias, como mostrar un mensaje de éxito o navegar a la siguiente pantalla
                    Toast.makeText(requireContext(), "Disparo exitoso", Toast.LENGTH_SHORT).show()
                }

                is SignUpResult.Error -> {
                    // El registro falló
                    // Muestra un mensaje de error o realiza las acciones necesarias
                    Toast.makeText(requireContext(), signUpResult.message, Toast.LENGTH_SHORT)
                        .show()
                }
            }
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