package com.guardy.guardyapp.ui.routineCreation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.guardy.guardyapp.databinding.FragmentCreateRoutineBinding
import com.guardy.guardyapp.model.Routine


class CreateRoutineFragment : Fragment() {
    private var _binding: FragmentCreateRoutineBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!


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
        binding.buttonSave.setOnClickListener {saveRoutine()}
        binding.buttonStartRouting.setOnClickListener {startRoutine()}

    }

    private fun saveRoutine(){
        // TODO
    }

    private fun startRoutine(){
        // TODO
    }
}