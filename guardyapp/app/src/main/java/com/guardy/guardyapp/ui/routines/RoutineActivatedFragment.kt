package com.guardy.guardyapp.ui.routines

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentRoutineActivatedBinding

class RoutineActivatedFragment : Fragment() {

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

}