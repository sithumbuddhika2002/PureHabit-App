package com.example.purehabit.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import androidx.work.OneTimeWorkRequestBuilder
import com.example.purehabit.R
import java.util.concurrent.TimeUnit

class HydrationWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        showNotification("Hydration Reminder", "Time to drink some water 💧")

        // Re-schedule next reminder
        val sharedPref = applicationContext.getSharedPreferences("WellnessAppPrefs", 0)
        val intervalMinutes = sharedPref.getLong("hydrationIntervalMinutes", 60L)

        val nextWork = OneTimeWorkRequestBuilder<HydrationWorker>()
            .setInitialDelay(intervalMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(applicationContext).enqueue(nextWork)

        return Result.success()
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "hydration_channel"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create notification channel (for Android 8+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Hydration Reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        // Build notification
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_water_drop) // or R.mipmap.purehabit
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        // Show notification
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
