package com.guardy.guardyapp.ui.notifications

import android.Manifest
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.util.Base64
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.ActivityImageDetailBinding
import com.guardy.guardyapp.databinding.FragmentNotificationAlertDetailBinding
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.NotificationItem
import com.guardy.guardyapp.model.active_routine.AlarmStatus
import com.guardy.guardyapp.ui.routines.recyclerview.FileAdapter
import com.guardy.guardyapp.ui.routines.recyclerview.FileTypeAdapter
import com.guardy.guardyapp.utils.TimeFormatterUtil
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

private const val FILE_PICKER_REQUEST_CODE = 123

class NotificationDetailFragment : Fragment() {
    private lateinit var incomingAlarm: NotificationItem.IncomingAlarm
    private val navigationArgs: NotificationDetailFragmentArgs by navArgs()

    private val viewModel: NotificationsViewModel by activityViewModels()

    private var _binding: FragmentNotificationAlertDetailBinding? = null
    private val binding get() = _binding!!

    private var guardyAlertDialog: GuardyAlertDialog = GuardyAlertDialog()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationAlertDetailBinding.inflate(inflater, container, false)

        // Dentro del método onCreate de tu actividad o fragmento
        val window: Window =
            requireActivity().window // Si estás dentro de un fragmento, utiliza requireActivity() en lugar de this
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = ContextCompat.getColor(
            requireContext(),
            R.color.red_status
        ) // Reemplaza R.color.your_red_color con el color rojo que desees

        (requireActivity() as AppCompatActivity).supportActionBar?.setBackgroundDrawable(
            ColorDrawable(ContextCompat.getColor(requireContext(), R.color.red_status))
        )


        return binding.root
    }


    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val id = navigationArgs.notificationId

        Log.d("NotificationDetailFragment", "onViewCreated, notificationId: $id")
        incomingAlarm = viewModel.getAlertById(id)!!

        viewModel.fetchUserLiveData(id)

        // Crear la instancia del adaptador
        val files = incomingAlarm.routineSensibleData?.files
        val recyclerView = binding.recyclerView

        if (files.isNullOrEmpty()) {
            recyclerView.visibility = View.GONE
            binding.alertFilesTextTitle.visibility = View.GONE
        } else {
            binding.alertFilesTextTitle.text = "Archivos (${files.size})"

            val adapter = FileAdapter(
                files.toMutableList(), FileTypeAdapter.ALARMA_RECIBIDA, null,
                onExpandClicked = { fileData ->
                    // Esta es la función que se ejecutará cuando se haga clic en el botón de expansión
                    // Realiza la lógica para expandir la imagen en pantalla completa
                    expandImage(fileData)
                },
                onDownloadClicked = { fileData ->
                    // Esta es la función que se ejecutará cuando se haga clic en el botón de expansión
                    // Realiza la lógica para expandir la imagen en pantalla completa
                    downloadButtonPressed(fileData)
                })


            recyclerView.layoutManager = LinearLayoutManager(requireContext())
            recyclerView.adapter = adapter // Usar la instancia del adaptador

        }


        bind(incomingAlarm)

        val newRecyclerView = binding.newRecyclerView
        val newAdapter = FileAdapter(
            mutableListOf(),
            FileTypeAdapter.ALARMA_RECIBIDA,
            null,
            onExpandClicked = { fileData ->
                expandImage(fileData)
            },
            onDownloadClicked = { fileData ->
                downloadButtonPressed(fileData)
            }
        )

        newRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        newRecyclerView.adapter = newAdapter

        viewModel.retrieveStatus.observe(viewLifecycleOwner) {
            if (it == null) {
                return@observe
            }
            val spinner = binding.myLoadingSpinner
            when (it) {
                is GuardyTransactionResult.Error -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    GuardyAlertDialog().showErrorMessage(
                        "Error",
                        it.exception.message ?: "No se pudo desencriptar la información en vivo",
                        requireContext()
                    )
                }

                is GuardyTransactionResult.Loading -> {
                    spinner.loadingSpinnerLayout.visibility = View.VISIBLE
                    spinner.loadingTextView.text = it.description
                }

                is GuardyTransactionResult.Success -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                }

                is GuardyTransactionResult.UserError -> {
                    GuardyAlertDialog().showErrorMessage(
                        "Error",
                        "No se pudo obtener la información en vivo",
                        requireContext()
                    )
                    spinner.loadingSpinnerLayout.visibility = View.GONE

                }
            }

        }


        // Initially hide the RecyclerView and its title
        binding.newRecyclerView.visibility = View.GONE
        binding.newFilesTextTitle.visibility = View.GONE

        viewModel.getFileLiveDataForAlarm(id).observe(viewLifecycleOwner) { newFiles ->
            Log.d("NotificationDetailFragment", "newFiles: $newFiles")

            if (newFiles.isNullOrEmpty()) {
                binding.newRecyclerView.visibility = View.GONE
                binding.newFilesTextTitle.visibility = View.GONE
            } else {

                binding.newRecyclerView.visibility = View.VISIBLE
                binding.newFilesTextTitle.visibility = View.VISIBLE
                binding.newFilesTextTitle.text = "Nuevos Archivos (${newFiles.size})"


                // Clear the previous list to avoid duplicates
                newAdapter.fileList.clear()

                // Add the new files
                newAdapter.fileList.addAll(newFiles)

                // Notify the adapter that the data set has changed
                // Not ideal, but the list is small enough that it doesn't matter
                newAdapter.notifyDataSetChanged()


            }

        }


        viewModel.informHasBeenSeen(incomingAlarm.alarmId)


        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            notificationDetailFragment = this@NotificationDetailFragment
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null

        // Restaura el color de la barra de estado
        val window: Window = requireActivity().window
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = ContextCompat.getColor(
            requireContext(),
            R.color.color_app
        ) // Cambia por tu color original

        // Restaura el color de la barra de acción
        (requireActivity() as AppCompatActivity).supportActionBar?.setBackgroundDrawable(
            ColorDrawable(ContextCompat.getColor(requireContext(), R.color.color_app))
        ) // Cambia por tu color original

    }

    private fun bind(incomingAlarm: NotificationItem.IncomingAlarm) {
        binding.apply {
            textAlertUsername.text = getString(
                R.string.alert_username_format,
                incomingAlarm.routineUserName,
                incomingAlarm.routineUserLastName
            )
            textAlertUserEmail.text = incomingAlarm.routineUserEmail


            textAlertName.text = incomingAlarm.routineName
            alertCreationTime.text =
                TimeFormatterUtil.convertTimestampToUserTimezone2(incomingAlarm.alarmCreatedTime)
            alertActivationTime.text =
                TimeFormatterUtil.convertTimestampToUserTimezone(incomingAlarm.executionTime)

            alertActivationType.text = when (incomingAlarm.alarmStatus) {
                AlarmStatus.ACTIVE -> getString(R.string.alert_status_active)
                AlarmStatus.CANCELED -> getString(R.string.alert_status_canceled)
                AlarmStatus.MANUALLY_TRIGGERED -> getString(R.string.alert_status_manually_triggered)
                AlarmStatus.TIME_TRIGGERED -> getString(R.string.alert_status_time_triggered)
                AlarmStatus.LOCATION_TRIGGERED -> getString(R.string.alert_status_location_triggered)
                AlarmStatus.SOLVED -> getString(R.string.alert_status_solved)
                AlarmStatus.LOCATION_TRIGGERED_HOLD -> TODO()
            }

            if (incomingAlarm.routineSensibleData == null) {
                binding.detailsGroup.visibility = View.GONE
                binding.decryptingError.visibility = View.VISIBLE
                return
            }

            alertSpecificDetailsText.text = incomingAlarm.routineSensibleData?.description

        }

        if (!incomingAlarm.routineIsLocationBased and !incomingAlarm.routineShareLocationHistory) {
            binding.showMapButton.visibility = View.GONE
        }
        if (!incomingAlarm.routineShareEvents) {
            binding.showTimeline.visibility = View.GONE
        }
        binding.showMapButton.setOnClickListener {
            // navigate to map fragment, send alarm id as parameter
            val action =
                NotificationDetailFragmentDirections.actionNavigationNotificationDetailToNotificationAlertMapFragment(
                    incomingAlarm.alarmId
                )
            this.findNavController().navigate(action)
        }

        binding.showTimeline.setOnClickListener {
            // navigate to timeline fragment, send alarm id as parameter
            val action =
                NotificationDetailFragmentDirections.actionNavigationNotificationDetailToTimelineFragment(
                    incomingAlarm.alarmId
                )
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
        val fileName = fileData.fileName.split("/").last()

        // Extraer la extensión del nombre del archivo
        val fileExtension = fileName.substringAfterLast(".", "")
        val validFileExtension = if (fileExtension.isNotEmpty()) ".$fileExtension" else ""

        val directory = Environment.DIRECTORY_DOWNLOADS
        val path = Environment.getExternalStoragePublicDirectory(directory)
        val file = File(path, fileName)

        if (file.exists()) {
            // Si el archivo ya existe, muestra un diálogo y no continúes con la descarga
            guardyAlertDialog.showErrorMessage(
                "Aviso",
                "Ya tenés el archivo descargado en tu celular.",
                requireContext()
            )
            return
        }

        try {
            val fileWithExtension = File(path, fileName + validFileExtension)
            FileOutputStream(fileWithExtension).use { fileOutputStream ->
                fileOutputStream.write(decodedBytes)
                fileOutputStream.close()
                guardyAlertDialog.showErrorMessage(
                    "Aviso",
                    "Archivo descargado con éxito en la carpeta 'Descargas'.",
                    requireContext()
                )
            }
        } catch (e: IOException) {
            guardyAlertDialog.showErrorMessage(
                "Error",
                "El archivo no se pudo descargar.",
                requireContext()
            )
            e.printStackTrace()
        }
    }

    fun downloadButtonPressed(fileData: FileData) {
        val permissions = arrayOf(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
        val granted = PackageManager.PERMISSION_GRANTED

        val permissionNotGranted = permissions.any {
            ContextCompat.checkSelfPermission(requireContext(), it) != granted
        }

        if (permissionNotGranted) {
            if (shouldShowRequestPermissionRationale(permissions)) {
                showPermissionExplanationDialog()
            } else {
                requestPermissions(permissions, FILE_PICKER_REQUEST_CODE)
            }
        } else {
            downloadFile(fileData)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == FILE_PICKER_REQUEST_CODE) {
            if (!(grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED })) {
                showPermissionDeniedDialog()
            }
        }
    }

    private fun shouldShowRequestPermissionRationale(permissions: Array<String>): Boolean {
        return permissions.any { shouldShowRequestPermissionRationale(it) }
    }

    private fun showPermissionExplanationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Necesitamos permisos")
            .setMessage("Para descargar archivos, necesitamos acceso a archivos multimedia.")
            .setPositiveButton("Solicitar Permisos") { _, _ ->
                requestPermissions(
                    arrayOf(
                        Manifest.permission.READ_MEDIA_AUDIO,
                        Manifest.permission.READ_MEDIA_IMAGES,
                        Manifest.permission.READ_MEDIA_VIDEO
                    ),
                    FILE_PICKER_REQUEST_CODE
                )
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun showPermissionDeniedDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Permisos Denegados")
            .setMessage("No se otorgaron los permisos necesarios para descargar archivos.")
            .setPositiveButton("Abrir Configuración") { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                intent.data = Uri.parse("package:" + requireContext().packageName)
                startActivity(intent)
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }


}