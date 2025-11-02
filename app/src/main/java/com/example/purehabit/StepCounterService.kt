package com.example.purehabit

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import java.time.LocalDate
import java.time.ZoneId

class StepCounterService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private var totalSteps = 0f
    private var previousTotalSteps = 0f

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (stepSensor == null) {
            stopSelf() // Stop service if sensor is unavailable
            return
        }
        loadData()
        registerSensors()
        startForegroundNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        previousTotalSteps = intent?.getFloatExtra("previousTotalSteps", 0f) ?: previousTotalSteps
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor == stepSensor) {
                totalSteps = it.values[0]
                val currentSteps = (totalSteps - previousTotalSteps).toInt()
                val goal = 10000
                val progress = ((currentSteps.toFloat() / goal) * 100).toInt()
                saveData()
                updateWidgets(currentSteps, progress)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun registerSensors() {
        stepSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        } ?: stopSelf()
    }

    @SuppressLint("ForegroundServiceType")
    private fun startForegroundNotification() {
        val channelId = "step_counter_channel"
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Step Counter Service",
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Step Tracking Active")
            .setContentText("Counting your steps in the background")
            .setSmallIcon(R.drawable.ic_run)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startForeground(1, notification)
    }

    private fun loadData() {
        val sharedPref = getSharedPreferences("WellnessAppPrefs", MODE_PRIVATE)
        previousTotalSteps = sharedPref.getFloat("previous_steps", 0f)
        totalSteps = sharedPref.getFloat("total_steps", 0f)
    }

    private fun saveData() {
        val sharedPref = getSharedPreferences("WellnessAppPrefs", MODE_PRIVATE)
        with(sharedPref.edit()) {
            putFloat("previous_steps", previousTotalSteps)
            putFloat("total_steps", totalSteps)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                putLong("last_date", LocalDate.now(ZoneId.systemDefault()).toEpochDay())
            }
            apply()
        }
    }

    private fun updateWidgets(steps: Int, progress: Int) {
        val intent = Intent(WellnessWidgetProvider.ACTION_UPDATE_STEPS)
        intent.putExtra("steps", steps)
        intent.putExtra("progress", progress)
        sendBroadcast(intent)

        val appWidgetManager = AppWidgetManager.getInstance(this)
        val componentName = ComponentName(this, WellnessWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
        for (appWidgetId in appWidgetIds) {
            WellnessWidgetProvider.updateAppWidget(this, appWidgetManager, appWidgetId)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
    }
}