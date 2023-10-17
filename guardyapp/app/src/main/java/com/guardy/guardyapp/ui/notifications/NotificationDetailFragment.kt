package com.guardy.guardyapp.ui.notifications

import android.app.Dialog
import android.app.DownloadManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Base64
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.databinding.ActivityImageDetailBinding
import com.guardy.guardyapp.databinding.FragmentNotificationAlertDetailBinding
import com.guardy.guardyapp.model.AlarmStatus
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.NotificationItem
import com.guardy.guardyapp.ui.routines.recyclerview.FileAdapter
import com.guardy.guardyapp.ui.routines.recyclerview.FileTypeAdapter
import com.guardy.guardyapp.utils.TimeFormatterUtil
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class NotificationDetailFragment : Fragment() {
    private lateinit var alert: NotificationItem.Alert
    private val navigationArgs: NotificationDetailFragmentArgs by navArgs()

    private val notificationsViewModel: NotificationsViewModel by activityViewModels()

    private var _binding: FragmentNotificationAlertDetailBinding? = null
    private val binding get() = _binding!!

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationAlertDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val id = navigationArgs.notificationId

        Log.d("NotificationDetailFragment", "onViewCreated, notificationId: $id")
        alert = notificationsViewModel.getAlertById(id)!!


        // Crear la instancia del adaptador
        val adapter = alert.routineSensibleData?.files?.let { FileAdapter(it.toMutableList(),FileTypeAdapter.ALARMA_RECIBIDA, null,
            onExpandClicked = { fileData ->
            // Esta es la función que se ejecutará cuando se haga clic en el botón de expansión
            // Realiza la lógica para expandir la imagen en pantalla completa
            expandImage(fileData) },
            onDownloadClicked = { fileData ->
                // Esta es la función que se ejecutará cuando se haga clic en el botón de expansión
                // Realiza la lógica para expandir la imagen en pantalla completa
                downloadFile(fileData) }) }

        val recyclerView = binding.recyclerView
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter // Usar la instancia del adaptador


        bind(alert)

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            notificationDetailFragment = this@NotificationDetailFragment
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun bind(alert: NotificationItem.Alert) {
        binding.apply {
            textAlertUsername.text = getString(R.string.alert_username_format, alert.routineUserName, alert.routineUserLastName)
            textAlertUserEmail.text = alert.routineUserEmail


            textAlertName.text = alert.routineName
            alertActivationTime.text = TimeFormatterUtil.convertTimestampToUserTimezone(alert.executionTime)

            alertActivationType.text = when (alert.alarmStatus) {
                AlarmStatus.ACTIVE -> getString(R.string.alert_status_active)
                AlarmStatus.CANCELED -> getString(R.string.alert_status_canceled)
                AlarmStatus.MANUALLY_TRIGGERED -> getString(R.string.alert_status_manually_triggered)
                AlarmStatus.TIME_TRIGGERED -> getString(R.string.alert_status_time_triggered)
                AlarmStatus.LOCATION_TRIGGERED -> getString(R.string.alert_status_location_triggered)
                AlarmStatus.SOLVED -> getString(R.string.alert_status_solved)
            }

            if (alert.routineSensibleData == null) {
                binding.detailsGroup.visibility = View.GONE
                binding.decryptingError.visibility = View.VISIBLE
                return
            }

            alertSpecificDetailsText.text = alert.routineSensibleData?.description

        }

        binding.showMapButton.setOnClickListener {
            // navigate to map fragment, send alarm id as parameter
            val action = NotificationDetailFragmentDirections.actionNavigationNotificationDetailToNotificationAlertMapFragment(alert.alarmId)
            this.findNavController().navigate(action)
        }

        binding.showTimeline.setOnClickListener {
            // navigate to timeline fragment, send alarm id as parameter
            val action = NotificationDetailFragmentDirections.actionNavigationNotificationDetailToTimelineFragment(alert.alarmId)
            this.findNavController().navigate(action)
        }

    }

    // Agrega esta función para expandir la imagen
    private fun expandImage(fileData: FileData) {
        val imageBytes = Base64.decode(fileData.fileBytesBase64, Base64.DEFAULT)

        // Convierte los bytes de la imagen en un bitmap
        val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)

        // Crear una vista de diálogo personalizada
        val dialogView = ActivityImageDetailBinding.inflate(LayoutInflater.from(requireContext()))
        val dialog = Dialog(requireContext())
        dialog.setContentView(dialogView.root)

        // Configura el tamaño de la ventana emergente
        val layoutParams = WindowManager.LayoutParams()
        layoutParams.copyFrom(dialog.window?.attributes)
        layoutParams.width = WindowManager.LayoutParams.MATCH_PARENT  // Ajusta el ancho
        layoutParams.height = WindowManager.LayoutParams.MATCH_PARENT // Ajusta la altura
        dialog.window?.attributes = layoutParams

        // Configura el botón de cierre
        dialogView.closeButton.setOnClickListener {
            // Cierra el diálogo
            dialog.dismiss()
        }

        // Establece la imagen en la vista de diálogo
        dialogView.imageView.setImageBitmap(bitmap)

        // Muestra el diálogo
        dialog.show()
    }
    private fun downloadFile(fileData: FileData) {
        val decodedBytes = Base64.decode(fileData.fileBytesBase64, Base64.DEFAULT)
        val fileName = fileData.fileName

        // Extraer la extensión del nombre del archivo
        val fileExtension = fileName.substringAfterLast(".", "")
        val validFileExtension = if (fileExtension.isNotEmpty()) ".$fileExtension" else ""

        val directory = Environment.DIRECTORY_DOWNLOADS
        val path = Environment.getExternalStoragePublicDirectory(directory)
        val file = File(path, fileName)

        if (file.exists()) {
            // Si el archivo ya existe, muestra un diálogo y no continúes con la descarga
            guardyAlertDialog.showErrorMessage("Aviso","Ya tienes el archivo descargado en tu celular.",requireContext())
            return
        }

        try {
            val fileWithExtension = File(path, fileName + validFileExtension)
            FileOutputStream(fileWithExtension).use { fileOutputStream ->
                fileOutputStream.write(decodedBytes)
                fileOutputStream.close()
                guardyAlertDialog.showErrorMessage("Aviso","Archivo descargado con éxito en la carpeta 'Descargas'.",requireContext())
            }
        } catch (e: IOException) {
            guardyAlertDialog.showErrorMessage("Error","El archivo no se pudo descargar.",requireContext())
            e.printStackTrace()
        }
    }




}