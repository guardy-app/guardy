package com.guardy.guardyapp.model

import android.app.AlertDialog
import android.content.Context

class GuardyAlertDialog {

    private var alertDialog: AlertDialog? = null
    fun showErrorMessage(title: String, errorMessage: String, context: Context) {
        if (alertDialog == null) {
            alertDialog = AlertDialog.Builder(context)
                .setTitle(title)
                .setMessage(errorMessage)
                .setPositiveButton("Aceptar") { dialog, _ ->
                    dialog.dismiss()
                    alertDialog = null // Destruye el diálogo después de aceptar
                }
                .create()

            alertDialog?.show()
        }
    }


}