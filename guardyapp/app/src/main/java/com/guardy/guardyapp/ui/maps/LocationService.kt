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
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.google.android.gms.location.LocationServices
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.data.GuardyRoomDatabase
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.ServiceDao
import com.guardy.guardyapp.model.FileData
import com.guardy.guardyapp.model.FileMetaData
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.model.active_routine.AlarmStatus
import com.guardy.guardyapp.model.active_routine.EVENT
import com.guardy.guardyapp.model.active_routine.INVALID_LOCATION_VALUE
import com.guardy.guardyapp.model.active_routine.UserLiveData
import com.guardy.guardyapp.model.active_routine.UserLiveDataEvent
import com.guardy.guardyapp.services.TriggerLocationAlarmWorker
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
import java.util.concurrent.TimeUnit


class LocationService : Service() {

    // General
    private lateinit var alarmId: String
    private var alarmTimeStamp: Long = 0L

    // Flags to track receiver registration
    private var isEventReceiverRegistered = false
    private var isPhotoUploaderInitialized = false

    private val routineDao: RoutineDao by lazy {
        GuardyRoomDatabase.getDatabase(applicationContext).routineDao()
    }

    private lateinit var serviceDao: ServiceDao

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Location
    private lateinit var locationClient: LocationClient
    private lateinit var liveUserDataRepository: LiveUserDataRepository

    // Call log
    private lateinit var callLogObserver: CallLogObserver

    // Screen on/off receiver
    private lateinit var eventReceiver: EventReceiver


    private lateinit var photoUploader: PhotoUploader
    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private val defaultNotificationTitle by lazy {
        TokenManager.getSubtleNotificationTitle()
    }

    private val defaultNotificationMessage by lazy {
        TokenManager.getSubtleNotificationMessage()
    }

    private var isRunning = false


    // Binder given to clients
    private val binder = LocalBinder()

    inner class LocalBinder : Binder() {
        fun getService(): LocationService = this@LocationService
    }

    override fun onBind(intent: Intent): IBinder {
        return binder
    }

    override fun onCreate() {
        super.onCreate()
        serviceDao = GuardyRoomDatabase.getDatabase(applicationContext).serviceDao()
        liveUserDataRepository = LiveUserDataRepository(this, serviceDao)
    }

    private fun initializeBasedOnAlarmID(alarmId: String) {
        Log.d(TAG, "initializeBasedOnAlarmID")

        serviceScope.launch {

            // Fetch alarm as it is needed in the liveUserDataRepository
            val alarmFlow = routineDao.getAlarm(alarmId)
            alarmFlow.onEach { alarm ->
                liveUserDataRepository.alarm = alarm
                alarmTimeStamp = alarm.creationTime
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

        val notificationBuilder =
            NotificationCompat.Builder(this, "location")
                .setContentTitle(defaultNotificationTitle ?: "Rutina en curso")
                .setContentText(
                    defaultNotificationMessage ?: "La rutina ${routine.name} se encuentra en curso"
                )
                .setSmallIcon(R.drawable.logo_guardy)
                .setAutoCancel(false)
                .setOngoing(true)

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
                }.launchIn(serviceScope)
        }
        liveUserDataRepository.triggerSendUserLiveDataToBackendScheduled(1) // TODO: cada un minuto es muy poco, solo para testing
        startForeground(NOTIFICATION_ID_RUNNING_SERVICE, notificationBuilder.build())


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

    fun updateNotification(
        lastSuccessfullySentUserLiveData: Long,
        isLastSuccessful: Boolean
    ) {

        if (!isRunning) {
            // If the service is not running, do nothing
            // en teoria nadie deberia llamar a este metodo si ya se apago el service
            // pero como que el repository sigue corriendo por algun motivo y llama a este metodo
            // capaz empezo a correr mientras este se apagaba y le queda un run que esta a medio camino?

            Log.d(TAG, "updateNotification: not running")
            return
        }

        val notificationBuilder =
            NotificationCompat.Builder(this, "location")
                .setSmallIcon(R.drawable.logo_guardy)
                .setAutoCancel(false)

        var updatedNotificationMessage = defaultNotificationMessage
        if (updatedNotificationMessage == null) {
            updatedNotificationMessage = "Horario de ultimo paquete enviado ${
                TimeFormatterUtil.unixTimestampToUserTimezone(lastSuccessfullySentUserLiveData)
            }\n"
        }

        if (!isLastSuccessful) {
            updatedNotificationMessage += "Hubo un problema al enviar el ultimo paquete a las ${
                TimeFormatterUtil.unixTimestampToUserTimezone(
                    System.currentTimeMillis()
                )
            }"
        }

        notificationBuilder.setContentTitle(defaultNotificationTitle ?: "Rutina en curso")
        notificationBuilder.setContentText(updatedNotificationMessage)
        notificationBuilder.setOngoing(true)
        notificationManager.notify(NOTIFICATION_ID_RUNNING_SERVICE, notificationBuilder.build())
    }


    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand")

        getSharedPreferences("ServicePrefs", Context.MODE_PRIVATE)

        when (intent?.action) {
            ACTION_START -> {
                isRunning = true
                alarmId = intent.getStringExtra("alarmId").toString()
                initializeBasedOnAlarmID(alarmId)
            }

            ACTION_STOP -> {
                isRunning = false
                stop()
            }
        }

        return super.onStartCommand(intent, flags, startId)
    }

    fun localInformInBound() {
        Log.d("LocationService", "localInformInBound")
        serviceScope.launch {
            val alarm = routineDao.getAlarm(alarmId).first()
            if (!alarm.isPendingLocationTrigger()) {
                Log.d(TAG, "localInformInBound. Alarm already triggered")
                return@launch
            }

            // Update alarm state to ACTIVE
            alarm.stateType = AlarmStatus.ACTIVE
            alarm.updateTime = System.currentTimeMillis()

            routineDao.updateAlarm(alarm)
            Log.d(TAG, "localInformInBound. Alarm updated")

            // Send user notification
            val notificationTitle =
                defaultNotificationTitle ?: "La alerta no será disparada"
            val notificationMessage =
                "La alarma no se disparará mientras ya que se regresÓ a la zona segura"

            val notification =
                NotificationCompat.Builder(this@LocationService, "location")
                    .setContentTitle(notificationTitle)
                    .setContentText(notificationMessage)
                    .setSmallIcon(R.drawable.logo_guardy)

            notificationManager.notify(NOTIFICATION_ID_WARNING, notification.build())

        }
    }

    /*
    * This method is called when the user is out of the safe location bounds
    * If the user alarm is already triggered/out of bound, it does nothing
    *
    * If the user alarm is not triggered, it informs the user that he is out of bounds via notification
    * and updates the alarm state to LOCATION_TRIGGERED_HOLD
    * Also sets a timer for 5 minutes, after which it will locally trigger the alarm
     */
    fun localInformOutOfBound() {
        Log.d("LocationService", "localInformOutOfBound")
        serviceScope.launch {
            val alarm = routineDao.getAlarm(alarmId).first()
            if (alarm.isPendingLocationTrigger() || alarm.isTriggered()) {
                Log.d(TAG, "localInformOutOfBound. Alarm already triggered")
                return@launch
            }

            // Update alarm state to LOCATION_TRIGGERED_HOLD
            alarm.stateType = AlarmStatus.LOCATION_TRIGGERED_HOLD
            alarm.updateTime = System.currentTimeMillis()

            routineDao.updateAlarm(alarm)
            Log.d(TAG, "localInformOutOfBound. Alarm updated")

            // Send user notification
            val notificationTitle =
                defaultNotificationTitle ?: "Zona segura excedida"
            val notificationMessage =
                "La alarma se disparará en $MINUTES_UNTIL_ALARM_TRIGGERS minutos si no se desactiva o se vuelve a la zona segura"


            // Set a timer for MINUTES_UNTIL_ALARM_TRIGGERS minutes, after which it will locally trigger the alarm
            scheduleAlarmTrigger(notificationTitle, alarmId)


            val notification =
                NotificationCompat.Builder(this@LocationService, "location")
                    .setContentTitle(notificationTitle)
                    .setContentText(notificationMessage)
                    .setSmallIcon(R.drawable.logo_guardy)
                    .setAutoCancel(false)

            notificationManager.notify(NOTIFICATION_ID_WARNING, notification.build())

        }
    }


    private fun scheduleAlarmTrigger(title: String, alarmId: String) {
        // similar to scheduleWarningNotification in RoutineDetailFragment
        val data = Data.Builder()
        data.putString("alarmId", alarmId)
        data.putInt("notificationId", NOTIFICATION_ID_WARNING)
        data.putInt("minutesUntilAlarmTriggers", MINUTES_UNTIL_ALARM_TRIGGERS)
        data.putString("title", title)

        val workRequest = OneTimeWorkRequestBuilder<TriggerLocationAlarmWorker>()
            .setInputData(data.build())
            .setInitialDelay(MINUTES_UNTIL_ALARM_TRIGGERS.toLong(), TimeUnit.MINUTES)
            .build()

        applicationContext?.let { WorkManager.getInstance(it).enqueue(workRequest) }

    }

    private fun stop() {

        Log.d(TAG, "stop")
        liveUserDataRepository.stopTrigger()

        stopForeground(STOP_FOREGROUND_REMOVE)  // Removes the notification
        notificationManager.cancel(NOTIFICATION_ID_RUNNING_SERVICE)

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

    private fun newFileData(imagePath: String): FileData? {
        Log.d(TAG, "newImageFile: $imagePath")


        //val imageFile = compressImageToMaxSize(File(imagePath), 1024)
        val imageFile = File(imagePath)

        if (!imageFile.exists()) {
            Log.d(TAG, "newImageFile: imageFile does not exist")
            return null
        }

        val exif = ExifInterface(imagePath)
        val dateTaken = exif.getAttribute(ExifInterface.TAG_DATETIME)

        val latitudeParts =
            exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE)?.split(",")?.toTypedArray()
        val longitudeParts =
            exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE)?.split(",")?.toTypedArray()

        val fileData = FileData(
            fileName = imagePath,
            alarmId = alarmId,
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

        fileData.populateBytesBase64()

        return fileData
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
                val fileData = newFileData(imagePath)
                if (fileData != null) {
                    Log.d(TAG, "extraUserLiveDataToSend, fileData: $fileData")
                    val dateTaken = fileData.metadata?.timestamp
                    if (dateTaken == null || alarmTimeStamp == 0L) {
                        Log.d(
                            TAG,
                            "extraUserLiveDataToSend, dateTaken or alarmTimeStamp is null. Not checking"
                        )
                        myFilesToSend.add(fileData)
                    } else {
                        if (dateTaken > alarmTimeStamp) {
                            Log.d(
                                TAG,
                                "extraUserLiveDataToSend, dateTaken > alarmTimeStamp. Adding"
                            )
                            myFilesToSend.add(fileData)
                        } else {
                            Log.d(
                                TAG,
                                "extraUserLiveDataToSend, dateTaken <= alarmTimeStamp. Not adding"
                            )
                        }
                    }
                }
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


    companion object {
        const val TAG = "LocationService"
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val NOTIFICATION_ID_RUNNING_SERVICE = 684681386
        const val NOTIFICATION_ID_WARNING = 684681387
        const val MINUTES_UNTIL_ALARM_TRIGGERS = 5
    }
}