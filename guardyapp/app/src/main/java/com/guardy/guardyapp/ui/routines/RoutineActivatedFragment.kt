package com.guardy.guardyapp.ui.routines

import androidx.lifecycle.ViewModelProvider
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.navigation.Navigation.findNavController
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentRoutineActivatedBinding
import com.guardy.guardyapp.databinding.FragmentRoutineCreateBinding

class RoutineActivatedFragment : Fragment() {
    private var _binding: FragmentRoutineActivatedBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!


    private lateinit var viewModel: RoutineActivatedViewModel

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentRoutineActivatedBinding.inflate(inflater, container, false)
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineActivatedFragment = this@RoutineActivatedFragment
        }
    }
    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel = ViewModelProvider(this).get(RoutineActivatedViewModel::class.java)
        // TODO: Use the ViewModel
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}