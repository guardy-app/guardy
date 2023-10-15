package com.guardy.guardyapp

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.LocationServices
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.data.dbs.GuardyRoomDatabase
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.ui.maps.MapRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch


class LocationService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var locationClient: LocationClient
    private lateinit var alarmId : String
    private var flag = null
    private lateinit var mapRepository : MapRepository
    private lateinit var routineDao: RoutineDao

    override fun onBind(p0: Intent?): IBinder? {
        return null
    }

    override fun onCreate() {
        super.onCreate()
        locationClient = DefaultLocationClient(
            applicationContext,
            LocationServices.getFusedLocationProviderClient(applicationContext)
        )
        mapRepository = MapRepository()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("LocationTracking", "onStartCommand")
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
        Log.d("LocationTracking", "fetchRoutineSensibleDataForAlarm")
        serviceScope.launch {
            val dataFlow = routineDao.getRoutineSensibleDataForAlarm(alarmId)
            dataFlow.onEach { data ->
                data.routineSafeLocation?.let {
                    mapRepository.routineSafeLocation = it
                }
            }.launchIn(serviceScope)
        }
    }

    private fun start() {
        Log.d("LocationTracking", "start")
        val notification = NotificationCompat.Builder(this, "location")
            .setContentTitle("Tracking location...")
            .setContentText("Location: null")
            .setSmallIcon(R.drawable.ic_launcher_background)
            .setOngoing(true)

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        locationClient
            .getLocationUpdates(5000L)//10segundos
            .catch { e -> e.printStackTrace() }
            .onEach { location ->
                val lat = location.latitude
                val long = location.longitude
                val updatedNotification = notification.setContentText(
                    "Location: ($lat, $long)"
                )
                Log.d("LocationTracking", "Last location: $lat, $long")
                val userLiveData = UserLiveData(lat, long, location.time, alarmId)
                mapRepository.addCurrentLocation(userLiveData)
                notificationManager.notify(1, updatedNotification.build())
            }
            .launchIn(serviceScope)
        mapRepository.triggerLocation(1) // TODO: cada un minuto es muy poco, solo para testing
        startForeground(1, notification.build())
    }

    private fun stop() {
        Log.d("LocationTracking", "stop")
        mapRepository.stopTrigger()
        stopForeground(true)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
    }
}