package com.example.tetris.ui

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View

/**
 * Provides console-like press-and-hold auto-repeat (DAS / ARR) for on-screen touch buttons.
 */
class RepeatTouchListener(
    private val initialDelayMs: Long = 170L,
    private val repeatIntervalMs: Long = 55L,
    private val onTrigger: () -> Unit
) : View.OnTouchListener {

    private val handler = Handler(Looper.getMainLooper())
    private var active = false

    private val repeatRunnable = object : Runnable {
        override fun run() {
            if (!active) return
            onTrigger()
            handler.postDelayed(this, repeatIntervalMs)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(v: View, event: MotionEvent): Boolean {
        return when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                v.isPressed = true
                active = true
                onTrigger()
                handler.removeCallbacks(repeatRunnable)
                handler.postDelayed(repeatRunnable, initialDelayMs)
                true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                v.isPressed = false
                active = false
                handler.removeCallbacks(repeatRunnable)
                true
            }
            else -> false
        }
    }
}
