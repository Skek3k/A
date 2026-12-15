package com.example.miniclicker

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.view.View
import android.view.WindowManager

class BlackScreenManager(private val ctx: Context, private val wm: WindowManager) {
    private var view: View? = null
    private var params: WindowManager.LayoutParams? = null
    var level: Int = 100
        private set

    fun isActive() = level < 100

    fun setBrightnessLevel(newLevel: Int, panel: View? = null, nodes: List<ActionNode>? = null) {
        level = newLevel.coerceIn(0, 100)
        if (level >= 100) {
            hide(panel, nodes)
            return
        }
        val alpha = ((100 - level) * 255 / 100).coerceIn(0, 255)
        val sysBright = if (level == 0) 0.01f else (level / 100f).coerceIn(0.01f, 1f)

        if (view == null) {
            view = View(ctx).apply { setBackgroundColor(Color.argb(alpha, 0, 0, 0)) }
            params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                OverlayHelper.overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                screenBrightness = sysBright
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            wm.addView(view, params)
        } else {
            view?.setBackgroundColor(Color.argb(alpha, 0, 0, 0))
            params?.let {
                it.screenBrightness = sysBright
                if (view?.isAttachedToWindow == true) wm.updateViewLayout(view, it)
            }
        }
    }

    fun hide(panel: View? = null, nodes: List<ActionNode>? = null) {
        level = 100
        view?.let {
            if (it.isAttachedToWindow) wm.removeView(it)
            view = null
            params = null
        }
        panel?.visibility = View.VISIBLE
        nodes?.forEach {
            it.startView.visibility = View.VISIBLE
            it.endView?.visibility = View.VISIBLE
        }
    }
}
