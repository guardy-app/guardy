package com.guardy.guardyapp.ui.routines

import android.Manifest
import android.app.AlertDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.util.Base64
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.asLiveData
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.guardy.guardyapp.services.NotifyRoutineAboutToTriggerWorker
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.ActivityImageDetailBinding
import com.guardy.guardyapp.databinding.FragmentRoutineDetailBinding
import com.guardy.guardyapp.model.active_routine.Alarm
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.services.TriggerTimedAlarmWorker
import com.guardy.guardyapp.ui.contacts.ContactsViewModel
import com.guardy.guardyapp.ui.contacts.ContactsViewModelFactory
import com.guardy.guardyapp.ui.routines.recyclerview.FileAdapter
import com.guardy.guardyapp.ui.routines.recyclerview.FileTypeAdapter
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Calendar
import java.util.concurrent.TimeUnit

private const val FILE_PICKER_REQUEST_CODE = 123

class RoutineDetailFragment : Fragment() {

    lateinit var routine: Routine
    private val navigationArgs: RoutineDetailFragmentArgs by navArgs()

    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }

    private val contactsViewModel: ContactsViewModel by activityViewModels {
        ContactsViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.contactDao()
        )
    }

    private var _binding: FragmentRoutineDetailBinding? = null
    private val binding get() = _binding!!

    private var guardyAlertDialog: GuardyAlertDialog = GuardyAlertDialog()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutineDetailBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val id = navigationArgs.routineId

        viewModel.getRoutineById(id).asLiveData().observe(this.viewLifecycleOwner) { selectedItem ->
            if (selectedItem != null) {
                routine = selectedItem
                bind(routine)

            } else {
                goToHome()
            }
        }

        viewModel.getRoutineSensibleData(id).asLiveData()
            .observe(viewLifecycleOwner) { routineSensibleData ->
                if (routineSensibleData != null) {
                    // Crear la instancia del adaptador para mostrar los archivos de la rutina
                    val adapter = routineSensibleData.files?.let {files ->
                        files.forEach { fileData -> fileData.populateBytesBase64() }
                        FileAdapter(files.toMutableList(),
                            FileTypeAdapter.ALARMA_RECIBIDA, null,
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
                    }

                    val recyclerView = binding.recyclerView
                    recyclerView.layoutManager = LinearLayoutManager(requireContext())
                    recyclerView.adapter = adapter // Usar la instancia del adaptador

                    // Bindeo la info textual
                    binding.textToShareDetail.text = routineSensibleData.description
                } else {
                    binding.textToShareDetail.text =
                        "Error: no se pudo obtener la información de la rutina."
                }
            }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineDetailFragment = this@RoutineDetailFragment
        }
    }


    private fun bind(routine: Routine) {
        binding.apply {
            routineTitle.text = routine.name

            if (routine.isTimeBased && routine.isLocationBased) {
                alarmOptionsDetail.text = "Por hora y ubicación"
            } else if (routine.isTimeBased) {
                alarmOptionsDetail.text = "Por hora"
            } else if (routine.isLocationBased) {
                alarmOptionsDetail.text = "Por ubicación"
            } else {
                alarmOptionsDetail.text = "Manual"
            }

            designatedContactDetail.text =
                contactsViewModel.getContactsByIds(routine.designatedContacts)!!
                    .joinToString(", ") { contact -> contact.mail }

            if (!routine.isFavourite) {
                val emptyHeartDrawable =
                    ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_empty)
                favoriteButton.setImageDrawable(emptyHeartDrawable)
            } else {
                val emptyHeartDrawable =
                    ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_filled)
                favoriteButton.setImageDrawable(emptyHeartDrawable)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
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

            guardyAlertDialog.showErrorMessage("Aviso","Ya tenés el archivo descargado en tu celular.",requireContext())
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
                requestPermissions(
                    permissions,
                    FILE_PICKER_REQUEST_CODE
                )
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


    fun activateAlarmPressed() {
        Log.d("RoutineDetailFragment", "activateAlarm")

        if (routine.isTimeBased) {
            // TODO: UX. initially show time chosen in last alarm maybe?
            val c: Calendar = Calendar.getInstance()
            val hour: Int =
                (c.get(Calendar.HOUR_OF_DAY) + 1) % 24  // Add 1 and take modulo 24 to handle overflow
            val minute: Int = c.get(Calendar.MINUTE)

            val timePickerDialog = TimePickerDialog(
                requireContext(),
                { _, selectedHour, selectedMinute ->
                    // Do something with the time chosen by the user
                    Log.d("RoutineDetailFragment", "Selected Time: $selectedHour:$selectedMinute")

                    val currentHour = Calendar.getInstance()
                        .get(Calendar.HOUR_OF_DAY) // Hora actual en formato de 24 horas
                    val currentMinute =
                        Calendar.getInstance().get(Calendar.MINUTE) // Minutos actuales

                    var minutesUntilActivation =
                        (selectedHour - currentHour) * 60 + (selectedMinute - currentMinute)

                    // Check if the selected time is earlier than the current time
                    if (minutesUntilActivation < 0) {
                        // Adjust for the next day (24 hours * 60 minutes)
                        minutesUntilActivation += 24 * 60
                    }

                    activateAlarm(routine, minutesUntilActivation)
                },
                hour,
                minute,
                true // 24-hour time
            )

            timePickerDialog.setTitle("Seleccioná la hora de disparo automatico")
            timePickerDialog.show()

        } else {
            activateAlarm(routine, 0)
        }

    }

    private fun scheduleWarningNotification(
        routine: Routine,
        alarm: Alarm,
        minutesUntilActivation: Int
    ) {
        Log.d(
            "RoutineDetailFragment",
            "scheduleJob NotifyRoutineAboutToTriggerWorker, minutesUntilActivation: $minutesUntilActivation, alarm: $alarm"
        )

        val data = Data.Builder()
        data.putString("alarmId", alarm.alarmId)
        data.putString("routineId", alarm.routineId)
        data.putString("routineName", routine.name)

        val workRequest = OneTimeWorkRequestBuilder<NotifyRoutineAboutToTriggerWorker>()
            .setInputData(data.build())
            .setInitialDelay(minutesUntilActivation.toLong(), TimeUnit.MINUTES)
            .build()

        context?.let { WorkManager.getInstance(it).enqueue(workRequest) }

    }

    private fun scheduleTrigger(routine: Routine, alarm: Alarm, minutesUntilActivation: Int) {
        Log.d(
            "RoutineDetailFragment",
            "scheduleJob TriggerTimedAlarmWorker, minutesUntilActivation: $minutesUntilActivation, alarm: $alarm"
        )

        if (minutesUntilActivation == 0) {
            Log.d("RoutineDetailFragment", "No need to schedule")
            return
        }

        val data = Data.Builder()
        data.putString("alarmId", alarm.alarmId)
        data.putString("routineId", alarm.routineId)
        data.putString("routineName", routine.name)

        val workRequest = OneTimeWorkRequestBuilder<TriggerTimedAlarmWorker>()
            .setInputData(data.build())
            .setInitialDelay(minutesUntilActivation.toLong(), TimeUnit.MINUTES)
            .build()

        context?.let { WorkManager.getInstance(it).enqueue(workRequest) }

    }


    private fun activateAlarm(routine: Routine, minutesUntilActivation: Int) {
        viewModel.activateAlarm(routine, minutesUntilActivation)
        val spinner = binding.myLoadingSpinner
        viewModel.saveAlarmStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Success -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE

                    val alarm = result.data

                    if (minutesUntilActivation > 5) {
                        scheduleWarningNotification(routine, alarm, minutesUntilActivation - 5)
                    }

                    scheduleTrigger(routine, alarm, minutesUntilActivation)

                    goToActivatedRoutine(result.data.alarmId)
                }

                is GuardyTransactionResult.Error -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    guardyAlertDialog.showErrorMessage(
                        "Error",
                        "La rutina ${routine.name} no se pudo activar.",
                        requireContext()
                    )
                }

                is GuardyTransactionResult.UserError -> {
                    spinner.loadingSpinnerLayout.visibility = View.GONE
                    guardyAlertDialog.showErrorMessage("Error", result.reason, requireContext())

                }

                is GuardyTransactionResult.Loading -> {
                    spinner.loadingSpinnerLayout.visibility = View.VISIBLE
                    spinner.loadingTextView.text = result.description
                }

                else -> {}
            }
        }

    }

    fun deleteRoutine() {
        Log.d("RoutineDetailFragment", "deleteRoutine")
        Log.d("RoutineDetailFragment", "$routine")

        val routineDeleted = viewModel.dropRoutine(routine)

        if (routineDeleted) {
            viewModel.loadRoutines()
            goToHome()
            guardyAlertDialog.showErrorMessage(
                "Aviso",
                "La rutina fue eliminada.",
                requireContext()
            )

        } else
            guardyAlertDialog.showErrorMessage(
                "Aviso",
                "La rutina no se pudo eliminar.",
                requireContext()
            )


    }

    private fun goToHome() {
        val navController = findNavController()
        navController.popBackStack(navController.graph.startDestinationId, false)
        navController.navigate(R.id.navigation_home)
    }

    private fun goToActivatedRoutine(alarm_id: String) {
        val action =
            RoutineDetailFragmentDirections.actionNavigationRoutineDetailToNavigationRoutineActivated(
                routine.routineId,
                alarm_id
            )
        findNavController().navigate(action)
    }

    fun favouriteRoutine() {

        if (!routine.isFavourite) {
            if (viewModel.allFavouritesRoutines.value?.size!! < 3) {
                val emptyHeartDrawable =
                    ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_filled)
                binding.apply { favoriteButton.setImageDrawable(emptyHeartDrawable) }
                viewModel.addToFavorites(routine)
            } else {
                guardyAlertDialog.showErrorMessage(
                    "Aviso",
                    "Puedes tener solo 3 rutinas favoritas como máximo.",
                    requireContext()
                )

            }
        } else {
            val emptyHeartDrawable =
                ContextCompat.getDrawable(requireContext(), R.drawable.ic_favorite_empty)
            binding.apply { favoriteButton.setImageDrawable(emptyHeartDrawable) }
            viewModel.removeFromFavorites(routine)
        }
    }

    fun showSharedInformation() {
        binding.sharedInformationDetails.visibility = View.VISIBLE
        binding.buttonShowData.visibility = View.GONE
        binding.buttonNotShowData.visibility = View.VISIBLE
        binding.showDataImage.visibility = View.GONE
        binding.dontShowDataImage.visibility = View.VISIBLE
    }

    fun dontShowSharedInformation() {
        binding.sharedInformationDetails.visibility = View.GONE
        binding.buttonShowData.visibility = View.VISIBLE
        binding.buttonNotShowData.visibility = View.GONE
        binding.dontShowDataImage.visibility = View.GONE
        binding.showDataImage.visibility = View.VISIBLE
    }

}