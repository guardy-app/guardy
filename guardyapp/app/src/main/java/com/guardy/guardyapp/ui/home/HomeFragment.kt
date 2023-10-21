package com.guardy.guardyapp.ui.home

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.transition.MaterialSharedAxis
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentHomeBinding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import com.guardy.guardyapp.ui.routines.RoutinesViewModel
import com.guardy.guardyapp.ui.routines.RoutinesViewModelFactory
import com.guardy.guardyapp.ui.routines.recyclerview.RoutineAdapter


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

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

    override fun onStart() {
        super.onStart()
        Log.d("HomeFragment", "onStart")
        // Desactivar barra de navegación y boton de atras
        val ac = activity as MainActivity
        ac.dontShowBackIcon(false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enterTransition = MaterialSharedAxis(MaterialSharedAxis.X, true)
        setHasOptionsMenu(true)
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.settings_menu, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_menu -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                goToMenu()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d("HomeFragment", "onViewCreated")

        // If token is not valid, go to login screen
        if (!TokenManager.tokenIsValid()) {
            Log.d("HomeFragment", "Token is not valid")
            findNavController().navigate(R.id.action_navigation_home_to_navigation_login)
        }

        /**
         * es necesario para que en el detalle de la rutina figure el contacto
         * TODO -> A REVISAR
         */
        TokenManager.isTokenValid.observe(viewLifecycleOwner) { tokenIsValid ->
            if (tokenIsValid) {
                contactsViewModel.loadContacts()
            } else{
                exitSession()
            }
        }

        routinesViewModel.getAllActiveAlarms().asLiveData().observe(viewLifecycleOwner) { alarms ->
            if (alarms.isNotEmpty()) {
                Log.d("HomeFragment", "GetAllActiveAlarms is not empty")

                // Go to activated routine screen, pass alarm and routine as argument
                val alarm = alarms[0]

                if (alarm.isTriggered()){
                    Log.d("HomeFragment", "Alarm is triggered")
                    val action = HomeFragmentDirections.actionNavigationHomeToRoutinePostActivated(alarms[0].alarmId, alarms[0].routineId)
                    this.findNavController().navigate(action)
                    return@observe
                }

                if (alarm.isActive()){
                    Log.d("HomeFragment", "Alarm is active")
                    val action = HomeFragmentDirections.actionNavigationHomeToNavigationRoutineActivated(alarms[0].routineId, alarms[0].alarmId)
                    this.findNavController().navigate(action)
                    return@observe
                }

                Log.d("HomeFragment", "ERROR? Alarm is not triggered or active")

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

    private fun exitSession(){
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        guardyAlertDialog.showErrorMessage("Sesión expirada","Se ha vencido la sesión, por favor inicie sesión nuevamente", requireContext())
        val navController = findNavController()
        navController.popBackStack(navController.graph.startDestinationId, false)
        navController.navigate(R.id.navigation_login)
    }

    fun goToViewAllRoutines(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_navigation_routines)
    }

    fun dummyAction(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_timelineFragment)
    }

    fun goToCreateRoutines(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_navigation_routine_create)
    }

    fun goToMenu(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_navigation_menu)
    }
    fun viewMap(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_notificationAlertMapFragment)
    }
}