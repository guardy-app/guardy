package com.guardy.guardyapp.ui.contacts

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.databinding.FragmentAddContactBinding
import com.guardy.guardyapp.databinding.FragmentRoutinesBinding
import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.model.routine.TriggerType
import com.guardy.guardyapp.ui.routines.RoutineResult
import com.guardy.guardyapp.ui.routines.RoutinesFragmentDirections
import com.guardy.guardyapp.ui.routines.RoutinesViewModel
import com.guardy.guardyapp.ui.routines.RoutinesViewModelFactory
import com.guardy.guardyapp.ui.routines.recyclerview.RoutineAdapter

class AddContactFragment  : Fragment(){

    private val viewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).contactDatabase.contactDao()
        )
    }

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

        viewModel.contactResult.observe(viewLifecycleOwner) { contactResult ->
            when (contactResult) {
                is ContactResult.Success -> {
                    // Realiza las acciones necesarias, como mostrar un mensaje de éxito o navegar a la siguiente pantalla
                    Toast.makeText(requireContext(), "Solicitud enviada", Toast.LENGTH_SHORT).show()
                    viewModel.resetContactResult()
                }

                is ContactResult.Error -> {
                    // El registro falló
                    // Muestra un mensaje de error o realiza las acciones necesarias
                    Toast.makeText(requireContext(), contactResult.message, Toast.LENGTH_SHORT)
                        .show()
                    viewModel.resetContactResult()
                }
            }
        }


        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            addContactFragment = this@AddContactFragment
            addContactViewModel = viewModel
        }
    }

    fun addContact(){
        viewModel.addContact(binding.emailAdded.text.toString())
    }

}