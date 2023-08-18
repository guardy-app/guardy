package com.guardy.guardyapp.ui.routines

import android.app.AlertDialog
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentRoutineActivatedBinding
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.model.routine.StateType

class RoutineActivatedFragment : Fragment() {

    lateinit var routine: Routine
    private val navigationArgs: RoutineDetailFragmentArgs by navArgs()

    private var _binding: FragmentRoutineActivatedBinding? = null
    private val binding get() = _binding!!

    private val routinesViewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).routineRoomDatabase.routineDao()
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutineActivatedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        /*
        val id = navigationArgs.routineId

        routinesViewModel.getRoutineById(id).asLiveData().observe(this.viewLifecycleOwner) { selectedItem ->
            routine = selectedItem
        }
         */

        binding?.apply {
            lifecycleOwner = viewLifecycleOwner
            routineActivatedViewModel = routinesViewModel
            routineActivatedFragment = this@RoutineActivatedFragment
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun desactiveAlarm(){
        if(!routineIsDesactivated()){
            var desactiveRoutine = routinesViewModel.desactiveAlarm(routine)

            if(desactiveRoutine){
                goToHome()
                showErrorMessage("Aviso","Rutina ${routine.name} desactivada.")
            }
            else
                showErrorMessage("Error","La rutina ${routine.name} no se pudo desactivar.")
        } else
            showErrorMessage("Aviso","La rutina ya está desactivada.")
    }

    private fun routineIsDesactivated() : Boolean{
        return routine.state.stateType == StateType.DESACTIVATED
    }

    fun showDetailRoutine(){
        //val action = RoutineActivatedFragmentDirections.actionNavigationRoutineActivatedToNavigationRoutineDetail(idRoutine)
        //findNavController().navigate(action)
    }

    fun triggerAlarm(){
        //cambiar el estado de la alarma
        Toast.makeText(requireContext(), "Alarma disparada", Toast.LENGTH_SHORT).show()
    }

    fun stopAlarm(){
        //cambiar el estado de la alarma
        Toast.makeText(requireContext(), "Alarma desactivada", Toast.LENGTH_SHORT).show()
    }

    fun showAllRoutines(){
        val action = RoutineActivatedFragmentDirections.actionNavigationRoutineActivatedToNavigationRoutines()
        findNavController().navigate(action)
    }

    fun goToHome(){
        val action = RoutineActivatedFragmentDirections.actionNavigationRoutineActivatedToNavigationHome()
        findNavController().navigate(action)
    }

    private fun showErrorMessage(title : String, errorMessage: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(errorMessage)
            .setPositiveButton("Aceptar", null)
            .show()
    }

}