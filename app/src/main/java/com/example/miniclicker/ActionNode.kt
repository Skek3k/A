package com.example.miniclicker

import android.view.WindowManager
import android.widget.TextView

data class ActionNode(
    val isSwipe: Boolean,
    var delayMs: Long = 2000L,
    var swipeDurationMs: Long = 300L,
    var useJitter: Boolean = true,
    var radiusPx: Int = 23,
    val startView: TextView,
    val startParams: WindowManager.LayoutParams,
    val endView: TextView? = null,
    val endParams: WindowManager.LayoutParams? = null
)
