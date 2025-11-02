package com.example.purehabit.ui.habits

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.purehabit.models.Habit
import com.example.purehabit.R
import com.example.purehabit.databinding.FragmentHabitsBinding
import com.google.android.material.textfield.TextInputLayout
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class HabitsFragment : Fragment() {

    private var _binding: FragmentHabitsBinding? = null
    private val binding get() = _binding!!
    private val habits = mutableListOf<Habit>()
    private lateinit var adapter: HabitsAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHabitsBinding.inflate(inflater, container, false)
        val root: View = binding.root

        adapter = HabitsAdapter(habits, ::editHabit, ::deleteHabit, ::toggleComplete)
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter
        binding.recyclerView.startAnimation(AnimationUtils.loadAnimation(context, R.anim.slide_in))

        loadHabits()

        binding.fabAddHabit.setOnClickListener {
            showAddHabitDialog()
        }

        return root
    }

    private fun showAddHabitDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_habit, null)
        val textInputLayout = dialogView.findViewById<TextInputLayout>(R.id.textInputLayout)
        val editText = textInputLayout.editText

        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Add New Habit")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val name = editText?.text.toString().trim()
                if (name.isNotEmpty()) {
                    habits.add(Habit(name, false))
                    saveHabits()
                    adapter.notifyDataSetChanged()
                    updateProgress()
                } else {
                    textInputLayout.error = "Habit name cannot be empty"
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun editHabit(position: Int) {
        val habit = habits[position]
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_habit, null)
        val textInputLayout = dialogView.findViewById<TextInputLayout>(R.id.textInputLayout)
        val editText = textInputLayout.editText
        editText?.setText(habit.name)

        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Edit Habit")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val newName = editText?.text.toString().trim()
                if (newName.isNotEmpty()) {
                    habit.name = newName
                    saveHabits()
                    adapter.notifyItemChanged(position)
                    updateProgress()
                } else {
                    textInputLayout.error = "Habit name cannot be empty"
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteHabit(position: Int) {
        habits.removeAt(position)
        saveHabits()
        adapter.notifyItemRemoved(position)
        updateProgress()
    }

    private fun toggleComplete(position: Int) {
        habits[position].completed = !habits[position].completed
        saveHabits()
        adapter.notifyItemChanged(position)
        updateProgress()
    }

    private fun updateProgress() {
        val completed = habits.count { it.completed }
        val progress = if (habits.isNotEmpty()) (completed.toFloat() / habits.size * 100).toInt() else 0
        binding.progressBar.progress = progress
        binding.tvProgress.text = "$progress% Complete"
    }

    private fun loadHabits() {
        val sharedPref = requireActivity().getSharedPreferences("WellnessAppPrefs", 0)
        val json = sharedPref.getString("habits", null)
        if (json != null) {
            val type = object : TypeToken<List<Habit>>() {}.type
            val loadedHabits = Gson().fromJson<List<Habit>>(json, type) ?: emptyList()
            habits.clear()
            habits.addAll(loadedHabits)
        }
        updateProgress()
    }

    private fun saveHabits() {
        val sharedPref = requireActivity().getSharedPreferences("WellnessAppPrefs", 0)
        val editor = sharedPref.edit()
        editor.putString("habits", Gson().toJson(habits))
        editor.apply()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}