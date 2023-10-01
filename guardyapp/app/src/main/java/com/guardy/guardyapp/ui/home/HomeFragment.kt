package com.guardy.guardyapp.ui.home

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.transition.MaterialSharedAxis
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentHomeBinding
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.security.PublicKeyRequest
import com.guardy.guardyapp.security.KeystoreUtils
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import com.guardy.guardyapp.ui.routines.RoutinesViewModel
import com.guardy.guardyapp.ui.routines.RoutinesViewModelFactory
import com.guardy.guardyapp.ui.routines.recyclerview.RoutineAdapter
import kotlinx.coroutines.launch


class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by activityViewModels()

    private val routinesViewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }

    private val contactsViewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enterTransition = MaterialSharedAxis(MaterialSharedAxis.X, true)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        /**
         * TODO -> A REVISAR
         */
        contactsViewModel.loadContacts()

        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d("HomeFragment", "onViewCreated")

        // If token is not valid, go to login screen
        if (!TokenManager.tokenIsValid()) {
            Log.d("HomeFragment", "Token is not valid")
            findNavController().navigate(R.id.action_navigation_home_to_navigation_login)
        }


        routinesViewModel.getAllActiveAlarms().asLiveData().observe(viewLifecycleOwner) { alarms ->
            if (alarms.isNotEmpty()) {
                // Go to activated routine screen, pass alarm and routine as argument
                val alarm = alarms[0]
                Log.d("HomeFragment", "Alarm activated found: $alarm")
                val action = HomeFragmentDirections.actionNavigationHomeToNavigationRoutineActivated(alarms[0].routineId, alarms[0].alarmId)
                this.findNavController().navigate(action)

            }
        }

        /**
         * CODIGO PARA RECYCLER VIEW DEL GRID
         */
        val adapter = RoutineAdapter(true) {
            val action = HomeFragmentDirections.actionNavigationHomeToNavigationRoutineDetail(it.routineId)
            this.findNavController().navigate(action)
        }

        binding.recyclerViewFavouritesRoutines.layoutManager = GridLayoutManager(this.context,3)
        binding.recyclerViewFavouritesRoutines.adapter = adapter

        routinesViewModel.allFavouritesRoutines.observe(this.viewLifecycleOwner) { routines ->
            routines.let {
                adapter.submitList(it)
            }
        }
        /**
         */

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            homeViewModel = viewModel
            homeFragment = this@HomeFragment
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun goToViewAllRoutines(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_navigation_routines)
    }

    fun dummyAction(){
        Log.d("HomeFragment", "dummyAction")
        viewModel.viewModelScope.launch{
            val userId = TokenManager.getUserId()
            Log.d("LoginViewModel", "Checking if key pair exists for user $userId")
            if (!KeystoreUtils.keyPairExists(userId)) {
                Log.d("LoginViewModel", "Generating key pair for user $userId")
                KeystoreUtils.generateKeyPair(userId)
            }
            val publicKey = KeystoreUtils.loadKeyPair(userId)?.certificate?.publicKey
                ?: throw Exception("Failed to load public key")
            Log.d("LoginViewModel", "Public key: $publicKey") // TODO: remove this, only for debugging

            val s = KeystoreUtils.publicKeyToBase64(publicKey)
            val request = PublicKeyRequest(s)
            val response = ServerApi.retrofitService.putPublicKey("Bearer ${TokenManager.getToken().toString()}", request)

            Log.d("LoginViewModel", "Response: $response")


        }

    }

    fun goToCreateRoutines(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_navigation_routine_create)
    }
    fun viewMap(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_notificationAlertMapFragment)
    }
}