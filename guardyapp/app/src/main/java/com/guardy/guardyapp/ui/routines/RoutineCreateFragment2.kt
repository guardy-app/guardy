package com.guardy.guardyapp.ui.routines


import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.FragmentRoutineCreate2Binding
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.RoutineSensibleData
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.io.FileOutputStream

private const val FILE_PICKER_REQUEST_CODE = 123
class RoutineCreateFragment2 : Fragment() {
    private var _binding: FragmentRoutineCreate2Binding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!
    private val viewModel: RoutinesViewModel by activityViewModels {
        RoutinesViewModelFactory(
            (activity?.application as DbApplication).guardyRoomDatabase.routineDao()
        )
    }

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()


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

        binding.shareLocationHistorySwitch.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setShareLocationHistory(isChecked)
        }

        binding.apply {
            lifecycleOwner = viewLifecycleOwner
            routineCreateFragment2 = this@RoutineCreateFragment2
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun saveRoutineButtonPressed(){
        val textShared = binding.infoToShare.text

        val routine = viewModel.partialRoutine.value!!

        val routineSensibleData = RoutineSensibleData(
            description = textShared.toString(),
            routineId = routine.routineId
        )

        createRoutineAndSensibleData(routine, routineSensibleData)


        }

    private fun createRoutineAndSensibleData(routine:Routine, routineSensibleData: RoutineSensibleData) {
        viewModel.saveRoutineAndSensibleData(routine, routineSensibleData)

        viewModel.saveRoutineStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Loading -> {
                    binding.loadingSpinner.visibility = ProgressBar.VISIBLE
                    Log.d("CreateRoutineFragment2", "Loading...")
                }
                is GuardyTransactionResult.Success -> {
                    binding.loadingSpinner.visibility = ProgressBar.GONE
                    goToAllRoutines()
                    guardyAlertDialog.showErrorMessage("Aviso", "Rutina ${routine.name} creada.",requireContext())

                }
                is GuardyTransactionResult.Error -> {
                    binding.loadingSpinner.visibility = ProgressBar.GONE
                    Log.d("CreateRoutineFragment2", "Error creating routine: ${result.exception.message}")
                    guardyAlertDialog.showErrorMessage("Error", "La rutina no se pudo crear.",requireContext())

                }
                is GuardyTransactionResult.UserError -> TODO()
            }
        }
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
                showPermissionExplanationDialog()
            } else {
                requestPermissions(permissions, FILE_PICKER_REQUEST_CODE)
            }
        } else {
            openFilePicker()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == FILE_PICKER_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                openFilePicker()
            } else {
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
            .setMessage("Para adjuntar archivos, necesitamos acceso a archivos multimedia.")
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
            .setMessage("No se otorgaron los permisos necesarios para adjuntar archivos.")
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
        val inputStream = requireContext().contentResolver.openInputStream(fileUri)

        if (inputStream != null) {
            val fileName = getFileName(fileUri) // Función para obtener el nombre del archivo
            val outputFile = File(requireContext().filesDir, fileName)

            try {
                val outputStream = FileOutputStream(outputFile)
                val buffer = ByteArray(1024)
                var length: Int

                while (inputStream.read(buffer).also { length = it } > 0) {
                    outputStream.write(buffer, 0, length)
                }

                outputStream.close()
                inputStream.close()

                // Aquí, puedes notificar al usuario que el archivo se ha guardado exitosamente.
                // Por ejemplo, mediante un diálogo o un mensaje en la interfaz de usuario.
                guardyAlertDialog.showErrorMessage("Aviso", "Archivo guardado con éxito.",requireContext())
            } catch (e: Exception) {
                e.printStackTrace()
                // Manejar cualquier excepción que pueda ocurrir al guardar el archivo.
                // Por ejemplo, puedes mostrar un mensaje de error al usuario.
                guardyAlertDialog.showErrorMessage("Aviso", "El archivo no se pudo guardar: ${e.message.toString()}.",requireContext())
            }
        } else {
            // Manejar el caso en el que no se pueda obtener el InputStream del archivo.
            // Puedes mostrar un mensaje de error al usuario.
            guardyAlertDialog.showErrorMessage("Aviso", "El archivo no se pudo guardar",requireContext())
        }
    }

    /**
     * TODO --> Ver como encarar esto
     */
    /*
    private fun saveFileToServer(fileUri: Uri) {
        val inputStream = requireContext().contentResolver.openInputStream(fileUri)

        if (inputStream != null) {
            val fileName = getFileName(fileUri) // Función para obtener el nombre del archivo

            // Crea una solicitud HTTP para cargar el archivo al servidor
            val request = createUploadRequest(inputStream, fileName)

            // Realiza la solicitud HTTP utilizando una biblioteca como Retrofit
            val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL) // Reemplaza BASE_URL con la URL de tu servidor
                .addConverterFactory(GsonConverterFactory.create())
                .build()

            val fileUploadService = retrofit.create(FileUploadService::class.java)

            val call = fileUploadService.uploadFile(request)

            // Ejecuta la solicitud de carga de archivos
            call.enqueue(object : Callback<UploadResponse> {
                override fun onResponse(call: Call<UploadResponse>, response: Response<UploadResponse>) {
                    if (response.isSuccessful) {
                        // Archivo cargado exitosamente en el servidor
                        val uploadResponse = response.body()
                        // Puedes manejar la respuesta del servidor aquí, por ejemplo, obtener la URL del archivo
                        val fileUrl = uploadResponse?.fileUrl
                        // Notificar al usuario sobre el éxito
                        guardyAlertDialog.showSuccessMessage("Éxito", "Archivo cargado con éxito.", requireContext())
                    } else {
                        // Error al cargar el archivo en el servidor
                        guardyAlertDialog.showErrorMessage("Aviso", "Error al cargar el archivo en el servidor.", requireContext())
                    }
                }

                override fun onFailure(call: Call<UploadResponse>, t: Throwable) {
                    // Error de red o de otra naturaleza
                    guardyAlertDialog.showErrorMessage("Aviso", "Error al cargar el archivo: ${t.message}", requireContext())
                }
            })
        } else {
            // Manejar el caso en el que no se pueda obtener el InputStream del archivo.
            // Puedes mostrar un mensaje de error al usuario.
            guardyAlertDialog.showErrorMessage("Aviso", "El archivo no se pudo cargar.", requireContext())
        }
    }

     */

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

    fun onInfoImageClicked(){
        guardyAlertDialog.showErrorMessage("Información", "En este apartado te damos la posibilidad de configurar más tu rutina.",requireContext())
    }

    private fun goToAllRoutines(){
        val action = RoutineCreateFragment2Directions.actionNavigationRoutineCreate2ToNavigationRoutines()
        findNavController().navigate(action)
    }

    fun returnToRoutineCreateFragment1(){
        viewModel.deletePartialRoutine()
        findNavController().navigateUp()
    }

}