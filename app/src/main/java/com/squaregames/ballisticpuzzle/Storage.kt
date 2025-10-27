package com.squaregames.ballisticpuzzle

import android.content.Context
import androidx.core.content.edit

object Storage {
    private const val PREF = "bprefs"

    // --- existing stars / last level (keep yours if already present) ---
    fun saveStars(ctx: Context, levelIndex: Int, stars: Int) {
        val p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val key = "stars_$levelIndex"
        val prev = p.getInt(key, 0)
        if (stars > prev) p.edit { putInt(key, stars) }
    }
    fun getStars(ctx: Context, levelIndex: Int): Int =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("stars_$levelIndex", 0)

    fun setLastLevel(ctx: Context, idx: Int) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit { putInt("last_level", idx) }
    }
    fun getLastLevel(ctx: Context): Int? {
        val p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return if (p.contains("last_level")) p.getInt("last_level", 0) else null
    }

    // --- NEW: Background & Trajectory settings ---
    fun setBackgroundIndex(ctx: Context, idx: Int) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit { putInt("bg_index", idx) }
    }
    fun getBackgroundIndex(ctx: Context): Int =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("bg_index", 0) // 0: background.png, 1: background2.png

    fun setTrajectoryEnabled(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit { putBoolean("traj_enabled", enabled) }
    }
    fun isTrajectoryEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("traj_enabled", true)
}
