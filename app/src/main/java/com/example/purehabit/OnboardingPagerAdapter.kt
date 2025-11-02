package com.example.purehabit

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2

class OnboardingAdapter(private val context: Context) : RecyclerView.Adapter<OnboardingAdapter.OnboardingViewHolder>() {

    private val titles = arrayOf("Big Goals", "Big Consequences", "Massive Changes")
    private val descriptions = arrayOf(
        "Pledge to be better you.",
        "Pledge to put money on the line to keep your accountability promises, or a charity you despise.",
        "Honor your pledge, honor yourself. Pledgeor will be the spark that ignites your fire."
    )
    private val imageResIds = arrayOf(R.drawable.onboarding_image_1, R.drawable.onboarding_image_2, R.drawable.onboarding_image_3)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OnboardingViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.onboarding_item, parent, false)
        return OnboardingViewHolder(view)
    }

    override fun onBindViewHolder(holder: OnboardingViewHolder, position: Int) {
        holder.bind(titles[position], descriptions[position], imageResIds[position])
    }

    override fun getItemCount(): Int = titles.size

    inner class OnboardingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imageView: ImageView = itemView.findViewById(R.id.onboarding_image)
        private val titleText: TextView = itemView.findViewById(R.id.onboarding_title)
        private val descriptionText: TextView = itemView.findViewById(R.id.onboarding_description)

        fun bind(title: String, description: String, imageResId: Int) {
            imageView.setImageResource(imageResId)
            titleText.text = title
            descriptionText.text = description
        }
    }
}