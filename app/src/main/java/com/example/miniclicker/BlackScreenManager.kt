package com.example.miniclicker
import android.content.Context
import android.graphics.*
import android.os.Build
import android.view.*
import android.widget.Toast
class BlackScreenManager(private val ctx: Context, private val wm: WindowManager) {
    private var view: View? = null
    fun isActive() = view != null
    fun show(panel: View?, nodes: List<ActionNode>) {
        if (view != null) return
        panel?.visibility = View.GONE
        nodes.forEach { it.startView.visibility = View.GONE; it.endView?.visibility = View.GONE }
        view = View(ctx).apply { setBackgroundColor(Color.BLACK) }
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE
        ).apply {
            screenBrightness = 0.01f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        wm.addView(view, p)
        Toast.makeText(ctx, "Черный экран. Стоп: Громкость Вниз", Toast.LENGTH_SHORT).show()
    }
    fun hide(panel: View?, nodes: List<ActionNode>) {
        view?.let { wm.removeView(it); view = null }
        panel?.visibility = View.VISIBLE
        nodes.forEach { it.startView.visibility = View.VISIBLE; it.endView?.visibility = View.VISIBLE }
    }
}
