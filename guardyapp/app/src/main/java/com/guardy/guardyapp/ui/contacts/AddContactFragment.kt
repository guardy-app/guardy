package com.guardy.guardyapp.ui.contacts

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.databinding.FragmentAddContactBinding
import com.guardy.guardyapp.databinding.FragmentRoutinesBinding
import com.guardy.guardyapp.ui.routines.RoutinesFragmentDirections
import com.guardy.guardyapp.ui.routines.recyclerview.RoutineAdapter

class AddContactFragment  : Fragment(){

    private val viewModel: ContactsViewModel by activityViewModels()

    private var _binding: FragmentAddContactBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddContactBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            addContactFragment = this@AddContactFragment
            addContactViewModel = viewModel
        }
    }

}