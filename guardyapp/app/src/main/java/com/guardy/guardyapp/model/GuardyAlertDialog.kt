package com.guardy.guardyapp.model

import android.app.AlertDialog
import android.content.Context
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment.Companion.findNavController
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.TokenManager

class GuardyAlertDialog {

    private var alertDialog: AlertDialog? = null
    fun showErrorMessage(title: String, errorMessage: String, context: Context) {
        if (alertDialog == null) {
            alertDialog = AlertDialog.Builder(context)
                .setTitle(title)
                .setMessage(errorMessage)
                .setCancelable(false) // Evita que el diálogo se cierre al tocar fuera del área del diálogo
                .setPositiveButton("Aceptar") { dialog, _ ->
                    dialog.dismiss()
                    alertDialog = null // Destruye el diálogo después de aceptar
                }
                .create()

            alertDialog?.show()
        }
    }

    fun showTokenExpiredMessage(title: String, errorMessage: String, context: Context, navController: NavController) {
        if (alertDialog == null) {
            alertDialog = AlertDialog.Builder(context)
                .setTitle(title)
                .setMessage(errorMessage)
                .setPositiveButton("Aceptar") { dialog, _ ->
                    dialog.dismiss()
                    alertDialog = null // Destruye el diálogo después de aceptar
                    exitSession(navController)
                }
                .create()

            alertDialog?.show()
        }
    }

    private fun exitSession(navController: NavController){
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        navController.popBackStack(navController.graph.startDestinationId, false)
        navController.navigate(R.id.navigation_login)
    }


}