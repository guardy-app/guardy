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
import com.guardy.guardyapp.model.active_routine.AlarmStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class TriggerTimedAlarmWorker(appContext: Context, workerParams: WorkerParameters) : Worker(appContext, workerParams) {

    private val routineDao: RoutineDao by lazy {
        GuardyRoomDatabase.getDatabase(appContext).routineDao()
    }

    override fun doWork(): Result = runBlocking {
        Log.d(TAG, "Performing long running task in scheduled job")
        val routineName = inputData.getString("routineName")
        inputData.getString("routineId")
        val alarmId = inputData.getString("alarmId")!!
        // Check routine is active

        val alarm = routineDao.getAlarm(alarmId).first()

        if (alarm.isActive()) {
            sendNotification(routineName)
            upDateAlarmInDB(alarmId)
            Log.d(TAG, "Alarm $alarmId updated in DB")
        }

        Result.success()
    }

    // TODO: esto no esta muy bueno, porque no chequea contra el back que verdaderamente se haya disparado.
    //  Si el back estuviera caido aca el user veria que se disparo la alarma pero en realidad no se disparo
    private suspend fun upDateAlarmInDB(alarmId: String) {
        val alarm = routineDao.getAlarm(alarmId).first()
        alarm.stateType = AlarmStatus.TIME_TRIGGERED
        routineDao.updateAlarm(alarm)
    }

    private fun sendNotification(routineName: String?) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationBuilder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.logo_guardy)  // TODO maybe replace for a better icon
            .setContentTitle("Aviso")
            .setContentText("La rutina $routineName se ha disparado automáticamente por llegar a la hora indicada")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)

        notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build())
    }

    companion object {
        private const val TAG = "TriggerTimedAlarmWorker"
        private const val CHANNEL_ID = "self_guardy_alarms"
        private const val NOTIFICATION_ID = 1  // replace with a unique ID for each notification
    }
}
