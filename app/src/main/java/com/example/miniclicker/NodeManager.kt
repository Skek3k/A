package com.example.miniclicker

import android.content.Context
import android.graphics.Color
import android.view.WindowManager
import android.widget.TextView

class NodeManager(private val ctx: Context, private val wm: WindowManager) {
    val nodes = mutableListOf<ActionNode>()

    fun addNode(isSwipe: Boolean, running: () -> Boolean) {
        val idx = nodes.size + 1
        val defRad = (23 * ctx.resources.displayMetrics.density).toInt().coerceAtLeast(20)
        val sv = OverlayHelper.createCircleView(
            ctx,
            if (isSwipe) "${idx}S" else "$idx",
            Color.parseColor("#CC00A8FF"),
            defRad
        )
        val sp = OverlayHelper.createOverlayParams(250 + idx * 35, 450 + idx * 35)

        var ev: TextView? = null
        var ep: WindowManager.LayoutParams? = null
        if (isSwipe) {
            ev = OverlayHelper.createCircleView(ctx, "${idx}E", Color.parseColor("#CCFF5500"), defRad)
            ep = OverlayHelper.createOverlayParams(480 + idx * 35, 450 + idx * 35)
        }

        val node = ActionNode(isSwipe, 2000L, 300L, true, defRad, sv, sp, ev, ep)
        OverlayHelper.makeViewDraggable(wm, sv, sv, sp) {
            if (!running()) OverlayHelper.showNodeConfigDialog(ctx, wm, node, idx)
        }
        wm.addView(sv, sp)

        if (ev != null && ep != null) {
            OverlayHelper.makeViewDraggable(wm, ev, ev, ep) {
                if (!running()) OverlayHelper.showNodeConfigDialog(ctx, wm, node, idx)
            }
            wm.addView(ev, ep)
        }
        nodes.add(node)
    }

    fun removeLast() {
        if (nodes.isEmpty()) return
        val last = nodes.removeAt(nodes.lastIndex)
        if (last.startView.isAttachedToWindow) wm.removeView(last.startView)
        last.endView?.let { if (it.isAttachedToWindow) wm.removeView(it) }
    }

    fun clearAll() {
        nodes.forEach {
            if (it.startView.isAttachedToWindow) wm.removeView(it.startView)
            it.endView?.let { e -> if (e.isAttachedToWindow) wm.removeView(e) }
        }
        nodes.clear()
    }

    fun setTouchable(touch: Boolean) {
        val f = OverlayHelper.baseFlags(touch)
        nodes.forEach {
            it.startParams.flags = f
            if (it.startView.isAttachedToWindow) wm.updateViewLayout(it.startView, it.startParams)
            if (it.endView != null && it.endParams != null) {
                it.endParams.flags = f
                if (it.endView.isAttachedToWindow) wm.updateViewLayout(it.endView, it.endParams)
            }
        }
    }
}
