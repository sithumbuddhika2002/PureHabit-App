package com.example.purehabit

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.example.purehabit.databinding.FragmentOnboardingBinding
import com.google.android.material.button.MaterialButton

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: FragmentOnboardingBinding
    private lateinit var viewPager: ViewPager2
    private lateinit var sharedPref: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = FragmentOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPref = getSharedPreferences("WellnessAppPrefs", Context.MODE_PRIVATE)
        viewPager = binding.viewPager // Initialize viewPager from binding
        val adapter = OnboardingAdapter(this)
        viewPager.adapter = adapter

        binding.skipButton.setOnClickListener {
            markOnboardingComplete()
            finish()
        }

        binding.nextButton.setOnClickListener {
            if (viewPager.currentItem + 1 < adapter.itemCount) {
                viewPager.currentItem = viewPager.currentItem + 1
            } else {
                markOnboardingComplete()
                finish()
            }
        }

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateButtonState(position, adapter.itemCount)
            }
        })
    }

    private fun markOnboardingComplete() {
        with(sharedPref.edit()) {
            putBoolean("isOnboarded", true)
            apply()
        }
        startActivity(Intent(this, MainActivity::class.java))
    }

    private fun updateButtonState(position: Int, count: Int) {
        binding.nextButton.text = if (position == count - 1) "Finish" else "Next"
    }
}