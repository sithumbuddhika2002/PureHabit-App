package com.example.purehabit.ui.mood

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.purehabit.databinding.ItemMoodBinding
import com.example.purehabit.models.Mood

class MoodsAdapter(
    private val moods: List<Mood>,
    private var selectedDate: String? = null
) : RecyclerView.Adapter<MoodsAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemMoodBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMoodBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val mood = getFilteredMoods()[position]

        val date = mood.date ?: "Unknown Date"
        val emoji = mood.emoji ?: "?"
        val description = mood.description?.takeIf { it.isNotEmpty() } ?: "No description"

        holder.binding.tvDate.text = date
        holder.binding.tvEmoji.text = emoji
        holder.binding.tvDescription.text = description

        // Log for debugging
        if (mood.date == null || mood.emoji == null || mood.description == null) {
            Log.w("MoodsAdapter", "Null fields detected in Mood: $mood")
        }
    }


    override fun getItemCount(): Int = getFilteredMoods().size

    private fun getFilteredMoods(): List<Mood> {
        return if (selectedDate != null) {
            moods.filter { it.date?.startsWith(selectedDate!!) == true }
        } else {
            moods
        }
    }

    fun updateSelectedDate(date: String?) {
        selectedDate = date
        notifyDataSetChanged()
    }
}