package com.guardy.guardyapp.ui.menu

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.util.Log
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
    }

    fun showLogoutDialog() {
        var alertDialog: AlertDialog?
        alertDialog = AlertDialog.Builder(context)
            .setTitle("Cerrar Sesión")
            .setMessage("¿Estás segura/a de que desea cerrar sesión?")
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
        val action = MenuFragmentDirections.actionNavigationSettingsToNavigationLogin()
        findNavController().navigate(action)
    }

    private fun expiredSession(){
        guardyAlertDialog.showErrorMessage("Error","Se te ha vencido la sesión, por favor iniciá sesión nuevamente", requireContext())
        TokenManager.saveToken("")
        val navController = findNavController()
        navController.popBackStack(navController.graph.startDestinationId, false)
        navController.navigate(R.id.navigation_login)
    }

}