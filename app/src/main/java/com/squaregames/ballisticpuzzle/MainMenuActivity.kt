package com.squaregames.ballisticpuzzle

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.appcompat.app.AppCompatActivity
import com.squaregames.ballisticpuzzle.databinding.ActivityMainMenuBinding

class MainMenuActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainMenuBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainMenuBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Apply chosen background from Settings
        binding.bgImage.setImageResource(Theme.backgroundRes(this))

        // Clicks
        binding.btnPlay.setOnClickListener {
            val idx = Storage.getLastLevel(this) ?: 0
            startActivity(Intent(this, MainActivity::class.java).putExtra("levelIndex", idx))
        }
        binding.btnLevels.setOnClickListener {
            startActivity(Intent(this, LevelSelectActivity::class.java))
        }
        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        binding.btnRules.setOnClickListener {
            startActivity(Intent(this, RulesActivity::class.java))
        }
        binding.btnExit.setOnClickListener { finishAffinity() }

        // Entry animations (subtle but premium feel)
        animateIn(binding.hero, delay = 0L)
        animateIn(binding.menuCard, delay = 80L)
        for (i in 0 until binding.menuCard.childCount) {
            animateIn(binding.menuCard.getChildAt(i), delay = 160L + i * 40L)
        }
    }

    private fun animateIn(view: View, delay: Long) {
        view.alpha = 0f
        view.translationY = 18f
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(delay)
            .setDuration(260)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
    }

    override fun onResume() {
        super.onResume()
        // If user switched background in Settings, refresh
        binding.bgImage.setImageResource(Theme.backgroundRes(this))
    }
}
