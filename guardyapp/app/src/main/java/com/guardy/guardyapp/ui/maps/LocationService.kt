package com.guardy.guardyapp.ui.maps

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.media.ExifInterface
import android.os.BatteryManager
import android.os.Binder
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.CallLog
import android.util.Base64
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.LocationServices
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.data.GuardyRoomDatabase
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.model.FileMetaData
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.active_routine.AlarmStatus
import com.guardy.guardyapp.model.active_routine.EVENT
import com.guardy.guardyapp.model.active_routine.INVALID_LOCATION_VALUE
import com.guardy.guardyapp.model.active_routine.UserLiveData
import com.guardy.guardyapp.model.active_routine.UserLiveDataEvent
import com.guardy.guardyapp.utils.TimeFormatterUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream


class LocationService : Service() {

    // General
    private lateinit var alarmId: String

    // Flags to track receiver registration
    private var isEventReceiverRegistered = false
    private var isPhotoUploaderInitialized = false

    private val routineDao: RoutineDao by lazy {
        GuardyRoomDatabase.getDatabase(applicationContext).routineDao()
    }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Location
    private lateinit var locationClient: LocationClient
    private var liveUserDataRepository = LiveUserDataRepository(this)

    // Call log
    private lateinit var callLogObserver: CallLogObserver

    // Screen on/off receiver
    private lateinit var eventReceiver: EventReceiver


    private lateinit var photoUploader: PhotoUploader


    // Binder given to clients
    private val binder = LocalBinder()

    inner class LocalBinder : Binder() {
        fun getService(): LocationService = this@LocationService
    }

    override fun onBind(intent: Intent): IBinder {
        return binder
    }

    // Método para exponer la lista de archivos ya enviados
    // Esto es para que el usuario se pueda arrepentir de haber enviado un archivo y borrarlo
    // Esto tiene un bug, si el servicio se meure (porque el usuario lo mata o porque se reinicia el teléfono)
    // la lista de archivos ya enviados se pierde
    // Se puede hacer algun fix storeando esta lista en shared preferences o en la base de datos, pero no es prioridad
    suspend fun getAlreadySentFiles(): MutableList<FileData> {
        val alreadySentFilePaths = liveUserDataRepository.getAlreadySentFiles()
        val alreadySentFiles = mutableListOf<FileData>()
        alreadySentFilePaths.forEach { filePath ->
            alreadySentFiles.add(newFileData(filePath))
        }
        return alreadySentFiles
    }

    private fun initializeBasedOnAlarmID(alarmId: String) {
        Log.d(TAG, "initializeBasedOnAlarmID")

        serviceScope.launch {

            // Fetch alarm as it is needed in the liveUserDataRepository
            val alarmFlow = routineDao.getAlarm(alarmId)
            alarmFlow.onEach { alarm ->
                liveUserDataRepository.alarm = alarm
            }.launchIn(serviceScope)

            // Fetch routineSafeLocation as it is needed in the liveUserDataRepository
            //  This might be null if the user has not set a safe location, no problem with that
            val sensibleDataFlow = routineDao.getRoutineSensibleDataForAlarm(alarmId)
            sensibleDataFlow.onEach { routineSensibleData ->
                routineSensibleData.routineSafeLocation?.let {
                    liveUserDataRepository.routineSafeLocation = it
                }
            }.launchIn(serviceScope)

            // Fetch routine as it is needed to initialize this service
            val routineFlow = routineDao.getRoutineFromAlarmId(alarmId)
            routineFlow.onEach { routine ->
                initializeBasedOnRoutine(routine)
            }.launchIn(serviceScope)
        }
    }


    private fun initializeBasedOnRoutine(routine: Routine) {

        Log.d(TAG, "initializeBasedOnRoutine: $routine")

        // Create the notification
        val notificationTitle = TokenManager.getSubtleNotificationTitle()
        val notificationMessage = TokenManager.getSubtleNotificationMessage()

        val notification =
            NotificationCompat.Builder(this, "location")
                .setContentTitle(notificationTitle ?: "Rutina en curso")
                .setContentText(notificationMessage ?: "La rutina ${routine.name} se encuentra en curso")
                .setSmallIcon(R.drawable.logo_guardy)
                .setAutoCancel(false)
                .setOngoing(true)

        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (routine.isLocationBased || routine.shareLocationHistory) {

            // Create the LocationClient and MapRepository
            locationClient = DefaultLocationClient(
                applicationContext,
                LocationServices.getFusedLocationProviderClient(applicationContext)
            )

            locationClient.getLocationUpdates(15000L) // TODO: cada 15 segundos es muy poco?, solo para testing
                .catch { e -> e.printStackTrace() }.onEach { location ->
                    val lat = location.latitude
                    val long = location.longitude

                    var updatedNotificationMessage = notificationMessage
                    if (updatedNotificationMessage == null) {
                        val lastLocationTime =
                            TimeFormatterUtil.unixTimestampToUserTimezone(System.currentTimeMillis())


                        val lastSentLivedata =
                            liveUserDataRepository.lastSuccessfullySentUserLiveData?.let {
                                "Horario de ultimo paquete enviado ${
                                    TimeFormatterUtil.unixTimestampToUserTimezone(it)
                                }\n"
                            } ?: "" // If null, set to an empty string

                        updatedNotificationMessage =
                            "Horario de ultima ubicación registrada $lastLocationTime\n" +
                                    lastSentLivedata +
                                    "Ubicación actual: $lat, $long"

                    }


                    notification.setContentTitle(notificationTitle ?: "Rutina en curso")
                    notification.setContentText(updatedNotificationMessage)
                    notification.setOngoing(true)

                    // Agregar ultima ubicacion registrada y ultimo envio de datos?
                    Log.d(TAG, "getLocationUpdates - last location: $lat, $long")
                    val userLiveData = UserLiveData(
                        lat,
                        long,
                        location.time,
                        alarmId,
                        batteryPercentage = batteryLevel ?: getBattery(applicationContext)
                    )
                    liveUserDataRepository.addCurrentLocation(userLiveData)
                    notificationManager.notify(1984874, notification.build())
                }.launchIn(serviceScope)
        }
        liveUserDataRepository.triggerSendUserLiveDataToBackendScheduled(1) // TODO: cada un minuto es muy poco, solo para testing
        startForeground(1984874, notification.build())


        // Create and register the CallLogObserver
        if (routine.shareEvents && !isEventReceiverRegistered) {
            Log.d(TAG, "initializeBasedOnRoutine: shareEvents")
            callLogObserver =
                CallLogObserver(Handler(Looper.getMainLooper()), applicationContext, this)
            contentResolver.registerContentObserver(
                CallLog.Calls.CONTENT_URI,
                true,
                callLogObserver
            )

            // Register the screen on/off receiver
            eventReceiver = EventReceiver(this)
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_BATTERY_CHANGED)
            }
            registerReceiver(eventReceiver, filter)
            isEventReceiverRegistered = true
        }

        if (routine.sharesLivePictures && !isPhotoUploaderInitialized) {
            Log.d(TAG, "initializeBasedOnRoutine: sharesLivePictures")
            // Create and register the PhotoUploader
            photoUploader = PhotoUploader(applicationContext)
            photoUploader.startMonitoring()
            isPhotoUploaderInitialized = true

        }
    }


    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand")

        getSharedPreferences("ServicePrefs", Context.MODE_PRIVATE)

        when (intent?.action) {
            ACTION_START -> {
                alarmId = intent.getStringExtra("alarmId").toString()
                initializeBasedOnAlarmID(alarmId)
            }

            ACTION_STOP -> {
                stop()
            }
        }

        return super.onStartCommand(intent, flags, startId)
    }

    fun triggerAlarmOnDB() {
        Log.d("LocationService", "triggerAlarmOnDB")
        serviceScope.launch {
            val alarm = routineDao.getAlarm(alarmId).first()
            alarm.stateType = AlarmStatus.LOCATION_TRIGGERED
            routineDao.updateAlarm(alarm)
            Log.d(TAG, "triggerAlarmOnDB. Alarm updated")
        }
    }

    private fun stop() {
        Log.d(TAG, "stop")
        liveUserDataRepository.stopTrigger()
        stopForeground(STOP_FOREGROUND_REMOVE)  // Removes the notification
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()

        if (isPhotoUploaderInitialized) {
            photoUploader.stopMonitoring()
            isPhotoUploaderInitialized = false
        }

        if (isEventReceiverRegistered) {
            contentResolver.unregisterContentObserver(callLogObserver)
            unregisterReceiver(eventReceiver)
            isEventReceiverRegistered = false
        }

        serviceScope.cancel()
    }

    // This method will be called from CallLogObserver and screenReceiver
    fun newEvent(epoch: Long, userLiveDataEvent: UserLiveDataEvent) {

        // if alarmid has not been initialzed, return
        if (!this::alarmId.isInitialized) {
            Log.d(TAG, "newEvent: alarmId not initialized")
            return
        }

        Log.d(TAG, "userLiveDataEvent: $userLiveDataEvent")
        serviceScope.launch {
            // You might want to get the last known location
            val lastLocation = getLastLocation()
            if (lastLocation != null) {
                val userLiveData = UserLiveData(
                    lastLocation.latitude,
                    lastLocation.longitude,
                    epoch,
                    alarmId,
                    batteryPercentage = batteryLevel ?: getBattery(applicationContext),
                    event = userLiveDataEvent,
                )
                liveUserDataRepository.addCurrentLocation(userLiveData)
            } else {
                // Handle the case where the location is null
                // Maybe log an error or try to handle it in some other way
                Log.d(TAG, "Last location is null")
            }
        }
    }

    private suspend fun getLastLocation(): Location? {
        if (!this::locationClient.isInitialized) {
            Log.d(TAG, "getLastLocation: locationClient not initialized")
            return null
        }
        return locationClient.getLastLocation()
    }

    private fun convertExifLatLonToDecimal(
        degrees: String?, minutes: String?, seconds: String?
    ): Double {
        if (degrees == null || minutes == null || seconds == null) return INVALID_LOCATION_VALUE

        return try {
            val d = degrees.split("/").let { it[0].toDouble() / it[1].toDouble() }
            val m = minutes.split("/").let { it[0].toDouble() / it[1].toDouble() }
            val s = seconds.split("/").let { it[0].toDouble() / it[1].toDouble() }

            d + m / 60.0 + s / 3600.0
        } catch (e: Exception) {
            Log.d(TAG, "Error converting exif lat/lon to decimal")
            INVALID_LOCATION_VALUE
        }
    }

    // TODO: should return ?FileData instead of FileData
    //  because it can return null if the image is not found
    //  handle appropriately
    private fun newFileData(imagePath: String): FileData {
        Log.d(TAG, "newImageFile: $imagePath")


        //val imageFile = compressImageToMaxSize(File(imagePath), 1024)
        val imageFile = File(imagePath)

        val exif = ExifInterface(imagePath)
        val dateTaken = exif.getAttribute(ExifInterface.TAG_DATETIME)

        // Convert the image to Base64
        val byteArray = imageFile.readBytes()
        val base64String = Base64.encodeToString(byteArray, Base64.DEFAULT)

        val latitudeParts =
            exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE)?.split(",")?.toTypedArray()
        val longitudeParts =
            exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE)?.split(",")?.toTypedArray()

        return FileData(
            imagePath,
            base64String,
            metadata = FileMetaData(
                TimeFormatterUtil.convertExifDateToUnixTimestamp(dateTaken),
                "image",
                imageFile.length().toString(),
                convertExifLatLonToDecimal(
                    latitudeParts?.get(0), latitudeParts?.get(1), latitudeParts?.get(2)
                ),
                convertExifLatLonToDecimal(
                    longitudeParts?.get(0), longitudeParts?.get(1), longitudeParts?.get(2)
                )
            )
        )
    }


    private fun getBattery(context: Context): Int {
        val batteryStatus: Intent? =
            IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { intentFilter ->
                context.registerReceiver(null, intentFilter)
            }
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1

        Log.d(TAG, "Battery: $level, $scale")
        return if (level != -1 && scale != -1) {
            (level * 100 / scale.toFloat()).toInt()
        } else {
            50
        }
    }

    private var batteryLevel: Int? = null

    fun currentBatteryLevel(batteryPctInt: Int) {
        batteryLevel = batteryPctInt

        // If battery level is multiple of 10, send an event
        if (batteryPctInt % 10 == 0) {
            val eventData = "Bateria al $batteryPctInt%"
            val userLiveDataEvent =
                UserLiveDataEvent(EVENT.BATTERY_CHARGING, "PERC_CHANGE", eventData)
            val epoch = System.currentTimeMillis()
            newEvent(epoch, userLiveDataEvent)
        }

    }

    fun filesToSend(alreadySentFiles: List<String>): List<FileData> {

        if (!this::photoUploader.isInitialized) {
            Log.d(TAG, "extraUserLiveDataToSend, photoUploader not initialized")
            return listOf()
        }

        Log.d(TAG, "extraUserLiveDataToSend, alreadySentFiles: $alreadySentFiles")

        val myFilesToSend = mutableListOf<FileData>()
        val allImagePaths = photoUploader.getAllImagePaths()
        allImagePaths.forEach { imagePath ->
            if (!alreadySentFiles.contains(imagePath)) {
                myFilesToSend.add(newFileData(imagePath))
            }
        }
        Log.d(TAG, "filesToSend: ${myFilesToSend.size}")
        return myFilesToSend
    }


    fun compressImageToMaxSize(imageFile: File, maxSizeKB: Int): File {
        // TODO: estaria bueno agreagr esto a la hora de abrir una imagen en newFileData
        //  El tema es que cuando lo usa me dan error de concurrencia y no se porque
        Log.d(
            PhotoUploader.TAG,
            "compressImageToMaxSize, imageFile: $imageFile, maxSizeKB: $maxSizeKB"
        )
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = false
            inSampleSize = 1
        }

        val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath, options)
        val baos = ByteArrayOutputStream()

        var quality = 100
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)

        while (baos.toByteArray().size / 1024 > maxSizeKB && quality > 0) {
            baos.reset()
            quality -= 5
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        }

        val compressedFile = File(imageFile.parent, "compressed_${imageFile.name}")
        FileOutputStream(compressedFile).use {
            baos.writeTo(it)
        }

        bitmap.recycle()

        Log.d(PhotoUploader.TAG, "compressImageToMaxSize, compressedFile: $compressedFile")
        return compressedFile
    }


    suspend fun deleteSentFiles(filesToDelete: List<FileData>): Boolean {
        return liveUserDataRepository.deleteSentFiles(filesToDelete)

    }


    companion object {
        const val TAG = "LocationService"
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
    }
}