package com.example.miniclicker

import android.content.Context
import android.graphics.Color
import android.view.WindowManager
import android.widget.TextView

class NodeManager(
    private val ctx: Context,
    private val wm: WindowManager,
    private val onVisualChanged: () -> Unit
) {
    val nodes = mutableListOf<ActionNode>()
    private var swipeColorIndex = 0

    fun addNode(isSwipe: Boolean, isHold: Boolean = false, running: () -> Boolean) {
        val idx = nodes.size + 1
        val dm = ctx.resources.displayMetrics
        val defRad = (24 * dm.density).toInt().coerceAtLeast(22)
        val cx = (dm.widthPixels / 2 - defRad).coerceAtLeast(40)
        val cy = (dm.heightPixels / 2 - defRad).coerceAtLeast(120)

        val nodeColor = when {
            isHold -> Color.parseColor("#E6FF9800")
            isSwipe -> {
                val c = OverlayHelper.SWIPE_PALETTE[swipeColorIndex % OverlayHelper.SWIPE_PALETTE.size]
                swipeColorIndex++
                c
            }
            else -> Color.parseColor("#E60288D1")
        }

        val label = when {
            isHold -> "H"
            isSwipe -> "1"
            else -> "$idx"
        }

        val sv = OverlayHelper.createCircleView(ctx, label, nodeColor, defRad)
        val offset = ((idx - 1) * 36) % 180
        val sp = OverlayHelper.createOverlayParams(cx + offset, cy + offset)

        var ev: TextView? = null
        var ep: WindowManager.LayoutParams? = null
        if (isSwipe) {
            ev = OverlayHelper.createCircleView(ctx, "2", nodeColor, defRad)
            ep = OverlayHelper.createOverlayParams(
                (cx + 150 + offset).coerceAtMost(dm.widthPixels - defRad * 2).coerceAtLeast(defRad),
                cy + offset
            )
        }

        val node = ActionNode(
            isSwipe, nodeColor, 2000L, 300L, true, defRad,
            0.5f, 0.5f, 0.7f, 0.5f, sv, sp, ev, ep, isHold, 3000L
        )

        OverlayHelper.makeViewDraggable(
            wm, sv, sv, sp,
            onMoved = {
                val (rx, ry) = OverlayHelper.calcRelative(ctx, sv, sp)
                node.startRelX = rx
                node.startRelY = ry
                onVisualChanged()
            },
            click = { if (!running()) OverlayHelper.showNodeConfigDialog(ctx, wm, node, idx, onVisualChanged) }
        )
        wm.addView(sv, sp)
        OverlayHelper.clampToScreen(ctx, sv, sp, wm)
        val (srx, sry) = OverlayHelper.calcRelative(ctx, sv, sp)
        node.startRelX = srx
        node.startRelY = sry

        if (ev != null && ep != null) {
            OverlayHelper.makeViewDraggable(
                wm, ev, ev, ep,
                onMoved = {
                    val (rx, ry) = OverlayHelper.calcRelative(ctx, ev, ep)
                    node.endRelX = rx
                    node.endRelY = ry
                    onVisualChanged()
                },
                click = { if (!running()) OverlayHelper.showNodeConfigDialog(ctx, wm, node, idx, onVisualChanged) }
            )
            wm.addView(ev, ep)
            OverlayHelper.clampToScreen(ctx, ev, ep, wm)
            val (erx, ery) = OverlayHelper.calcRelative(ctx, ev, ep)
            node.endRelX = erx
            node.endRelY = ery
        }
        nodes.add(node)
        onVisualChanged()
    }

    fun applyProportionalLayout() {
        nodes.forEach { n ->
            OverlayHelper.applyRelative(ctx, n.startView, n.startParams, wm, n.startRelX, n.startRelY)
            if (n.endView != null && n.endParams != null) {
                OverlayHelper.applyRelative(ctx, n.endView, n.endParams, wm, n.endRelX, n.endRelY)
            }
        }
        onVisualChanged()
    }

    fun removeLast() {
        if (nodes.isEmpty()) return
        val last = nodes.removeAt(nodes.lastIndex)
        if (last.isSwipe && swipeColorIndex > 0) swipeColorIndex--
        if (last.startView.isAttachedToWindow) wm.removeView(last.startView)
        last.endView?.let { if (it.isAttachedToWindow) wm.removeView(it) }
        onVisualChanged()
    }

    fun clearAll() {
        nodes.forEach {
            if (it.startView.isAttachedToWindow) wm.removeView(it.startView)
            it.endView?.let { e -> if (e.isAttachedToWindow) wm.removeView(e) }
        }
        nodes.clear()
        swipeColorIndex = 0
        onVisualChanged()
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
