package com.squaregames.ballisticpuzzle

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import com.squaregames.ballisticpuzzle.databinding.ActivityRulesBinding

class RulesActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRulesBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRulesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Theme background
        binding.bgImage.setImageResource(Theme.backgroundRes(this))

        // Buttons
        binding.btnBack.setOnClickListener { finish() }
        binding.btnClose.setOnClickListener { finish() }
        binding.btnPlayNow.setOnClickListener {
            val idx = Storage.getLastLevel(this) ?: 0
            startActivity(Intent(this, MainActivity::class.java).putExtra("levelIndex", idx))
        }

        // System back
        onBackPressedDispatcher.addCallback(this) { finish() }

        // Subtle entry animations
        animateIn(binding.btnBack, 0L)
        animateIn(binding.btnPlayNow, 80L)
        animateIn(binding.btnClose, 80L)
    }

    override fun onResume() {
        super.onResume()
        // If background changed in Settings, refresh
        binding.bgImage.setImageResource(Theme.backgroundRes(this))
    }

    private fun animateIn(view: View, delay: Long) {
        view.alpha = 0f
        view.translationY = 16f
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(delay)
            .setDuration(240)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
    }
}
