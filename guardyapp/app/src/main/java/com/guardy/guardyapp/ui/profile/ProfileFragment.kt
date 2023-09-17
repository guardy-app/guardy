package com.guardy.guardyapp.ui.profile

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentProfileBinding
import com.guardy.guardyapp.databinding.FragmentRoutineDetailBinding
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.User
import com.guardy.guardyapp.ui.routines.RoutineDetailFragmentArgs
import com.guardy.guardyapp.ui.routines.RoutinesViewModel
import com.guardy.guardyapp.ui.routines.RoutinesViewModelFactory

class ProfileFragment : Fragment() {

    lateinit var user: User

    private val viewModel: ProfileViewModel by activityViewModels {
        ProfileViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.userDao()
        )
    }

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.getUserById(TokenManager.getUserId()).asLiveData().observe(this.viewLifecycleOwner) { selectedItem ->
            if (selectedItem != null) {
                user = selectedItem
                bind(user)
            }
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            profileFragment = this@ProfileFragment
        }

    }

    private fun bind(user: User) {
        binding.apply {
            userName.text = user.name
            userLastname.text = user.lastName
            //userAge.text = user.age.toString()
            userMail.text = user.mail
        }
    }

    fun exitSession(){
        viewModel.logout()
        findNavController().navigate(R.id.action_navigation_profile_to_navigation_login)
    }

    fun showLogoutDialog() {
        val builder: AlertDialog.Builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Cerrar Sesión")
        builder.setMessage("¿Estás seguro de que deseas cerrar sesión?")
        builder.setPositiveButton("Cerrar Sesión") { dialog, which ->
            exitSession()}
        builder.setNegativeButton("Cancelar") { dialog, which -> dialog.dismiss() }
        builder.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}