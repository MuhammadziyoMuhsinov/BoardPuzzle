package com.squaregames.ballisticpuzzle

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.squaregames.ballisticpuzzle.databinding.ActivityLevelSelectBinding

class LevelSelectActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLevelSelectBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLevelSelectBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val totalLevels = LevelData.levelCount

        // total stars
        var totalStars = 0
        for (i in 0 until totalLevels) totalStars += Storage.getStars(this, i)
        binding.tvTotalStars.text = "$totalStars / ${totalLevels * 3}"

        // grid
        val span = 4 // 4 columns looks great on phones
        binding.rvLevels.layoutManager = GridLayoutManager(this, span)

        val adapter = LevelAdapter(
            totalLevels = totalLevels,
            getStars = { idx -> Storage.getStars(this, idx) },
            isLocked = { idx ->
                if (idx == 0) false else Storage.getStars(this, idx - 1) == 0
            },
            onOpen = { idx ->
                startActivity(Intent(this, MainActivity::class.java).putExtra("levelIndex", idx))
            }
        )
        binding.rvLevels.adapter = adapter
    }
}
