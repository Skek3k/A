package com.example.miniclicker

import android.content.Context
import android.graphics.Color
import android.view.WindowManager
import android.widget.TextView

class NodeManager(private val ctx: Context, private val wm: WindowManager) {
    val nodes = mutableListOf<ActionNode>()

    fun addNode(isSwipe: Boolean, running: () -> Boolean) {
        val idx = nodes.size + 1
        val dm = ctx.resources.displayMetrics
        val defRad = (24 * dm.density).toInt().coerceAtLeast(22)
        val cx = (dm.widthPixels / 2 - defRad).coerceAtLeast(40)
        val cy = (dm.heightPixels / 2 - defRad).coerceAtLeast(120)

        val sv = OverlayHelper.createCircleView(
            ctx,
            if (isSwipe) "${idx}S" else "$idx",
            Color.parseColor("#E60288D1"),
            defRad
        )
        val offset = ((idx - 1) * 36) % 180
        val sp = OverlayHelper.createOverlayParams(cx + offset, cy + offset)

        var ev: TextView? = null
        var ep: WindowManager.LayoutParams? = null
        if (isSwipe) {
            ev = OverlayHelper.createCircleView(ctx, "${idx}E", Color.parseColor("#E6E65100"), defRad)
            ep = OverlayHelper.createOverlayParams(
                (cx + 140 + offset).coerceAtMost(dm.widthPixels - defRad * 2),
                cy + offset
            )
        }

        val node = ActionNode(isSwipe, 2000L, 300L, true, defRad, sv, sp, ev, ep)
        OverlayHelper.makeViewDraggable(wm, sv, sv, sp) {
            if (!running()) OverlayHelper.showNodeConfigDialog(ctx, wm, node, idx)
        }
        wm.addView(sv, sp)
        OverlayHelper.clampToScreen(ctx, sv, sp, wm)

        if (ev != null && ep != null) {
            OverlayHelper.makeViewDraggable(wm, ev, ev, ep) {
                if (!running()) OverlayHelper.showNodeConfigDialog(ctx, wm, node, idx)
            }
            wm.addView(ev, ep)
            OverlayHelper.clampToScreen(ctx, ev, ep, wm)
        }
        nodes.add(node)
    }

    fun keepAllInBounds() {
        nodes.forEach {
            OverlayHelper.clampToScreen(ctx, it.startView, it.startParams, wm)
            if (it.endView != null && it.endParams != null) {
                OverlayHelper.clampToScreen(ctx, it.endView, it.endParams, wm)
            }
        }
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
