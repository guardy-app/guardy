package com.guardy.guardyapp.ui.maps

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.CallLog
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.LocationServices
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.data.dbs.GuardyRoomDatabase
import com.guardy.guardyapp.model.AlarmStatus
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.model.UserLiveDataEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch


class LocationService : Service() {

    // General
    private lateinit var alarmId : String
    private lateinit var routineDao: RoutineDao
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Location
    private lateinit var locationClient: LocationClient
    private lateinit var mapRepository : MapRepository

    // Call log
    private lateinit var callLogObserver: CallLogObserver

    // Screen on/off receiver
    private lateinit var eventReceiver : EventReceiver




    override fun onBind(p0: Intent?): IBinder? {
        return null
    }

    override fun onCreate() {
        super.onCreate()

        // TODO: check if the user has selected each of the modes

        // Create the LocationClient and MapRepository
        locationClient = DefaultLocationClient(
            applicationContext,
            LocationServices.getFusedLocationProviderClient(applicationContext)
        )
        mapRepository = MapRepository(this)


        // Create and register the CallLogObserver
        callLogObserver = CallLogObserver(Handler(Looper.getMainLooper()), applicationContext, this)
        contentResolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, callLogObserver)

        // Register the screen on/off receiver
        eventReceiver = EventReceiver(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        registerReceiver(eventReceiver, filter)

    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("EventTracking_LocationTracking", "onStartCommand")
        when(intent?.action) {
            ACTION_START -> start()
            ACTION_STOP -> stop()
        }
        alarmId = intent?.getStringExtra("alarmId").toString()

        routineDao = GuardyRoomDatabase.getDatabase(applicationContext).routineDao()

        fetchRoutineSensibleDataForAlarm(alarmId)
        
        return super.onStartCommand(intent, flags, startId)
    }

    private fun fetchRoutineSensibleDataForAlarm(alarmId: String) {
        Log.d("EventTracking", "fetchRoutineSensibleDataForAlarm")
        serviceScope.launch {
            val dataFlow = routineDao.getRoutineSensibleDataForAlarm(alarmId)
            dataFlow.onEach { data ->
                data.routineSafeLocation?.let {
                    mapRepository.routineSafeLocation = it
                }
            }.launchIn(serviceScope)
        }
    }

    fun triggerAlarmOnDB(){
        Log.d("EventTracking", "triggerAlarmOnDB")
        serviceScope.launch {
            val alarm = routineDao.getAlarm(alarmId).first()
            alarm.stateType = AlarmStatus.LOCATION_TRIGGERED
            routineDao.updateAlarm(alarm)
            Log.d("EventTracking", "triggerAlarmOnDB. Alarm updated")
        }
    }

    private fun start() {
        Log.d("EventTracking_LocationTracking", "start")
        val notification = NotificationCompat.Builder(this, "location")
            .setContentTitle("Tracking location...")
            .setContentText("Location: null")
            .setSmallIcon(R.drawable.ic_launcher_background)
            .setOngoing(true)

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        locationClient
            .getLocationUpdates(5000L)
            .catch { e -> e.printStackTrace() }
            .onEach { location ->
                val lat = location.latitude
                val long = location.longitude
                val updatedNotification = notification.setContentText(
                    "Location: ($lat, $long)"
                )
                Log.d("EventTracking_LocationTracking", "Last location: $lat, $long")
                val userLiveData = UserLiveData(lat, long, location.time, alarmId, batteryPercentage = batteryLevel ?: getBattery(applicationContext))
                mapRepository.addCurrentLocation(userLiveData)
                notificationManager.notify(1984874, updatedNotification.build())
            }
            .launchIn(serviceScope)
        mapRepository.triggerLocation(1) // TODO: cada un minuto es muy poco, solo para testing
        startForeground(1, notification.build())
    }

    private fun stop() {
        Log.d("EventTracking_LocationTracking", "stop")
        mapRepository.stopTrigger()
        stopForeground(true)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()

        contentResolver.unregisterContentObserver(callLogObserver)
        unregisterReceiver(eventReceiver)

        serviceScope.cancel()
    }

    // This method will be called from CallLogObserver and screenReceiver
    fun newEvent(epoch: Long, userLiveDataEvent: UserLiveDataEvent) {

        // TODO: check epoch is close enough to current time (5 minutes?)
        //   So location is valid

        Log.d("EventTracking_newEvent", "userLiveDataEvent: $userLiveDataEvent")
        serviceScope.launch {
            // You might want to get the last known location
            val lastLocation = locationClient.getLastLocation()
            if (lastLocation != null) {
                val userLiveData = UserLiveData(
                    lastLocation.latitude,
                    lastLocation.longitude,
                    epoch,
                    alarmId,
                    batteryPercentage = batteryLevel ?: getBattery(applicationContext),
                    eventType = userLiveDataEvent.type,
                    eventSubType = userLiveDataEvent.subType,
                    eventData = userLiveDataEvent.data
                    //events = callData
                )
                mapRepository.addCurrentLocation(userLiveData)
            } else {
                // Handle the case where the location is null
                // Maybe log an error or try to handle it in some other way
                Log.d("EventTracking_newEvent", "Last location is null")
            }
        }
    }

    private fun getBattery(context: Context): Int {
        val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { intentFilter ->
            context.registerReceiver(null, intentFilter)
        }
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1

        Log.d("EventTracking_getBattery", "Battery: $level, $scale")
        return if (level != -1 && scale != -1) {
            (level * 100 / scale.toFloat()).toInt()
        } else {
            50
        }
    }

    private var batteryLevel : Int? = null

    fun currentBatteryLevel(batteryPctInt: Int) {
        batteryLevel = batteryPctInt
    }


    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
    }
}