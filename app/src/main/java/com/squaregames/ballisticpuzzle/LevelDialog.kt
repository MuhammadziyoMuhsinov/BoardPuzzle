package com.squaregames.ballisticpuzzle

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.Window
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView

object LevelDialog {

    fun showWin(
        context: Context,
        stars: Int,
        onNext: () -> Unit,
        onLevelSelect: () -> Unit
    ) {
        val dialog = buildDialog(context)
        val v = LayoutInflater.from(context).inflate(R.layout.dialog_level, null, false)
        dialog.setContentView(v)

        v.findViewById<TextView>(R.id.tvTitle).text = "Level Complete!"
        v.findViewById<TextView>(R.id.tvMessage).text = "You earned $stars star${if (stars==1) "" else "s"}!"

        val filled = R.drawable.ic_star_filled
        val outline = R.drawable.ic_star_outline
        v.findViewById<ImageView>(R.id.star1).setImageResource(if (stars >= 1) filled else outline)
        v.findViewById<ImageView>(R.id.star2).setImageResource(if (stars >= 2) filled else outline)
        v.findViewById<ImageView>(R.id.star3).setImageResource(if (stars >= 3) filled else outline)

        v.findViewById<Button>(R.id.btnPrimary).apply {
            text = "Next Level"
            setOnClickListener { dialog.dismiss(); onNext() }
        }
        v.findViewById<Button>(R.id.btnSecondary).apply {
            text = "Level Select"
            setOnClickListener { dialog.dismiss(); onLevelSelect() }
        }

        dialog.show()
    }

    fun showFail(
        context: Context,
        onRetry: () -> Unit,
        onLevelSelect: () -> Unit
    ) {
        val dialog = buildDialog(context)
        val v = LayoutInflater.from(context).inflate(R.layout.dialog_level, null, false)
        dialog.setContentView(v)

        v.findViewById<TextView>(R.id.tvTitle).text = "Try Again"
        v.findViewById<TextView>(R.id.tvMessage).text = "You ran out of shots."

        // all outline stars for fail
        val outline = R.drawable.ic_star_outline
        v.findViewById<ImageView>(R.id.star1).setImageResource(outline)
        v.findViewById<ImageView>(R.id.star2).setImageResource(outline)
        v.findViewById<ImageView>(R.id.star3).setImageResource(outline)

        v.findViewById<Button>(R.id.btnPrimary).apply {
            text = "Retry"
            setOnClickListener { dialog.dismiss(); onRetry() }
        }
        v.findViewById<Button>(R.id.btnSecondary).apply {
            text = "Level Select"
            setOnClickListener { dialog.dismiss(); onLevelSelect() }
        }

        dialog.show()
    }

    private fun buildDialog(context: Context): Dialog {
        val d = Dialog(context, R.style.GameDialog)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        d.setCanceledOnTouchOutside(false)
        d.setCancelable(false)
        d.window?.setDimAmount(0.6f)
        return d
    }
}
