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
        val num = nodes.size + 1
        val dm = ctx.resources.displayMetrics
        val defRad = (24 * dm.density).toInt().coerceAtLeast(22)
        val cx = (dm.widthPixels / 2 - defRad).coerceAtLeast(40)
        val cy = (dm.heightPixels / 2 - defRad).coerceAtLeast(120)

        val baseSwipeColor = if (isSwipe) {
            val c = OverlayHelper.SWIPE_PALETTE[swipeColorIndex % OverlayHelper.SWIPE_PALETTE.size]
            swipeColorIndex++
            c
        } else 0

        val startColor = when {
            isHold -> Color.parseColor("#E634343A") // тёмно-серый / чёрный
            isSwipe -> OverlayHelper.lightenColor(baseSwipeColor, 0.45f) // светлее
            else -> Color.parseColor("#F5FFFFFF") // белый клик
        }

        val startView = OverlayHelper.createCircleView(ctx, "$num", startColor, defRad)
        val offset = ((num - 1) * 36) % 180
        val sp = OverlayHelper.createOverlayParams(cx + offset, cy + offset)

        var endView: TextView? = null
        var ep: WindowManager.LayoutParams? = null
        if (isSwipe) {
            // Тот же номер, но цвет темнее/насыщеннее
            endView = OverlayHelper.createCircleView(ctx, "$num", baseSwipeColor, defRad)
            ep = OverlayHelper.createOverlayParams(
                (cx + 150 + offset).coerceAtMost(dm.widthPixels - defRad * 2).coerceAtLeast(defRad),
                cy + offset
            )
        }

        val node = ActionNode(
            isSwipe = isSwipe,
            color = if (isSwipe) baseSwipeColor else startColor,
            delayMs = 2000L,
            swipeDurationMs = 300L,
            useJitter = true,
            radiusPx = defRad,
            startRelX = 0.5f,
            startRelY = 0.5f,
            endRelX = 0.7f,
            endRelY = 0.5f,
            startView = startView,
            startParams = sp,
            endView = endView,
            endParams = ep,
            isHold = isHold,
            holdDurationMs = 3000L
        )

        OverlayHelper.makeViewDraggable(
            wm, startView, startView, sp,
            onMoved = {
                val (rx, ry) = OverlayHelper.calcRelative(ctx, startView, sp)
                node.startRelX = rx
                node.startRelY = ry
                onVisualChanged()
            },
            click = { if (!running()) OverlayHelper.showNodeConfigDialog(ctx, wm, node, num, onVisualChanged) }
        )
        wm.addView(startView, sp)
        OverlayHelper.clampToScreen(ctx, startView, sp, wm)
        val (srx, sry) = OverlayHelper.calcRelative(ctx, startView, sp)
        node.startRelX = srx
        node.startRelY = sry

        if (endView != null && ep != null) {
            OverlayHelper.makeViewDraggable(
                wm, endView, endView, ep,
                onMoved = {
                    val (rx, ry) = OverlayHelper.calcRelative(ctx, endView, ep)
                    node.endRelX = rx
                    node.endRelY = ry
                    onVisualChanged()
                },
                click = { if (!running()) OverlayHelper.showNodeConfigDialog(ctx, wm, node, num, onVisualChanged) }
            )
            wm.addView(endView, ep)
            OverlayHelper.clampToScreen(ctx, endView, ep, wm)
            val (erx, ery) = OverlayHelper.calcRelative(ctx, endView, ep)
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
