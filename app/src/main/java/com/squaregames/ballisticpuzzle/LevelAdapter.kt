package com.squaregames.ballisticpuzzle

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView

class LevelAdapter(
    private val totalLevels: Int,
    private val getStars: (Int) -> Int,
    private val isLocked: (Int) -> Boolean,
    private val onOpen: (Int) -> Unit
) : RecyclerView.Adapter<LevelAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val tvLevel: TextView = v.findViewById(R.id.tvLevelNumber)
        val star1: ImageView = v.findViewById(R.id.star1)
        val star2: ImageView = v.findViewById(R.id.star2)
        val star3: ImageView = v.findViewById(R.id.star3)
        val lockOverlay: View = v.findViewById(R.id.lockOverlay)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_level, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = totalLevels

    override fun onBindViewHolder(h: VH, position: Int) {
        val idx = position
        h.tvLevel.text = (idx + 1).toString()

        // stars
        val stars = getStars(idx)
        val starViews = listOf(h.star1, h.star2, h.star3)
        for (i in 0..2) {
            starViews[i].setImageResource(if (i < stars) R.drawable.ic_star_filled else R.drawable.ic_star_outline)
        }

        // lock
        val locked = isLocked(idx)
        h.lockOverlay.visibility = if (locked) View.VISIBLE else View.GONE

        h.itemView.setOnClickListener {
            if (locked) {
                Toast.makeText(it.context, "Collect a star on the previous level to unlock", Toast.LENGTH_SHORT).show()
            } else {
                onOpen(idx)
            }
        }
    }
}
