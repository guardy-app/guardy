package com.guardy.guardyapp.ui.notifications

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
import android.widget.ProgressBar
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.transition.MaterialFadeThrough
import com.google.android.material.transition.MaterialSharedAxis
import com.guardy.guardyapp.MainActivity
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentNotificationsBinding
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import com.guardy.guardyapp.ui.home.HomeFragmentDirections
import com.guardy.guardyapp.ui.menu.SendSuggestionDialog
import com.guardy.guardyapp.ui.menu.SubtleNotificationDialog
import kotlinx.coroutines.launch

class NotificationsFragment : Fragment() {

    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!

    private val notificationsViewModel: NotificationsViewModel by activityViewModels()

    private lateinit var notificationAdapter: NotificationAdapter

    private val contactsViewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    override fun onStart() {
        super.onStart()
        Log.d("NotificationsFragment", "onStart")
        // Desactivar barra de navegación y boton de atras
        val ac = activity as MainActivity
        ac.dontShowBackIcon(false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enterTransition = MaterialFadeThrough()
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
                showLogoutDialog()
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
        _binding = FragmentNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize Adapter
        // Initialize Adapter with lambda functions for click handling
        notificationAdapter = NotificationAdapter(
            emptyList(),
            onAlertClicked = { alert ->
                val action = NotificationsFragmentDirections.actionNavigationNotificationsToNavigationNotificationDetail(alert.alarmId)
                this.findNavController().navigate(action)
            },
            onAcceptClicked = { friendRequest ->
                // Launch a coroutine to execute suspend functions
                notificationsViewModel.viewModelScope.launch {
                    contactsViewModel.acceptContact(friendRequest)
                    // Fetch notifications again to update the UI
                    notificationsViewModel.fetchNotifications()
                }
            },

            onDeclineClicked = { friendRequest ->
                // Launch a coroutine to execute suspend functions
                notificationsViewModel.viewModelScope.launch {
                    contactsViewModel.declineContact(friendRequest)
                    // Fetch notifications again to update the UI
                    notificationsViewModel.fetchNotifications()
                }
            }
        )

        // Observe friendship status changes
        contactsViewModel.saveFriendshipStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    Log.d("NotificationsFragment", "DEBUG: Operation successful")
                }
                is GuardyTransactionResult.Error -> {
                    Toast.makeText(context, "Operacion fallida: ${result.exception.message}", Toast.LENGTH_SHORT).show()
                }
                else -> {
                    Toast.makeText(context, "Operacion fallida", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val progressBar: ProgressBar = view.findViewById(R.id.progress_bar)
        progressBar.visibility = View.GONE

        // Observe notificationStatus LiveData
        notificationsViewModel.notificationStatus.observe(viewLifecycleOwner) { status ->
            when (status) {
                is GuardyTransactionResult.Loading -> {
                    // Show the ProgressBar
                    progressBar.visibility = View.VISIBLE
                }
                is GuardyTransactionResult.Success -> {
                    // Hide the ProgressBar
                    progressBar.visibility = View.GONE
                }
                is GuardyTransactionResult.Error -> {
                    // Hide the ProgressBar and show an error Toast
                    progressBar.visibility = View.GONE
                    Toast.makeText(context, "An error occurred: ${status.exception.message}", Toast.LENGTH_LONG).show()
                }
                else -> {
                    // Hide the ProgressBar and show an error Toast
                    progressBar.visibility = View.GONE
                    Toast.makeText(context, "An error occurred: Unknown error", Toast.LENGTH_LONG).show()
                }
            }
        }

        binding.recyclerViewNotifications.layoutManager = LinearLayoutManager(context)
        binding.recyclerViewNotifications.adapter = notificationAdapter
        binding.recyclerViewNotifications.post { startPostponedEnterTransition() }

        // Observe LiveData
        notificationsViewModel.notificationItems.observe(viewLifecycleOwner) { items ->
            notificationAdapter.updateItems(items)

            // Show "No notifications" text if there are no items
            if (items.isEmpty()) {
                binding.emptyTextView.visibility = View.VISIBLE
                binding.recyclerViewNotifications.visibility = View.GONE
            } else {
                binding.emptyTextView.visibility = View.GONE
                binding.recyclerViewNotifications.visibility = View.VISIBLE
            }

        }

        notificationsViewModel.fetchNotifications()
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

    fun showLogoutDialog() {
        var alertDialog: AlertDialog?
        alertDialog = AlertDialog.Builder(context)
            .setTitle("Cerrar Sesión")
            .setMessage("¿Estás seguro de que deseas cerrar sesión?")
            .setPositiveButton("Cerrar Sesión") { dialog, _ ->
                exitSession()
                dialog.dismiss()
                alertDialog = null // Destruye el diálogo después de aceptar
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
                alertDialog = null // Destruye el diálogo después de aceptar
            }
            .create()

        alertDialog?.show()
    }

    private fun exitSession(){
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        val action = NotificationsFragmentDirections.actionNavigationNotificationsToNavigationLogin()
        findNavController().navigate(action)
    }

    fun goToSendSuggestion() {
        val sendSuggestionDialog = SendSuggestionDialog()
        sendSuggestionDialog.show(childFragmentManager, "sendSuggestionDialog")
    }

    fun goToSubtleNotification() {
        val subtleNotificationDialog = SubtleNotificationDialog()
        subtleNotificationDialog.show(childFragmentManager, "subtleNotificationDialog")
    }

}