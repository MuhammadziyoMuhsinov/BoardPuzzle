package com.squaregames.ballisticpuzzle

import android.content.Context

object Theme {
    fun backgroundRes(ctx: Context): Int {
        return when (Storage.getBackgroundIndex(ctx)) {
            1 -> R.drawable.background2
            else -> R.drawable.background
        }
    }
}
