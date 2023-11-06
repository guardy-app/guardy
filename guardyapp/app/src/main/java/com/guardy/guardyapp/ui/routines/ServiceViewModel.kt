package com.guardy.guardyapp.ui.routines

import android.app.Application
import androidx.lifecycle.ViewModel
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.ui.maps.LocationService
import kotlinx.coroutines.launch


class ServiceViewModel(application: Application) : AndroidViewModel(application) {
    private val _alreadySentFiles = MutableLiveData<List<FileData>>()
    val alreadySentFiles: LiveData<List<FileData>> get() = _alreadySentFiles

    val filesToDelete = mutableListOf<FileData>()

    private var serviceConnection: ServiceConnection? = null
    private var isBound: Boolean = false
    private var locationService: LocationService? = null


    private val _transactionResult = MutableLiveData<GuardyTransactionResult<Unit>>()
    val transactionResult: LiveData<GuardyTransactionResult<Unit>> = _transactionResult


    fun bindService(context: Context) {


        val intent = Intent(context, LocationService::class.java)
        Log.d("ServiceViewModel", "bindService")
        serviceConnection = object : ServiceConnection {
            override fun onServiceConnected(className: ComponentName, service: IBinder) {
                val binder = service as LocationService.LocalBinder
                locationService = binder.getService()
                isBound = true
                updateAlreadySentFiles()
            }

            override fun onServiceDisconnected(arg0: ComponentName) {
                isBound = false
                locationService = null
            }
        }
        context.bindService(intent, serviceConnection!!, Context.BIND_AUTO_CREATE)
    }

    private val handler = Handler(Looper.getMainLooper())
    private val updateFilesRunnable = object : Runnable {

        override fun run() {
            Log.d("ServiceViewModel", "updateFilesRunnable")
            updateAlreadySentFiles()
            // Schedule the next update after 1/2 minutes
            handler.postDelayed(this, 30000)

        }
    }

    init {
        // Start the periodic updates when the ViewModel is created
        handler.post(updateFilesRunnable)
    }

    fun unbindService(context: Context) {
        if (isBound) {
            context.unbindService(serviceConnection!!)
            isBound = false
        }
    }


    fun updateAlreadySentFiles() {
        Log.d("ServiceViewModel", "updateAlreadySentFiles")
        viewModelScope.launch {
            _alreadySentFiles.value = locationService?.getAlreadySentFiles()
        }
    }

    override fun onCleared() {
        super.onCleared()
        serviceConnection?.let { connection ->
            if (isBound) {
                // Suponiendo que tienes un contexto o usas getApplication<Application>().applicationContext
                val applicationContext = getApplication<Application>().applicationContext
                applicationContext.unbindService(connection)
                isBound = false
            }
        }

        // Stop the periodic updates when the ViewModel is cleared
        handler.removeCallbacks(updateFilesRunnable)

    }

    fun deleteFile(fileData: FileData) {
        filesToDelete.add(fileData)
    }

    fun confirmDeleteFiles() {
        if (filesToDelete.isEmpty()) {
            _transactionResult.value =
                GuardyTransactionResult.Error(Exception("No se seleccionaron archivos a eliminar"))
            return
        }
        _transactionResult.value = GuardyTransactionResult.Loading("Eliminando archivos...")
        viewModelScope.launch {
            when (locationService?.deleteSentFiles(filesToDelete)) {
                true -> {
                    _transactionResult.value = GuardyTransactionResult.Success(Unit)
                    filesToDelete.clear()
                }
                false -> _transactionResult.value =
                    GuardyTransactionResult.Error(Exception("Ocurrió un error y no se pudieron eliminar los archivos, intentá de nuevo"))

                null -> _transactionResult.value =
                    GuardyTransactionResult.Error(Exception("Ocurrió un error y no se pudieron eliminar los archivos, intentá de nuevo"))
            }
        }
    }

}

class ServiceViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ServiceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ServiceViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
