package com.guardy.guardyapp.services

import android.app.NotificationManager
import android.content.Context
import android.media.RingtoneManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.GuardyRoomDatabase
import com.guardy.guardyapp.data.daos.RoutineDao
import com.guardy.guardyapp.model.active_routine.AlarmStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking


class TriggerLocationAlarmWorker(appContext: Context, workerParams: WorkerParameters) :
    Worker(appContext, workerParams) {

    private val routineDao: RoutineDao by lazy {
        GuardyRoomDatabase.getDatabase(appContext).routineDao()
    }

    override fun doWork(): Result = runBlocking {
        Log.d(TAG, "Performing long running task in scheduled job")
        val alarmId = inputData.getString("alarmId")!!
        val notificationId = inputData.getInt("notificationId", 2574)
        val minutesUntilAlarmTriggers = inputData.getInt("minutesUntilAlarmTriggers", 5)
        val title = inputData.getString("title") ?: "Aviso"

        // Check routine is active

        val alarm = routineDao.getAlarm(alarmId).first()

        // Check routine is still pending location trigger
        if (alarm.isPendingLocationTrigger()) {

            val now = System.currentTimeMillis()
            // Check that the updated time was at least 4 minutes ago, otherwise user might have left the zone and came in and out again
            if (alarm.updateTime + 4 * 60 * 1000 < now) {
                Log.d(TAG, "Alarm $alarmId is pending location trigger")
                sendNotification(title, notificationId)

                upDateAlarmInDB(alarmId)
                Log.d(TAG, "Alarm $alarmId updated in DB")

            } else {
                Log.d(
                    TAG,
                    "Alarm $alarmId is not being triggered by me because it was updated ${now - alarm.updateTime} milliseconds ago, another worker will do it"
                )
            }

        } else {
            Log.d(TAG, "Alarm $alarmId is not pending location trigger, it is ${alarm.stateType}")
        }

        Result.success()
    }

    // TODO: esto no esta muy bueno, porque no chequea contra el back que verdaderamente se haya disparado.
    //  Si el back estuviera caido aca el user veria que se disparo la alarma pero en realidad no se disparo
    private suspend fun upDateAlarmInDB(alarmId: String) {
        val alarm = routineDao.getAlarm(alarmId).first()
        alarm.stateType = AlarmStatus.LOCATION_TRIGGERED
        routineDao.updateAlarm(alarm)
    }

    private fun sendNotification(title:String, notificationID: Int) {
        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationBuilder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.logos_guardy_notification)
            .setContentTitle(title)
            .setContentText("La alerta se ha disparado automáticamente por desvio de ubicacion")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)

        notificationManager.notify(notificationID + 1, notificationBuilder.build())
    }

    companion object {
        private const val TAG = "TriggerLocationAlarmWorker"
        private const val CHANNEL_ID = "self_guardy_alarms"
    }
}
