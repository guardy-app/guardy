package com.guardy.guardyapp.ui.home

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentHomeBinding
import com.guardy.guardyapp.ui.menu.SendSuggestionDialog
import com.guardy.guardyapp.ui.menu.SubtleNotificationDialog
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

    override fun onStart() {
        super.onStart()
        Log.d("HomeFragment", "onStart")
        // Desactivar barra de navegación y boton de atras
        val ac = activity as MainActivity
        ac.dontShowBackIcon(false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.settings_menu, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                requestPin()
                true
            }
            R.id.action_change_pin -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                changePinDialog()
                true
            }
            R.id.action_send_suggestion -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                goToSendSuggestion()
                true
            }
            R.id.action_subtle_notification -> {
                // Maneja la selección del ícono de configuración aquí
                // Puedes abrir la pantalla de configuración u realizar otra acción
                goToSubtleNotification()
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
            return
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

            if (routines.isNotEmpty()) {
                binding.emptyView.visibility = View.GONE
            } else {
                binding.emptyView.visibility = View.VISIBLE
            }
        }
        /**
         */

        /**
         * CODIGO PARA RECYCLER VIEW DE TODAS LAS RUTINAS
         */

        val adapterAllRoutines = RoutineAdapter(false) {
            val action = HomeFragmentDirections.actionNavigationHomeToNavigationRoutineDetail(it.routineId)
            this.findNavController().navigate(action)
        }

        binding.recyclerViewAllRoutines.layoutManager = LinearLayoutManager(this.context)
        binding.recyclerViewAllRoutines.adapter = adapterAllRoutines

        routinesViewModel.allRoutines.observe(this.viewLifecycleOwner) { routines ->
            routines.let {
                adapterAllRoutines.submitList(it)
            }

            if (routines.isNotEmpty()) {
                binding.emptyView2.visibility = View.GONE
            } else {
                binding.emptyView2.visibility = View.VISIBLE
            }
        }
        /**
         */

        /**
         * Esto es para el filtrado de rutinas
         */
        binding.searchRoutines.queryHint = "Buscar..."
        binding.searchRoutines.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                if (newText.isNullOrEmpty()) {
                    adapterAllRoutines.submitList(routinesViewModel.allRoutines.value)
                } else {
                    val filteredList = routinesViewModel.allRoutines.value?.filter { routine ->
                        routine.name.contains(newText, ignoreCase = true)
                    }
                    adapterAllRoutines.submitList(filteredList)
                }
                return true
            }
        })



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

    fun expandSearchView(view: View) {
        val searchView = view.findViewById<SearchView>(R.id.searchRoutines)
        searchView.isIconified = false
    }

    fun goToCreateRoutines(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_navigation_routine_create)
    }

    fun viewMap(){
        val navController = findNavController()
        navController.navigate(R.id.action_navigation_home_to_notificationAlertMapFragment)
    }

    fun requestPin() {
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.dialog_request_pin, null)
        val pinRequest: EditText = view.findViewById(R.id.PinEditText)
        var alertDialog: AlertDialog? = AlertDialog.Builder(context)
            .setTitle("Ingresá tu PIN")
            .setView(view)
            .setPositiveButton("Aceptar") { dialog, _ ->
                val enteredPin = pinRequest.text.toString().trim()
                val sharedPreferences = requireContext().getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE)
                val savedPIN = sharedPreferences.getString("pin", "")

                if(enteredPin != savedPIN){
                    Toast.makeText(requireContext(), "Pin incorrecto. Volvé a intentarlo", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                else {
                    dialog.dismiss()
                    exitSession()
                }
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
        alertDialog?.show()
    }

    fun changePinDialog() {
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.dialog_change_pin, null)
        val newPIN: EditText = view.findViewById(R.id.newPinEditText)
        val newPIN2: EditText = view.findViewById(R.id.newPin2EditText)

        val alertDialog = AlertDialog.Builder(context)
            .setTitle("Cambiar PIN")
            .setMessage("Ingrese un pin de 4 dígitos")
            .setView(view)
            .setPositiveButton("Aceptar") { dialog, _ ->
                val pin1 = newPIN.text.toString().trim()
                val pin2 = newPIN2.text.toString().trim()

                if (pin1 != pin2) {
                    Toast.makeText(context, "Los PINs no coinciden, intente de nuevo.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (pin1.length != 4) {
                    Toast.makeText(context, "El PIN debe tener 4 dígitos.", Toast.LENGTH_SHORT)
                        .show()
                    return@setPositiveButton
                }
                val sharedPreferences =
                    requireContext().getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE)
                val editor = sharedPreferences?.edit()
                editor?.putString("pin", pin1)
                editor?.apply()
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        alertDialog.show()
    }

    fun goToSendSuggestion() {
        val sendSuggestionDialog = SendSuggestionDialog()
        sendSuggestionDialog.show(childFragmentManager, "sendSuggestionDialog")
    }

    fun goToSubtleNotification() {
        val subtleNotificationDialog = SubtleNotificationDialog()
        subtleNotificationDialog.show(childFragmentManager, "subtleNotificationDialog")
    }

    private fun exitSession(){
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        val action = HomeFragmentDirections.actionNavigationHomeToNavigationLogin()
        findNavController().navigate(action)
    }
}