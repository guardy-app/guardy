package com.guardy.guardyapp.ui.routines


import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ProgressBar
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.ActivityImageDetailBinding
import com.guardy.guardyapp.databinding.FragmentRoutineCreate2Binding
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.RoutineSensibleData
import com.guardy.guardyapp.ui.routines.recyclerview.FileAdapter
import com.guardy.guardyapp.ui.routines.recyclerview.FileTypeAdapter

private const val FILE_PICKER_REQUEST_CODE = 123
private const val SHARE_LIVE_PICTURES_REQUEST_CODE = 456
private const val SHARE_EVENTS_REQUEST_CODE = 789
private const val SHARE_LOCATION_HISTORY_REQUEST_CODE = 1234
private const val MAX_FILE_SIZE_BYTES = 1024 * 1024 * 10 // 10 MB

class RoutineCreateFragment2 : Fragment() {
    private var _binding: FragmentRoutineCreate2Binding? = null
    private var isLocationBasedBool: Boolean = false

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!
    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }

    private val fileList = mutableListOf<FileData>() // Lista para mantener los archivos
    private lateinit var adapter: FileAdapter // Declara el adaptador como propiedad

    //Lista de archivos que vamos a querer compartir de la rutina
    private lateinit var updatedFilesList: List<FileData>

    private var guardyAlertDialog: GuardyAlertDialog = GuardyAlertDialog()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentRoutineCreate2Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        isLocationBasedBool = viewModel.partialRoutine.value?.isLocationBased ?: false

        // If routine is location based, shareLocationHistorySwitch should be on
        binding.shareLocationHistorySwitch.isChecked = isLocationBasedBool

        binding.shareLocationHistorySwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                shareLocationHistory()
            } else if (isLocationBasedBool) {
                // Show error message if user tries to turn off shareLocationHistorySwitch when isLocationBasedBool is true
                guardyAlertDialog.showErrorMessage(
                    "Aviso",
                    "La opción de compartir historial de ubicación no puede desactivarse mientras la opción de activación por ubicación esté activa.",
                    requireContext()
                )
                binding.shareLocationHistorySwitch.isChecked = true // Keep the switch on
            } else {
                // unchecked and isLocationBasedBool is false
                viewModel.setShareLocationHistory(false)
            }
        }

        // Switch for sharing events
        binding.shareEvents.setOnCheckedChangeListener { _, isChecked ->
            if (!isChecked) {
                viewModel.setShareEvents(false)
                binding.shareImages.isChecked =
                    false // Turn off share images if share events is turned off

            } else {
                shareEvents()
            }
        }

        // Switch for sharing images
        binding.shareImages.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (binding.shareEvents.isChecked) {
                    shareLivePictures()
                } else {
                    // Show error message if share images is toggled on without share events being active
                    guardyAlertDialog.showErrorMessage(
                        "Aviso",
                        "Para compartir imágenes, es necesario activar el trazado de eventos.",
                        requireContext()
                    )
                    binding.shareImages.isChecked = false // Keep the switch off
                }
            } else {
                viewModel.setShareLivePictures(false)
            }
        }


        // Crear la instancia del adaptador
        adapter = FileAdapter(
            fileList,
            FileTypeAdapter.CREACION_RUTINA,
            onDeleteClicked = { fileData ->
                // Esta es la función que se ejecutará cuando se haga clic en el botón de eliminación
                // Realiza la lógica para eliminar el archivo
                deleteFile(fileData)
            },
            onExpandClicked = { fileData ->
                // Esta es la función que se ejecutará cuando se haga clic en el botón de eliminación
                // Realiza la lógica para eliminar el archivo
                expandImage(fileData)
            }, null
        )


        val recyclerView = view.findViewById<RecyclerView>(binding.recyclerView.id)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter // Usar la instancia del adaptador

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineCreateFragment2 = this@RoutineCreateFragment2
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun saveRoutineButtonPressed() {
        val textShared = binding.infoToShare.text
        val routine = viewModel.partialRoutine.value!!

        val routineSensibleData = viewModel.partialRoutineSensibleData.value?.copy(
            description = textShared.toString(),
            routineId = routine.routineId  // Set the routineId from the routine object
        ) ?: RoutineSensibleData(
            description = textShared.toString(),
            routineId = routine.routineId
        )

        Log.d("CreateRoutineFragment2", "routine: $routine")
        Log.d("CreateRoutineFragment2", "routineSensibleData: $routineSensibleData")
        createRoutineAndSensibleData(routine, routineSensibleData)
    }


    private fun createRoutineAndSensibleData(
        routine: Routine,
        routineSensibleData: RoutineSensibleData
    ) {
        viewModel.saveRoutineAndSensibleData(routine, routineSensibleData)

        viewModel.saveRoutineStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Loading -> {
                    binding.loadingSpinner.visibility = ProgressBar.VISIBLE
                    Log.d("CreateRoutineFragment2", "Loading...")
                }

                is GuardyTransactionResult.Success -> {
                    binding.loadingSpinner.visibility = ProgressBar.GONE
                    viewModel.loadRoutines()
                    goToHome()
                    guardyAlertDialog.showErrorMessage(
                        "Aviso",
                        "Rutina ${routine.name} creada.",
                        requireContext()
                    )


                }

                is GuardyTransactionResult.Error -> {
                    binding.loadingSpinner.visibility = ProgressBar.GONE
                    Log.d(
                        "CreateRoutineFragment2",
                        "Error creating routine: ${result.exception.message}"
                    )
                    guardyAlertDialog.showErrorMessage(
                        "Error",
                        "La rutina no se pudo crear.",
                        requireContext()
                    )

                }

                is GuardyTransactionResult.UserError -> TODO()
                else -> {
                    binding.loadingSpinner.visibility = ProgressBar.GONE
                    Log.d("CreateRoutineFragment2", "Unknown error creating routine")
                    guardyAlertDialog.showErrorMessage(
                        "Error",
                        "La rutina no se pudo crear.",
                        requireContext()
                    )
                }
            }
        }
    }

    fun shareLocationHistory() {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        val granted = PackageManager.PERMISSION_GRANTED

        val permissionNotGranted = permissions.any {
            ContextCompat.checkSelfPermission(requireContext(), it) != granted
        }

        if (permissionNotGranted) {
            if (shouldShowRequestPermissionRationale(permissions)) {
                binding.shareLocationHistorySwitch.isChecked = false
                showPermissionExplanationDialog(
                    permissions,
                    SHARE_LOCATION_HISTORY_REQUEST_CODE,
                    "Necesitamos acceder a tu ubicacion para compartir tu ubicación en tiempo real."
                )
            } else {
                binding.shareLocationHistorySwitch.isChecked = false
                requestPermissions(permissions, SHARE_LOCATION_HISTORY_REQUEST_CODE)
            }
        } else {
            viewModel.setShareLocationHistory(true)
        }
    }

    private fun shareEvents() {
        val permissions = arrayOf(
            Manifest.permission.READ_CALL_LOG
        )
        val granted = PackageManager.PERMISSION_GRANTED

        val permissionNotGranted = permissions.any {
            ContextCompat.checkSelfPermission(requireContext(), it) != granted
        }

        if (permissionNotGranted) {
            if (shouldShowRequestPermissionRationale(permissions)) {
                binding.shareEvents.isChecked = false
                showPermissionExplanationDialog(
                    permissions,
                    SHARE_EVENTS_REQUEST_CODE,
                    "Necesitamos acceder a tus llamadas para poder compartirlas en caso de disparo."
                )
            } else {
                binding.shareEvents.isChecked = false
                requestPermissions(permissions, SHARE_EVENTS_REQUEST_CODE)
            }
        } else {
            viewModel.setShareEvents(true)
        }
    }

    private fun shareLivePictures() {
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
                binding.shareImages.isChecked = false
                showPermissionExplanationDialog(
                    permissions,
                    SHARE_LIVE_PICTURES_REQUEST_CODE,
                    "Para realizar la operación necesitamos acceso a los archivos multimedia."
                )
            } else {
                binding.shareImages.isChecked = false
                requestPermissions(permissions, SHARE_LIVE_PICTURES_REQUEST_CODE)
            }
        } else {
            viewModel.setShareLivePictures(true)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            FILE_PICKER_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                    openFilePicker()
                } else {
                    showPermissionDeniedDialog()
                }
            }

            SHARE_LIVE_PICTURES_REQUEST_CODE -> {
                val allPermissionsGranted =
                    grantResults.all { it == PackageManager.PERMISSION_GRANTED }
                if (allPermissionsGranted) {
                    viewModel.setShareLivePictures(true)
                } else {
                    binding.shareImages.isChecked = false
                    showPermissionDeniedDialog()
                }
            }

            SHARE_EVENTS_REQUEST_CODE -> {
                val allPermissionsGranted =
                    grantResults.all { it == PackageManager.PERMISSION_GRANTED }
                if (allPermissionsGranted) {
                    viewModel.setShareEvents(true)
                } else {
                    binding.shareEvents.isChecked = false
                    showPermissionDeniedDialog()
                }
            }

            SHARE_LOCATION_HISTORY_REQUEST_CODE -> {
                val allPermissionsGranted =
                    grantResults.all { it == PackageManager.PERMISSION_GRANTED }
                if (allPermissionsGranted) {
                    viewModel.setShareLocationHistory(true)
                } else {
                    binding.shareLocationHistorySwitch.isChecked = false
                    showPermissionDeniedDialog()
                }
            }
        }
    }


    private fun shouldShowRequestPermissionRationale(permissions: Array<String>): Boolean {
        return permissions.any { shouldShowRequestPermissionRationale(it) }
    }

    private fun showPermissionExplanationDialog(
        permissions: Array<String>,
        requestCode: Int,
        message: String
    ) {
        AlertDialog.Builder(requireContext())
            .setTitle("Necesitamos permisos")
            .setMessage(message)
            .setPositiveButton("Solicitar Permisos") { _, _ ->
                requestPermissions(
                    permissions,
                    requestCode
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
            .setMessage("No se otorgaron los permisos necesarios.")
            .setPositiveButton("Abrir Configuración") { _, _ ->
                val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                intent.data = Uri.parse("package:" + requireContext().packageName)
                startActivity(intent)
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    fun attachFiles() {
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
                showPermissionExplanationDialog(
                    permissions,
                    FILE_PICKER_REQUEST_CODE,
                    "Para realizar la operación necesitamos acceso a los archivos multimedia."
                )
            } else {
                requestPermissions(permissions, FILE_PICKER_REQUEST_CODE)
            }
        } else {
            openFilePicker()
        }
    }

    private fun openFilePicker() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "*/*"
        startActivityForResult(intent, FILE_PICKER_REQUEST_CODE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == FILE_PICKER_REQUEST_CODE && resultCode == Activity.RESULT_OK) {
            val selectedFileUri = data?.data
            if (selectedFileUri != null) {
                saveFileToAppStorage(selectedFileUri)
            }
        }
    }

    private fun saveFileToAppStorage(fileUri: Uri) {
        val fileName = getFileName(fileUri)
        Log.d("CreateRoutineFragment2", "File name: $fileName")

        // Verifica si el archivo ya existe en la lista
        if (fileList.none { it.fileName == fileName }) {
            val inputStream =
                requireContext().contentResolver.openInputStream(fileUri) // TODO: chequear este warning
            if (inputStream != null) {
                Log.d("CreateRoutineFragment2", "input stream: $inputStream")
                val byteArray = inputStream.readBytes()
                val fileData = FileData(
                    fileName = fileName,
                    fileBytesBase64 = Base64.encodeToString(byteArray, Base64.DEFAULT)
                )  // Create FileData instance

                if (byteArray.size < MAX_FILE_SIZE_BYTES) {
                    val currentData =
                        viewModel.partialRoutineSensibleData.value ?: RoutineSensibleData(
                            description = "",
                            routineId = ""  // Set a default value or obtain the routineId from the appropriate source
                        )

                    val updatedFilesList = (currentData.files
                        ?: emptyList()) + fileData  // Update files list with new FileData instance
                    Log.d("CreateRoutineFragment2", "updatedFilesList: $updatedFilesList")

                    viewModel.partialRoutineSensibleData.value = currentData.copy(
                        files = updatedFilesList
                    )

                    // Agrega el nuevo FileData a la lista en el adaptador
                    fileList.add(fileData)

                    // Notifica al adaptador que los datos han cambiado
                    adapter.notifyDataSetChanged()

                    Log.d(
                        "CreateRoutineFragment2",
                        "partialRoutineSensibleData: ${viewModel.partialRoutineSensibleData.value}"
                    )
                    // Notify user about successful file addition
                    guardyAlertDialog.showErrorMessage(
                        "Aviso",
                        "Archivo guardado con éxito.",
                        requireContext()
                    )
                } else {
                    // Notify user about successful file addition
                    guardyAlertDialog.showErrorMessage(
                        "Error",
                        "El tamaño total permitido para adjuntar archivos es de 10MB.",
                        requireContext()
                    )
                }
            } else {
                // Handle case where InputStream could not be obtained
                guardyAlertDialog.showErrorMessage(
                    "Aviso",
                    "El archivo no se pudo guardar",
                    requireContext()
                )
            }
        } else {
            // Muestra un diálogo al usuario si el archivo ya existe
            guardyAlertDialog.showErrorMessage(
                "Aviso",
                "Ya has agregado este archivo.",
                requireContext()
            )
        }
    }

    private fun deleteFile(fileData: FileData) {
        // Primero, elimina el archivo del adaptador
        fileList.remove(fileData)

        // A continuación, elimina el archivo de la lista en viewModel
        val currentData = viewModel.partialRoutineSensibleData.value
        currentData?.let { sensibleData ->
            val updatedFilesList = sensibleData.files?.filter { it.fileName != fileData.fileName }
            val updatedSensibleData = sensibleData.copy(files = updatedFilesList)
            viewModel.partialRoutineSensibleData.value = updatedSensibleData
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

    @SuppressLint("Range")
    private fun getFileName(uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = requireContext().contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    result = it.getString(it.getColumnIndex(OpenableColumns.DISPLAY_NAME))
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != null && cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result ?: "unknown"
    }

    fun onInfoConfigImageClicked() {
        guardyAlertDialog.showErrorMessage(
            "Información sobre las configuraciones:\n\n",
            "- Compartir historial de ubicación:\n" +
                    "    Permite compartir tu historial de ubicación durante la activación o el disparo de tu rutina. Se solicitará permiso para acceder a tu ubicación.\n\n" +
                    "- Trazabilidad de eventos:\n" +
                    "    Te permite rastrear eventos importantes mientras tu rutina está activa o en curso. Esto incluye detalles como llamadas de celular, estado de carga del dispositivo y bloqueo/desbloqueo del mismo. Se solicitará permiso para acceder a tus llamadas, pero no tendremos acceso al contenido de las mismas.\n\n" +
                    "- Compartir imágenes tomadas en vivo:\n" +
                    "    Esta opción te permite cargar automáticamente las fotos tomadas durante la activación o el disparo de tu rutina. Se solicitará permiso para acceder a tu contenido multimedia.",
            requireContext()
        )
    }


    fun onInfoEvents() {
        guardyAlertDialog.showErrorMessage(
            "Información",
            "Los eventos son todas las interacciones que tiene tu celular, como llamadas entrantes, porcentaje de bateria, conexiones wifi, etc",
            requireContext()
        )
    }


    fun onInfoMultimImageClicked() {
        guardyAlertDialog.showErrorMessage(
            "Información",
            "Espacio máximo permitido para adjuntar archivos: 10MB",
            requireContext()
        )
    }

    private fun goToHome() {
        val navController = findNavController()
        navController.popBackStack(navController.graph.startDestinationId, false)
        navController.navigate(R.id.navigation_home)
    }

    fun returnToRoutineCreateFragment1() {
        viewModel.deletePartialRoutine()
        _binding = null
        findNavController().navigateUp()
    }

}