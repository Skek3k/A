package com.example.miniclicker

import android.view.WindowManager
import android.widget.TextView

data class ActionNode(
    val isSwipe: Boolean,
    val color: Int,
    var delayMs: Long = 2000L,
    var swipeDurationMs: Long = 300L,
    var useJitter: Boolean = true,
    var radiusPx: Int = 23,
    var startRelX: Float = 0.5f,
    var startRelY: Float = 0.5f,
    var endRelX: Float = 0.7f,
    var endRelY: Float = 0.5f,
    val startView: TextView,
    val startParams: WindowManager.LayoutParams,
    val endView: TextView? = null,
    val endParams: WindowManager.LayoutParams? = null,
    var isHold: Boolean = false,
    var holdDurationMs: Long = 3000L
)
