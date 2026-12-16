package com.example.miniclicker

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.view.View
import android.view.WindowManager
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class SwipeLineOverlay(ctx: Context, private val nodesProvider: () -> List<ActionNode>) : View(ctx) {
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val nodes = nodesProvider()
        for (n in nodes) {
            if (!n.isSwipe || n.endView == null || n.endParams == null) continue
            if (n.startView.visibility != VISIBLE || n.endView.visibility != VISIBLE) continue

            val sw = if (n.startView.width > 0) n.startView.width else n.radiusPx * 2
            val sh = if (n.startView.height > 0) n.startView.height else n.radiusPx * 2
            val ew = if (n.endView.width > 0) n.endView.width else n.radiusPx * 2
            val eh = if (n.endView.height > 0) n.endView.height else n.radiusPx * 2

            val x1 = n.startParams.x + sw / 2f
            val y1 = n.startParams.y + sh / 2f
            val x2 = n.endParams.x + ew / 2f
            val y2 = n.endParams.y + eh / 2f

            val semiColor = Color.argb(115, Color.red(n.color), Color.green(n.color), Color.blue(n.color))
            linePaint.color = semiColor
            linePaint.strokeWidth = (n.radiusPx * 0.45f).coerceIn(8f, 22f)

            canvas.drawLine(x1, y1, x2, y2, linePaint)

            val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
            val headLen = (n.radiusPx * 0.7f).coerceIn(14f, 32f)
            val a1 = angle - Math.PI / 6
            val a2 = angle + Math.PI / 6
            canvas.drawLine(x2, y2, (x2 - headLen * cos(a1)).toFloat(), (y2 - headLen * sin(a1)).toFloat(), linePaint)
            canvas.drawLine(x2, y2, (x2 - headLen * cos(a2)).toFloat(), (y2 - headLen * sin(a2)).toFloat(), linePaint)
        }
    }

    companion object {
        fun createParams(): WindowManager.LayoutParams {
            return WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                OverlayHelper.overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
    }
}
