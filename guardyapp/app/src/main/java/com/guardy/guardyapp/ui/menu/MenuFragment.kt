package com.guardy.guardyapp.ui.menu

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.databinding.FragmentMenuBinding
import com.guardy.guardyapp.model.GuardyAlertDialog

class MenuFragment : Fragment() {
    private var _binding: FragmentMenuBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MenuViewModel by viewModels()

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMenuBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            menuFragment = this@MenuFragment
        }

        viewModel.result.observe(viewLifecycleOwner) {
            when (it) {
                is GuardyTransactionResult.Success -> {
                    Toast.makeText(context, it.data, Toast.LENGTH_SHORT).show()
                }

                is GuardyTransactionResult.UserError -> {
                    guardyAlertDialog.showErrorMessage("Error", it.reason, requireContext())
                }

                is GuardyTransactionResult.Error -> {
                    guardyAlertDialog.showErrorMessage("Error", "No se pudo actualizar el PIN en el servidor", requireContext())
                }

                else -> {
                    Toast.makeText(context, "Error desconocido", Toast.LENGTH_SHORT).show()
                }
            }
        }

        TokenManager.isTokenValid.observe(viewLifecycleOwner) { tokenIsValid ->
            if (!tokenIsValid) {
                exitSessionExpired()
            }
        }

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

    fun changePinDialog() {
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.dialog_change_pin, null)
        val newPIN: EditText = view.findViewById(R.id.newPinEditText)
        val newPIN2: EditText = view.findViewById(R.id.newPin2EditText)

        val alertDialog = AlertDialog.Builder(context)
            .setTitle("Configurar PIN")
            .setView(view)
            .setPositiveButton("Aceptar") { dialog, _ ->
                val pin1 = newPIN.text.toString().trim()
                val pin2 = newPIN2.text.toString().trim()

                if(!pin1.equals(pin2)){
                    Toast.makeText(context, "Los PINs no coinciden!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if(pin1.length != 4){
                    Toast.makeText(context, "El PIN debe tener 4 dígitos!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                viewModel.updatePin(pin1)
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        alertDialog.show()
    }

    private fun exitSession(){
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        val action = MenuFragmentDirections.actionNavigationSettingsToNavigationLogin()
        findNavController().navigate(action)
    }

    private fun exitSessionExpired(){
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        guardyAlertDialog.showErrorMessage("Sesión expirada","Se ha vencido la sesión, por favor inicie sesión nuevamente", requireContext())
        val navController = findNavController()
        navController.popBackStack(navController.graph.startDestinationId, false)
        navController.navigate(R.id.navigation_login)
    }

    private fun expiredSession(){
        guardyAlertDialog.showErrorMessage("Error","Se ha vencido la sesión, por favor inicie sesión nuevamente", requireContext())
        TokenManager.saveToken("")
        val navController = findNavController()
        navController.popBackStack(navController.graph.startDestinationId, false)
        navController.navigate(R.id.navigation_login)
    }

}