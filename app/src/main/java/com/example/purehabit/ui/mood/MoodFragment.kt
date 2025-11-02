package com.example.purehabit.ui.mood

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.purehabit.R
import com.example.purehabit.databinding.FragmentMoodBinding
import com.example.purehabit.models.Mood
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MoodFragment : Fragment() {

    private var _binding: FragmentMoodBinding? = null
    private val binding get() = _binding!!
    private val moods = mutableListOf<Mood>()
    private lateinit var adapter: MoodsAdapter
    private var selectedDate: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMoodBinding.inflate(inflater, container, false)
        val root: View = binding.root

        adapter = MoodsAdapter(moods, selectedDate)
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter
        binding.recyclerView.startAnimation(AnimationUtils.loadAnimation(context, R.anim.slide_in))

        loadMoods()
        setupChart()

        // FAB to log mood
        binding.fabLogMood.setOnClickListener {
            it.startAnimation(AnimationUtils.loadAnimation(context, R.anim.scale_fade_animation))
            showLogMoodDialog()
        }

        // Calendar button
        binding.btnCalendar.setOnClickListener {
            it.startAnimation(AnimationUtils.loadAnimation(context, R.anim.scale_fade_animation))
            showDatePicker()
        }

        // Share button
        binding.btnShare.setOnClickListener {
            it.startAnimation(AnimationUtils.loadAnimation(context, R.anim.scale_fade_animation))
            val filteredMoods = if (selectedDate != null) {
                moods.filter { it.date?.startsWith(selectedDate!!) == true }
            } else {
                moods
            }

            val summary = filteredMoods.joinToString("\n") {
                val safeDate = it.date ?: "Unknown"
                val safeEmoji = it.emoji ?: "?"
                val safeDescription = it.description?.takeIf { desc -> desc.isNotEmpty() } ?: "No description"
                "$safeDate: $safeEmoji - $safeDescription"
            }

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, summary)
            }
            startActivity(Intent.createChooser(intent, "Share Mood Summary"))
        }


        return root
    }

    private fun showLogMoodDialog() {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_log_mood, null)
        var selectedEmoji: String? = null
        var selectedButton: MaterialButton? = null

        val btnHappy = dialogView.findViewById<MaterialButton>(R.id.btnEmojiHappy)
        val btnSad = dialogView.findViewById<MaterialButton>(R.id.btnEmojiSad)
        val btnAngry = dialogView.findViewById<MaterialButton>(R.id.btnEmojiAngry)
        val btnExcited = dialogView.findViewById<MaterialButton>(R.id.btnEmojiExcited)
        val btnRelaxed = dialogView.findViewById<MaterialButton>(R.id.btnEmojiRelaxed)
        val btnTired = dialogView.findViewById<MaterialButton>(R.id.btnEmojiTired)

        val emojiButtons = listOf(btnHappy, btnSad, btnAngry, btnExcited, btnRelaxed, btnTired)
        val emojis = listOf("😊", "😢", "😠", "🤩", "😌", "😴")

        emojiButtons.forEachIndexed { index, button ->
            button.setOnClickListener {
                selectedButton?.backgroundTintList = null
                it.backgroundTintList = ColorStateList.valueOf(resources.getColor(R.color.accent, null))
                selectedButton = it as MaterialButton
                selectedEmoji = emojis[index]
                it.startAnimation(AnimationUtils.loadAnimation(context, R.anim.scale_fade_animation))
            }
        }

        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.etDescription)
        val btnSave = dialogView.findViewById<MaterialButton>(R.id.btnSaveMood)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        btnSave.setOnClickListener {
            it.startAnimation(AnimationUtils.loadAnimation(context, R.anim.scale_fade_animation))
            if (selectedEmoji != null) {
                addMood(selectedEmoji!!, etDescription.text?.toString() ?: "")
                etDescription.text?.clear()
                selectedEmoji = null
                selectedButton?.backgroundTintList = null
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun addMood(emoji: String, description: String) {
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        moods.add(Mood(date, emoji, description))
        saveMoods()
        adapter.updateSelectedDate(selectedDate)
        setupChart()
    }

    private fun loadMoods() {
        val sharedPref = requireActivity().getSharedPreferences("WellnessAppPrefs", 0)
        val json = sharedPref.getString("moods", null)
        if (json != null) {
            try {
                val type = object : TypeToken<List<Mood>>() {}.type
                val loadedMoods: List<Mood> = Gson().fromJson(json, type)
                // Filter out invalid moods
                moods.addAll(loadedMoods.filter { it.date != null && it.emoji != null })
                if (loadedMoods.size != moods.size) {
                    Log.w("MoodFragment", "Filtered out ${loadedMoods.size - moods.size} invalid Mood objects with null fields")
                }
            } catch (e: Exception) {
                Log.e("MoodFragment", "Error deserializing moods: ${e.message}")
            }
        }
    }

    private fun saveMoods() {
        val sharedPref = requireActivity().getSharedPreferences("WellnessAppPrefs", 0)
        val editor = sharedPref.edit()
        editor.putString("moods", Gson().toJson(moods))
        editor.apply()
    }

    private fun setupChart() {
        val filteredMoods = if (selectedDate != null) {
            moods.filter { it.date?.startsWith(selectedDate!!) == true }
        } else {
            moods
        }
        val entries = filteredMoods.mapIndexed { index, mood ->
            val value = when (mood.emoji) {
                "😊" -> 5f
                "🤩" -> 4.5f
                "😌" -> 4f
                "😴" -> 2.5f
                "😠" -> 2f
                "😢" -> 1f
                else -> 3f
            }
            Entry(index.toFloat(), value)
        }
        val dataSet = LineDataSet(entries, "Mood Trend")
        dataSet.color = resources.getColor(R.color.primary, null)
        dataSet.setCircleColor(resources.getColor(R.color.accent, null))
        dataSet.lineWidth = 2f
        dataSet.circleRadius = 4f
        dataSet.setDrawCircleHole(false)
        dataSet.valueTextSize = 12f
        binding.chart.data = LineData(dataSet)
        binding.chart.description.isEnabled = false
        binding.chart.setBackgroundColor(resources.getColor(R.color.card_background, null))
        binding.chart.animateY(1000)
        binding.chart.invalidate()
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(
            requireContext(),
            { _, selectedYear, selectedMonth, selectedDay ->
                selectedDate = String.format(
                    Locale.getDefault(),
                    "%04d-%02d-%02d",
                    selectedYear,
                    selectedMonth + 1,
                    selectedDay
                )
                adapter.updateSelectedDate(selectedDate)
                setupChart()
            },
            year,
            month,
            day
        )
        datePickerDialog.setButton(DatePickerDialog.BUTTON_NEUTRAL, "Clear") { _, _ ->
            selectedDate = null
            adapter.updateSelectedDate(null)
            setupChart()
        }
        datePickerDialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}