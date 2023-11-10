package com.guardy.guardyapp.ui.routines

import android.app.Dialog
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.DbApplication
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.databinding.ActivityImageDetailBinding
import com.guardy.guardyapp.databinding.FragmentRoutineActivatedFilesBinding
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.model.active_routine.Alarm
import com.guardy.guardyapp.ui.routines.recyclerview.FileAdapter
import com.guardy.guardyapp.ui.routines.recyclerview.FileTypeAdapter

private const val TAG = "RoutineActivatedFilesFragment"

class RoutineActivatedFilesFragment : Fragment() {

    lateinit var alarm: Alarm

    private var _binding: FragmentRoutineActivatedFilesBinding? = null
    private val binding get() = _binding!!

    private val serviceViewModel: ServiceViewModel by activityViewModels {
        ServiceViewModelFactory(requireActivity().application)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoutineActivatedFilesBinding.inflate(inflater, container, false)
        return binding.root
    }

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


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        serviceViewModel.updateAlreadySentFiles()
        serviceViewModel.filesToDelete.value = mutableListOf()

        val newRecyclerView = binding.recyclerView
        val newAdapter = FileAdapter(
            mutableListOf(),
            FileTypeAdapter.CREACION_RUTINA,
            onDeleteClicked = { fileData ->
                deleteFile(fileData)
            },
            onExpandClicked = { fileData ->
                expandImage(fileData)
            },
            null
        )

        newRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        newRecyclerView.adapter = newAdapter

        serviceViewModel.alreadySentFiles.observe(viewLifecycleOwner) { newFiles ->

            Log.d(TAG, "onViewCreated observer: newFiles: $newFiles")
            if (newFiles == null || newFiles.isEmpty()) {
                newRecyclerView.visibility = View.GONE
                binding.tvNoFilesMessage.visibility = View.VISIBLE
                return@observe
            }

            newRecyclerView.visibility = View.VISIBLE
            binding.tvNoFilesMessage.visibility = View.GONE

            // Clear the previous list to avoid duplicates
            newAdapter.fileList.clear()

            // Add the new files
            newAdapter.fileList.addAll(newFiles)

            // Notify the adapter that the data set has changed
            // Not ideal, but the list is small enough that it doesn't matter
            newAdapter.notifyDataSetChanged()
        }

        serviceViewModel.filesToDelete.observe(viewLifecycleOwner) { newFilesToDelete ->
            Log.d(TAG, "onViewCreated observer: newFilesToDelete: $newFilesToDelete")
            if (newFilesToDelete.isNullOrEmpty()) {
                binding.buttonSaveDeleted.isEnabled = false
                binding.buttonSaveDeleted.text = "Eliminar archivos"
                return@observe
            }

            binding.buttonSaveDeleted.isEnabled = true
            binding.buttonSaveDeleted.text = "Eliminar archivos (${newFilesToDelete.size})"
        }

        binding.buttonSaveDeleted.setOnClickListener {
            serviceViewModel.confirmDeleteFiles()
            serviceViewModel.transactionResult.observe(viewLifecycleOwner) { result ->
                when (result) {
                    is GuardyTransactionResult.Loading -> {
                        binding.buttonSaveDeleted.isEnabled = false
                        binding.buttonSaveDeleted.text = "Eliminando archivos..."
                    }

                    is GuardyTransactionResult.Success -> {
                        Toast.makeText(
                            requireContext(),
                            "Archivos eliminados correctamente",
                            Toast.LENGTH_SHORT
                        ).show()
                        binding.buttonSaveDeleted.isEnabled = true
                        binding.buttonSaveDeleted.text = "Eliminar archivos"
                    }

                    is GuardyTransactionResult.Error -> {
                        binding.buttonSaveDeleted.isEnabled = true
                        binding.buttonSaveDeleted.text = "Eliminar archivos"
                    }

                    is GuardyTransactionResult.UserError -> {
                        binding.buttonSaveDeleted.isEnabled = true
                        binding.buttonSaveDeleted.text = "Eliminar archivos"
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        serviceViewModel.updateAlreadySentFiles()
    }

    private fun deleteFile(fileData: FileData) {
        Log.d(TAG, "deleteFile: $fileData")
        serviceViewModel.deleteFile(fileData)
    }


}