package com.guardy.guardyapp

import android.app.NotificationManager
import android.content.Context
import android.media.RingtoneManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters

class MyWorker(appContext: Context, workerParams: WorkerParameters) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        Log.d(TAG, "Performing long running task in scheduled job")
        val routineName = inputData.getString("routineName")
        inputData.getString("routineId")

        sendNotification(routineName)

        return Result.success()
    }

    private fun sendNotification(routineName: String?) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationBuilder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.logo_guardy)  // TODO maybe replace for a better icon
            .setContentTitle("Aviso")
            .setContentText("La rutina $routineName se disparará automáticamente en 5 minutos")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setAutoCancel(true)

        notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build())
    }

    companion object {
        private const val TAG = "MyWorker"
        private const val CHANNEL_ID = "self_guardy_alarms"
        private const val NOTIFICATION_ID = 1  // replace with a unique ID for each notification
    }
}
