package com.guardy.guardyapp.services

import android.app.NotificationManager
import android.content.Context
import android.media.RingtoneManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.data.GuardyRoomDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class NotifyRoutineAboutToTriggerWorker(appContext: Context, workerParams: WorkerParameters) : Worker(appContext, workerParams) {

    private val routineDao: RoutineDao by lazy {
        GuardyRoomDatabase.getDatabase(appContext).routineDao()
    }

    override fun doWork(): Result = runBlocking {
        Log.d(TAG, "Performing long running task in scheduled job")
        val routineName = inputData.getString("routineName")
        inputData.getString("routineId")
        val alarmId = inputData.getString("alarmId")!!
        Log.d(TAG, "routineName: $routineName, alarmId: $alarmId")
        // Check routine is active

        val alarm = routineDao.getAlarm(alarmId).first()

        if (alarm.isActive()) {
            sendNotification(routineName)
        }

        Result.success()
    }

    private fun sendNotification(routineName: String?) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationBuilder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.logos_guardy_notification)
            .setContentTitle("Aviso")
            .setContentText("La rutina $routineName se disparará automáticamente en 5 minutos")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)

        notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build())
    }

    companion object {
        private const val TAG = "NotifyRoutineAboutToTriggerWorker"
        private const val CHANNEL_ID = "self_guardy_alarms"
        private const val NOTIFICATION_ID = 561  // replace with a unique ID for each notification
    }
}
