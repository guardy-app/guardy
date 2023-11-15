package com.guardy.guardyapp.ui.maps

import android.util.Log
import com.google.android.gms.maps.model.LatLng
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.ServiceDao
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.model.FileDataCRUD
import com.guardy.guardyapp.model.RoutineSafeLocation
import com.guardy.guardyapp.model.active_routine.Alarm
import com.guardy.guardyapp.model.active_routine.UserLiveData
import com.guardy.guardyapp.model.active_routine.UserLiveDataPublication
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.alarms.EncryptedUserLiveDataPost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.Timer
import java.util.TimerTask

class LiveUserDataRepository(
    private val locationService: LocationService, private val serviceDao: ServiceDao
) {
    private val userLiveDataCurrent: MutableList<UserLiveData> = mutableListOf()
    private val alreadySentFiles: MutableList<String> =
        Collections.synchronizedList(mutableListOf())

    private var lastSuccessfullySentUserLiveData: Long = System.currentTimeMillis()


    private var timer = Timer()
    private var isInBoundLast = true

    var routineSafeLocation: RoutineSafeLocation? = null
    var alarm: Alarm? = null

    fun triggerSendUserLiveDataToBackendScheduled(frequency: Long) {
        Log.d(TAG, "triggerLocation")
        val scope = CoroutineScope(Dispatchers.Default)
        timer.scheduleAtFixedRate(object : TimerTask() {
            override fun run() {
                scope.launch {
                    sendUserLiveDataToBackend()
                }
            }
        }, 5, frequency * 60 * 1000)
    }

    fun stopTrigger() {
        Log.d(TAG, "stopTrigger")
        timer.cancel()
    }

    fun addCurrentLocation(location: UserLiveData) {
        userLiveDataCurrent.add(location)
    }

    private fun isLastLocationInBound(): Boolean {
        Log.d(TAG, "isLastLocationInBound. routineSafeLocation: $routineSafeLocation")
        if (routineSafeLocation != null) {
            val lastLocation = userLiveDataCurrent.last()
            return routineSafeLocation!!.isPointWithinRange(
                LatLng(
                    lastLocation.latitude,
                    lastLocation.longitude
                )
            )
        }
        return false
    }


    private suspend fun sendUserLiveDataToBackend() {

        if (userLiveDataCurrent.isEmpty()) {
            Log.d(TAG, "sendUserLiveDataToBackend: userLiveDataCurrent is empty")
            return
        }

        Log.d(TAG, "sendUserLiveDataToBackend")

        try {

            var isInBound = true
            if (routineSafeLocation != null) {
                isInBound = isLastLocationInBound()
            }

            Log.d(TAG, "sendUserLiveDataToBackend: isInBound: $isInBound")

            // Send main user live data and trigger alarm if success
            val userLiveDataToSend = userLiveDataCurrent.toList()

            val filesToSend =
                locationService.filesToSend(alreadySentFiles)


            Log.d(
                TAG,
                "I have to send '${userLiveDataToSend.size}' UserLiveData instances, and '${filesToSend.size}' files"
            )

            val userLiveDataPublication = UserLiveDataPublication(
                userLiveDataToSend,
                filesToSend,
                alarm!!.alarmId,
                alarm!!.routineId,
            )

            val wasSuccessful =
                sendUserLiveDataPublication(userLiveDataPublication, isInBound, alarm!!)

            if (wasSuccessful) {
                lastSuccessfullySentUserLiveData = System.currentTimeMillis()


                if (isInBound != isInBoundLast) {
                    Log.d(TAG, "isInBound changed to $isInBound")
                    if (isInBound) {
                        locationService.localInformInBound()
                    } else {
                        locationService.localInformOutOfBound()
                    }
                }


                userLiveDataToSend.forEach { userLiveData ->
                    userLiveDataCurrent.remove(userLiveData)
                }

                filesToSend.forEach { fileData ->
                    Log.d(TAG, "Successfully sent file $fileData")

                    // cleaning fileData before storing in db
                    fileData.fileBytesBase64 = null

                    serviceDao.insertSentFile(fileData)
                    alreadySentFiles.add(fileData.fileName)
                }

            } else {
                // TODO: ver que hacer si esto falla, agregar una notificacion?
                Log.e(TAG, "sendUserLiveDataToBackend was not successfull")
            }

            locationService.updateNotification(lastSuccessfullySentUserLiveData, wasSuccessful)


        } catch (e: Exception) {
            Log.d(TAG, "Exception send list location to backend: ${e.message}")
            e.printStackTrace()
        }
    }

    suspend fun deleteSentFiles(filesToDelete: List<FileData>): Boolean {
        // create a new list with filedataCRUD
        val filesToDeleteWithCRUD = filesToDelete.map { fileData ->
            fileData.copy(fileDataCRUD = FileDataCRUD.DELETE, metadata = null, fileBytesBase64 = "")
        }

        val userLiveDataPublication = UserLiveDataPublication(
            listOf(),
            filesToDeleteWithCRUD,
            alarm!!.alarmId,
            alarm!!.routineId,
        )

        return sendUserLiveDataPublication(
            userLiveDataPublication,
            isInBound = true,
            alarm = alarm!!,
            doBucketing = false
        )

    }


    companion object {
        private const val TAG = LocationService.TAG + "_MapRepository"

        suspend fun sendUserLiveDataPublication(
            userLiveDataPublication: UserLiveDataPublication,
            isInBound: Boolean,
            alarm: Alarm,
            doBucketing: Boolean = true
        ): Boolean {
            Log.d(TAG, "doSend: Starting to send UserLiveDataPublication...")

            // Bucket the userLiveDataPublication
            val instancesToSend = if (doBucketing) {
                userLiveDataPublication.bucketing()
            } else {
                listOf(userLiveDataPublication)
            }

            Log.d(
                TAG,
                "doSend: Bucketed UserLiveDataPublication into ${instancesToSend.size} instances"
            )

            var wasSuccess = true
            alarm.friendIdToPublicKey.forEach { (id, publicKey) ->
                for (instance in instancesToSend) {
                    try {
                        Log.d(TAG, "doSend: Sending data to friend with ID: $id")

                        val request = EncryptedUserLiveDataPost.create(
                            alarm.alarmId,
                            id,
                            instance,
                            publicKey,
                            isInBound
                        )

                        val response = ServerApi.retrofitService.postAlarmUserLiveData(
                            "Bearer ${TokenManager.getToken().toString()}",
                            request
                        )

                        if (!response.isSuccessful) {
                            Log.e(
                                TAG,
                                "doSend: Failed to send data to friend with ID: $id. Error code: ${response.code()}"
                            )
                            wasSuccess = false
                        } else {
                            Log.d(TAG, "doSend: Successfully sent data to friend with ID: $id")
                        }
                    } catch (e: Exception) {
                        Log.e(
                            TAG,
                            "doSend: Error while sending data to friend with ID: $id. Message: ${e.message}",
                            e
                        )
                        wasSuccess = false
                    }
                }
            }

            Log.d("doSend", "Finished sending UserLiveDataPublication. Success: $wasSuccess")
            return wasSuccess
        }


    }

}