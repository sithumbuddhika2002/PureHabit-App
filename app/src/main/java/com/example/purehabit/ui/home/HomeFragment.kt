package com.example.purehabit.ui.home

import android.Manifest
import android.R.id.progress
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.purehabit.HabitWidget
import com.example.purehabit.R
import com.example.purehabit.StepCounterService
import com.example.purehabit.WellnessWidgetProvider
import com.example.purehabit.databinding.FragmentHomeBinding
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

class HomeFragment : Fragment(), SensorEventListener {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private var accelSensor: Sensor? = null

    private var totalSteps = 0f
    private var previousTotalSteps = 0f
    private var isTrackingEnabled = false

    private var lastShakeTime: Long = 0
    private var shakeThreshold = 15f
    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            enableTracking()
        } else {
            Toast.makeText(requireContext(), "Permission denied. Step tracking disabled.", Toast.LENGTH_SHORT).show()
            binding.enableDisableButton.text = getString(R.string.enable_step_tracking)
            isTrackingEnabled = false
            saveTrackingState(false)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sensorManager = requireActivity().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (stepSensor == null) {
            Toast.makeText(requireContext(), "Step sensor not available on this device.", Toast.LENGTH_LONG).show()
        }

        loadData()
        resetStepsIfNewDay()
        isTrackingEnabled = loadTrackingState()
        updateUI()

        // Update button text based on tracking state
        binding.enableDisableButton.text = if (isTrackingEnabled) {
            getString(R.string.disable_step_tracking)
        } else {
            getString(R.string.enable_step_tracking)
        }

        // Animate card entrance
        binding.cardContainer.apply {
            alpha = 0f
            translationY = 100f
            animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(600)
                .setInterpolator(android.view.animation.OvershootInterpolator())
                .start()
        }

        // Button animations
        binding.enableDisableButton.setOnClickListener {
            it.animate()
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(150)
                .withEndAction {
                    it.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(150)
                        .withEndAction {
                            if (isTrackingEnabled) {
                                disableTracking()
                            } else {
                                checkAndRequestPermission()
                            }
                        }
                        .start()
                }
                .start()
        }

        binding.resetButton.setOnClickListener {
            it.animate()
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(150)
                .withEndAction {
                    it.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(150)
                        .withEndAction { resetSteps() }
                        .start()
                }
                .start()
        }

        (activity as AppCompatActivity).supportActionBar?.title = "Home"
    }

    override fun onResume() {
        super.onResume()
        if (isTrackingEnabled && stepSensor != null) {
            startStepCounterService()
            registerSensors() // Register sensors in foreground for real-time UI updates
        }
    }

    override fun onPause() {
        super.onPause()
        if (isTrackingEnabled && stepSensor != null) {
            sensorManager.unregisterListener(this) // Unregister in foreground to avoid duplicate listeners
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor == stepSensor) {
                totalSteps = it.values[0]
                val currentSteps = (totalSteps - previousTotalSteps).toInt()
                val goal = 10000
                val progress = ((currentSteps.toFloat() / goal) * 100).toInt()
                saveData()
                updateUI()
                updateWidgets(currentSteps, progress)
            } else if (it.sensor == accelSensor) {
                val x = it.values[0]
                val y = it.values[1]
                val z = it.values[2]
                val curTime = System.currentTimeMillis()
                if (curTime - lastShakeTime > 200) {
                    val diffTime = curTime - lastShakeTime
                    lastShakeTime = curTime
                    val speed = abs(x + y + z - lastX - lastY - lastZ) / diffTime * 10000
                    if (speed > shakeThreshold) {
                        //onShakeDetected()
                    }
                    lastX = x
                    lastY = y
                    lastZ = z
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun checkAndRequestPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when {
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED -> {
                    enableTracking()
                }
                else -> {
                    requestPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                }
            }
        } else {
            enableTracking()
        }
    }

    private fun enableTracking() {
        if (stepSensor == null) {
            Toast.makeText(requireContext(), "Step sensor not available.", Toast.LENGTH_SHORT).show()
            return
        }
        isTrackingEnabled = true
        binding.enableDisableButton.text = getString(R.string.disable_step_tracking)
        saveTrackingState(true)
        startStepCounterService()
        registerSensors()
        Toast.makeText(requireContext(), "Step tracking enabled", Toast.LENGTH_SHORT).show()
    }

    private fun disableTracking() {
        isTrackingEnabled = false
        binding.enableDisableButton.text = getString(R.string.enable_step_tracking)
        saveTrackingState(false)
        stopStepCounterService()
        sensorManager.unregisterListener(this)
        Toast.makeText(requireContext(), "Step tracking disabled", Toast.LENGTH_SHORT).show()
    }

    private fun registerSensors() {
        stepSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    private fun startStepCounterService() {
        val intent = Intent(requireContext(), StepCounterService::class.java)
        intent.putExtra("previousTotalSteps", previousTotalSteps)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            requireContext().startForegroundService(intent)
        } else {
            requireContext().startService(intent)
        }
    }

    private fun stopStepCounterService() {
        val intent = Intent(requireContext(), StepCounterService::class.java)
        requireContext().stopService(intent)
    }

    private fun resetSteps() {
        previousTotalSteps = totalSteps
        saveData()
        updateUI()
        updateWidgets(0, 0)
        Toast.makeText(requireContext(), "Steps reset to 0", Toast.LENGTH_SHORT).show()
    }

    private fun resetStepsIfNewDay() {
        val sharedPref = requireContext().getSharedPreferences("WellnessAppPrefs", Context.MODE_PRIVATE)
        val savedEpochDay = sharedPref.getLong("last_date", 0)
        val savedDate = if (savedEpochDay != 0L) if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDate.ofEpochDay(savedEpochDay)
        } else {
            TODO("VERSION.SDK_INT < O")
        } else null
        val today = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LocalDate.now(ZoneId.systemDefault())
        } else {
            TODO("VERSION.SDK_INT < O")
        }
        if (savedDate != today) {
            previousTotalSteps = totalSteps
            saveData()
        }
    }

    private fun loadData() {
        val sharedPref = requireContext().getSharedPreferences("WellnessAppPrefs", Context.MODE_PRIVATE)
        previousTotalSteps = sharedPref.getFloat("previous_steps", 0f)
        totalSteps = sharedPref.getFloat("total_steps", 0f)
    }

    private fun saveData() {
        val sharedPref = requireContext().getSharedPreferences("WellnessAppPrefs", Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            putFloat("previous_steps", previousTotalSteps)
            putFloat("total_steps", totalSteps)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                putLong("last_date", LocalDate.now(ZoneId.systemDefault()).toEpochDay())
            }
            apply()
        }
    }

    private fun loadTrackingState(): Boolean {
        val sharedPref = requireContext().getSharedPreferences("WellnessAppPrefs", Context.MODE_PRIVATE)
        return sharedPref.getBoolean("is_tracking_enabled", false)
    }

    private fun saveTrackingState(isEnabled: Boolean) {
        val sharedPref = requireContext().getSharedPreferences("WellnessAppPrefs", Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            putBoolean("is_tracking_enabled", isEnabled)
            apply()
        }
    }

    private fun updateUI() {
        val currentSteps = (totalSteps - previousTotalSteps).toInt()
        binding.stepsText.text = currentSteps.toString()



        val strideLength = 0.762 // meters
        val distance = currentSteps * strideLength / 1000 // km
        binding.distanceText.text = String.format("%.1f km", distance)

        val caloriesPerStep = 0.04
        val caloriesBurned = (currentSteps * caloriesPerStep).toInt()
        binding.caloriesText.text = "$caloriesBurned cal"

        val activeKcal = (distance * 60).toInt()
        binding.activeKcalText.text = "$activeKcal kcal"

        val sharedPref = requireContext().getSharedPreferences("WellnessAppPrefs", Context.MODE_PRIVATE)
        sharedPref.edit().putInt("habit_percentage", progress).apply()

        // Animate UI updates
        listOf(binding.stepsText, binding.distanceText, binding.activeKcalText, binding.caloriesText).forEach {
            it.animate().alpha(1f).setDuration(300).start()
        }
    }

    private fun updateWidgets(steps: Int, progress: Int) {
        val context = requireContext()
        val intent = Intent(WellnessWidgetProvider.ACTION_UPDATE_STEPS)
        intent.putExtra("steps", steps)
        intent.putExtra("progress", progress)
        context.sendBroadcast(intent)

        val appWidgetManager = AppWidgetManager.getInstance(context)
        val componentName = ComponentName(context, HabitWidget::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
        for (appWidgetId in appWidgetIds) {
            HabitWidget.updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    /*private fun onShakeDetected() {
        Toast.makeText(requireContext(), "Shake detected! Adding quick mood.", Toast.LENGTH_SHORT).show()
    }*/

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}