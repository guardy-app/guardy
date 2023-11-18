package com.guardy.guardyapp.ui.routines

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.daos.ServiceDao
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.model.FileDataCRUD
import com.guardy.guardyapp.model.active_routine.Alarm
import com.guardy.guardyapp.model.active_routine.UserLiveDataPublication
import com.guardy.guardyapp.ui.maps.LiveUserDataRepository
import kotlinx.coroutines.launch


class ServiceViewModel(private val serviceDao: ServiceDao) : ViewModel() {
    private val _alreadySentFiles = MutableLiveData<List<FileData>>()
    val alreadySentFiles: LiveData<List<FileData>> get() = _alreadySentFiles
    val filesToDelete = MutableLiveData<List<FileData>>()

    private val _transactionResult = MutableLiveData<GuardyTransactionResult<Unit>>()
    val transactionResult: LiveData<GuardyTransactionResult<Unit>> = _transactionResult
    lateinit var alarm: Alarm


    fun initOnAlarm(alarm :Alarm) {
        this.alarm = alarm
        // Observe the Flow of sent files from the database
        viewModelScope.launch {
            serviceDao.getFilesSentToServerForAlarm(alarm.alarmId).collect { sentFiles ->

                val sentFilesToShow = sentFiles.distinctBy { fileData ->
                    fileData.fileName
                }

                sentFilesToShow.forEach { fileData ->
                    fileData.populateBytesBase64()
                }

                _alreadySentFiles.value = sentFilesToShow

            }
        }
    }

    fun deleteFile(fileData: FileData) {
        if(filesToDelete.value != null && filesToDelete.value!!.contains(fileData)) {
            return
        }

        filesToDelete.value = filesToDelete.value?.plus(fileData)
    }

    private suspend fun deleteSentFiles(filesToDelete: List<FileData>): Boolean {
        // create a new list with filedataCRUD
        val filesToDeleteWithCRUD = filesToDelete.map { fileData ->
            fileData.copy(fileDataCRUD = FileDataCRUD.DELETE, metadata = null, fileBytesBase64 = "")
        }

        val userLiveDataPublication = UserLiveDataPublication(
            listOf(),
            filesToDeleteWithCRUD,
            alarm.alarmId,
            alarm.routineId,
        )

        return LiveUserDataRepository.sendUserLiveDataPublication(
            userLiveDataPublication,
            isInBound = true,
            alarm = alarm,
            doBucketing = false
        )
    }


    fun confirmDeleteFiles() {

        _transactionResult.value = GuardyTransactionResult.Loading("Eliminando archivos...")
        viewModelScope.launch {

            val result = deleteSentFiles(filesToDelete.value ?: listOf())

            if (result) {
                filesToDelete.value?.forEach { fileData ->
                    serviceDao.deleteSentFile(fileData.id)
                }

                _transactionResult.value = GuardyTransactionResult.Success(Unit)
                filesToDelete.value = listOf()

            } else {
                _transactionResult.value =
                    GuardyTransactionResult.Error(Exception("Ocurrió un error y no se pudieron eliminar los archivos, intentá de nuevo"))
            }
        }
    }

}


/**
 * Factory class to instantiate the [ViewModel] instance.
 */
class ServiceViewModelFactory(private val serviceDao: ServiceDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ServiceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ServiceViewModel(serviceDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
