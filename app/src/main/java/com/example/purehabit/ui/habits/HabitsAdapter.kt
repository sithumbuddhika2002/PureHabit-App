package com.example.purehabit.ui.habits

import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.recyclerview.widget.RecyclerView
import com.example.purehabit.models.Habit
import com.example.purehabit.databinding.ItemHabitBinding
import com.example.purehabit.R

class HabitsAdapter(
    private val habits: List<Habit>,
    private val onEdit: (Int) -> Unit,
    private val onDelete: (Int) -> Unit,
    private val onToggle: (Int) -> Unit
) : RecyclerView.Adapter<HabitsAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemHabitBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemHabitBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val habit = habits[position]
        holder.binding.tvHabitName.text = habit.name
        holder.binding.checkbox.isChecked = habit.completed
        holder.binding.checkbox.setOnClickListener { onToggle(position) }
        holder.binding.btnEdit.setOnClickListener { onEdit(position) }
        holder.binding.btnDelete.setOnClickListener { onDelete(position) }
        holder.binding.root.startAnimation(
            AnimationUtils.loadAnimation(holder.itemView.context, R.anim.item_fade_in)
        )
    }

    override fun getItemCount(): Int = habits.size
}