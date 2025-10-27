package com.squaregames.ballisticpuzzle

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.squaregames.ballisticpuzzle.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity(), GameView.Listener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var gameView: GameView

    private var currentLevelIndex: Int = 0
    private val ui = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Which level to open
        currentLevelIndex = intent.getIntExtra("levelIndex", 0)
        binding.tvLevel.text = "Level ${currentLevelIndex + 1}"
        Storage.setLastLevel(this, currentLevelIndex) // persist immediately

        // Add GameView under the HUD
        gameView = GameView(this, currentLevelIndex, this)
        binding.root.addView(gameView, 0)

        // Buttons
        binding.btnRestart.setOnClickListener { restartLevel() }
        binding.btnExit.setOnClickListener {
            // Go to Level Select without finishing this activity
            startActivity(Intent(this, LevelSelectActivity::class.java))
        }

        // Initial HUD placeholders (GameView will update shortly)
        binding.tvShots.text = "Shots: —"
        binding.tvTargets.text = "Targets: —"
    }

    // ----------------- Convenience -----------------
    private fun showLoading(show: Boolean) {
        binding.loadingOverlay.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun restartLevel() {
        showLoading(true)
        ui.post {
            // Ask GameView to reload the same level on its own thread
            gameView.requestLevel(currentLevelIndex)
            Storage.setLastLevel(this, currentLevelIndex) // persist
            binding.tvLevel.text = "Level ${currentLevelIndex + 1}"
            showLoading(false)
        }
    }

    private fun nextLevelOrExit() {
        showLoading(true)
        ui.post {
            val next = currentLevelIndex + 1
            if (next < LevelData.levelCount) {
                currentLevelIndex = next
                gameView.requestLevel(currentLevelIndex)
                Storage.setLastLevel(this, currentLevelIndex) // persist
                binding.tvLevel.text = "Level ${currentLevelIndex + 1}"
                showLoading(false)
            } else {
                // No more levels → go to Level Select
                startActivity(Intent(this, LevelSelectActivity::class.java))
                showLoading(false)
            }
        }
    }

    // ----------------- GameView.Listener -----------------
    override fun onHudUpdate(shotsLeft: Int, targetsLeft: Int) {
        binding.tvShots.text = "Shots: $shotsLeft"
        binding.tvTargets.text = "Targets: $targetsLeft"
    }

    override fun onLevelComplete(stars: Int) {
        Storage.saveStars(this, currentLevelIndex, stars)
        Storage.setLastLevel(this, currentLevelIndex) // persist last played
        LevelDialog.showWin(
            context = this,
            stars = stars,
            onNext = { nextLevelOrExit() },
            onLevelSelect = {
                startActivity(Intent(this, LevelSelectActivity::class.java))
            }
        )
    }

    override fun onLevelFail() {
        Storage.setLastLevel(this, currentLevelIndex) // persist last tried
        LevelDialog.showFail(
            context = this,
            onRetry = { restartLevel() },
            onLevelSelect = {
                startActivity(Intent(this, LevelSelectActivity::class.java))
            }
        )
    }

    // ----------------- Lifecycle -----------------
    override fun onPause() {
        super.onPause()
        gameView.pause()
    }

    override fun onResume() {
        super.onResume()
        gameView.resume()
    }
}
