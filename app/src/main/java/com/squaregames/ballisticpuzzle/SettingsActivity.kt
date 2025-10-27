package com.squaregames.ballisticpuzzle

import android.os.Bundle
import android.widget.ImageView
import android.widget.Switch
import android.widget.Toast
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import com.squaregames.ballisticpuzzle.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding

    private var selectedBg = 0
    private var trajEnabled = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Apply current background to the screen itself
        binding.bgImage.setImageResource(Theme.backgroundRes(this))

        // Load saved settings
        selectedBg = Storage.getBackgroundIndex(this)
        trajEnabled = Storage.isTrajectoryEnabled(this)

        // Reflect UI
        highlightSelection(selectedBg)
        binding.swTrajectory.isChecked = trajEnabled

        // Previews clickable
        binding.optBg1.setOnClickListener { selectedBg = 0; highlightSelection(0) }
        binding.optBg2.setOnClickListener { selectedBg = 1; highlightSelection(1) }

        // Toggle
        binding.swTrajectory.setOnCheckedChangeListener { _, checked -> trajEnabled = checked }

        // Buttons
        binding.btnApply.setOnClickListener {
            Storage.setBackgroundIndex(this, selectedBg)
            Storage.setTrajectoryEnabled(this, trajEnabled)
            Toast.makeText(this, "Settings applied", Toast.LENGTH_SHORT).show()
            // Update this screen background immediately so the user sees it
            binding.bgImage.setImageResource(Theme.backgroundRes(this))
        }
        binding.btnBack.setOnClickListener { finish() }

        // System back
        onBackPressedDispatcher.addCallback(this) { finish() }
    }

    private fun highlightSelection(idx: Int) {
        binding.checkBg1.visibility = if (idx == 0) ImageView.VISIBLE else ImageView.GONE
        binding.checkBg2.visibility = if (idx == 1) ImageView.VISIBLE else ImageView.GONE
    }
}
