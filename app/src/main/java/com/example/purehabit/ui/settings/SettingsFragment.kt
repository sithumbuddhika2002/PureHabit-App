package com.example.purehabit.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.purehabit.R
import com.example.purehabit.databinding.FragmentSettingsBinding
import com.example.purehabit.workers.HydrationWorker
import java.util.concurrent.TimeUnit

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Toast.makeText(
                requireContext(),
                getString(R.string.notifications_enabled),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                requireContext(),
                getString(R.string.notifications_denied),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        val root = binding.root

        // Set up spinner for units
        val units = resources.getStringArray(R.array.time_units)
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, units)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spUnit.adapter = adapter

        // Load previously saved interval
        loadInterval()

        // Animate card fade-in and slight scale
        binding.cardContainer.apply {
            alpha = 0f
            scaleX = 0.95f
            scaleY = 0.95f
            animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(400)
                .setInterpolator(android.view.animation.OvershootInterpolator())
                .start()
        }

        // Save interval with enhanced animation
        binding.btnSaveInterval.setOnClickListener {
            it.animate()
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(150)
                .withEndAction {
                    it.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(150)
                        .withEndAction { saveAndScheduleReminder() }
                        .start()
                }
                .start()
        }

        // Enable notifications with enhanced animation
        binding.btnEnableNotifications.setOnClickListener {
            it.animate()
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(150)
                .withEndAction {
                    it.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(150)
                        .withEndAction { requestNotificationPermission() }
                        .start()
                }
                .start()
        }

        return root
    }

    private fun loadInterval() {
        val sharedPref = requireActivity().getSharedPreferences("WellnessAppPrefs", 0)
        val intervalMinutes = sharedPref.getLong("hydrationIntervalMinutes", 60L)

        if (intervalMinutes % 60 == 0L && intervalMinutes >= 60L) {
            binding.etInterval.setText((intervalMinutes / 60).toString())
            binding.spUnit.setSelection(0) // Hours
        } else {
            binding.etInterval.setText(intervalMinutes.toString())
            binding.spUnit.setSelection(1) // Minutes
        }
    }

    private fun saveAndScheduleReminder() {
        val inputText = binding.etInterval.text.toString().trim()
        val input = inputText.toLongOrNull()

        if (input == null || input <= 0) {
            binding.tilInterval.error = getString(R.string.invalid_interval_error)
            return
        }

        binding.tilInterval.error = null

        val unit = binding.spUnit.selectedItem.toString()
        val intervalMinutes = if (unit.equals("Hours", ignoreCase = true)) input * 60 else input

        // Save preference
        saveInterval(intervalMinutes)

        // Schedule worker
        scheduleReminder(intervalMinutes)

        Toast.makeText(requireContext(), getString(R.string.interval_saved), Toast.LENGTH_SHORT)
            .show()
    }

    private fun saveInterval(intervalMinutes: Long) {
        val sharedPref = requireActivity().getSharedPreferences("WellnessAppPrefs", 0)
        with(sharedPref.edit()) {
            putLong("hydrationIntervalMinutes", intervalMinutes)
            apply()
        }
    }

    private fun scheduleReminder(intervalMinutes: Long) {
        val actualInterval = maxOf(intervalMinutes, 15L)

        val workRequest = PeriodicWorkRequestBuilder<HydrationWorker>(
            actualInterval,
            TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(requireContext()).enqueueUniquePeriodicWork(
            "HydrationReminder",
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    private fun requestNotificationPermission() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED -> {
                Toast.makeText(
                    requireContext(),
                    getString(R.string.notifications_already_enabled),
                    Toast.LENGTH_SHORT
                ).show()
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}