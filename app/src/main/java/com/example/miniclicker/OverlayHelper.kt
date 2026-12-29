package com.example.miniclicker

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.roundToInt

object OverlayHelper {
    val SWIPE_PALETTE = intArrayOf(
        Color.parseColor("#E6FF1744"),
        Color.parseColor("#E600E676"),
        Color.parseColor("#E6FF9100"),
        Color.parseColor("#E6D500F9"),
        Color.parseColor("#E600E5FF"),
        Color.parseColor("#E6FFEA00"),
        Color.parseColor("#E6FF4081"),
        Color.parseColor("#E6651FFF")
    )

    fun overlayType(): Int = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY

    fun baseFlags(touchable: Boolean = true): Int {
        var f = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (!touchable) f = f or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        return f
    }

    fun getViewSize(ctx: Context, view: View): Pair<Int, Int> {
        val d = ctx.resources.displayMetrics.density
        val vw = when {
            view.width > 0 -> view.width
            view.measuredWidth > 0 -> view.measuredWidth
            else -> (48 * d).toInt()
        }
        val vh = when {
            view.height > 0 -> view.height
            view.measuredHeight > 0 -> view.measuredHeight
            else -> (48 * d).toInt()
        }
        return vw to vh
    }

    fun calcRelative(ctx: Context, view: View, p: WindowManager.LayoutParams): Pair<Float, Float> {
        val dm = ctx.resources.displayMetrics
        val (vw, vh) = getViewSize(ctx, view)
        val maxX = (dm.widthPixels - vw).coerceAtLeast(1)
        val maxY = (dm.heightPixels - vh).coerceAtLeast(1)
        val rx = (p.x.toFloat() / maxX).coerceIn(0f, 1f)
        val ry = (p.y.toFloat() / maxY).coerceIn(0f, 1f)
        return rx to ry
    }

    fun applyRelative(ctx: Context, view: View, p: WindowManager.LayoutParams, wm: WindowManager, rx: Float, ry: Float) {
        val dm = ctx.resources.displayMetrics
        val (vw, vh) = getViewSize(ctx, view)
        val maxX = (dm.widthPixels - vw).coerceAtLeast(0)
        val maxY = (dm.heightPixels - vh).coerceAtLeast(0)
        p.x = (rx.coerceIn(0f, 1f) * maxX).roundToInt().coerceIn(0, maxX)
        p.y = (ry.coerceIn(0f, 1f) * maxY).roundToInt().coerceIn(0, maxY)
        if (view.isAttachedToWindow) {
            wm.updateViewLayout(view, p)
        }
    }

    fun clampToScreen(ctx: Context, view: View, p: WindowManager.LayoutParams, wm: WindowManager) {
        val dm = ctx.resources.displayMetrics
        val (vw, vh) = getViewSize(ctx, view)
        val maxX = (dm.widthPixels - vw).coerceAtLeast(0)
        val maxY = (dm.heightPixels - vh).coerceAtLeast(0)
        p.x = p.x.coerceIn(0, maxX)
        p.y = p.y.coerceIn(0, maxY)
        if (view.isAttachedToWindow) {
            wm.updateViewLayout(view, p)
        }
    }

    fun lightenColor(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) + (255 - Color.red(color)) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) + (255 - Color.green(color)) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) + (255 - Color.blue(color)) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    fun makePanelButton(ctx: Context, label: String, onClick: () -> Unit): Button {
        val d = ctx.resources.displayMetrics.density
        val sz = (44 * d).toInt()
        return Button(ctx).apply {
            text = label
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setShadowLayer(3f, 0f, 1f, Color.BLACK)
            isAllCaps = false
            minWidth = 0
            minHeight = 0
            minimumWidth = 0
            minimumHeight = 0
            includeFontPadding = false
            setPadding(0, 0, 0, 0)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 14f
                setColor(Color.parseColor("#3E3E46"))
                setStroke(2, Color.parseColor("#8A8A98"))
            }
            layoutParams = LinearLayout.LayoutParams(sz, sz).apply {
                setMargins(0, (4 * d).toInt(), 0, (4 * d).toInt())
            }
            setOnClickListener { onClick() }
        }
    }

    fun createCircleView(ctx: Context, label: String, color: Int, radiusPx: Int): TextView {
        val sz = (radiusPx * 2).coerceAtLeast(40)
        val lum = 0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)
        val isLight = lum > 180
        val textCol = if (isLight) Color.parseColor("#111111") else Color.WHITE
        val strokeCol = if (isLight) Color.parseColor("#555555") else Color.WHITE
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setStroke(4, strokeCol)
        }
        return TextView(ctx).apply {
            text = label
            setTextColor(textCol)
            setShadowLayer(3f, 0f, 1f, if (isLight) Color.WHITE else Color.BLACK)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = bg
            width = sz
            height = sz
        }
    }

    fun updateCircleRadius(view: TextView, radiusPx: Int) {
        val sz = (radiusPx * 2).coerceAtLeast(40)
        view.width = sz
        view.height = sz
    }

    fun createOverlayParams(ix: Int, iy: Int) = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        overlayType(),
        baseFlags(true),
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = ix.coerceAtLeast(0)
        y = iy.coerceAtLeast(0)
    }

    fun makeViewDraggable(
        wm: WindowManager,
        touch: View,
        move: View,
        p: WindowManager.LayoutParams,
        onMoved: (() -> Unit)? = null,
        click: (() -> Unit)? = null
    ) {
        var ix = 0
        var iy = 0
        var tx = 0f
        var ty = 0f
        var moved = false
        touch.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    ix = p.x
                    iy = p.y
                    tx = e.rawX
                    ty = e.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tx).toInt()
                    val dy = (e.rawY - ty).toInt()
                    if (abs(dx) > 6 || abs(dy) > 6) moved = true
                    p.x = ix + dx
                    p.y = iy + dy
                    clampToScreen(move.context, move, p, wm)
                    onMoved?.invoke()
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) click?.invoke() else onMoved?.invoke()
                    true
                }
                else -> false
            }
        }
    }

    fun showNodeConfigDialog(ctx: Context, wm: WindowManager, node: ActionNode, idx: Int, onUpdated: () -> Unit) {
        val lay = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1E1E22"))
            setPadding(44, 32, 44, 24)
        }

        fun makeLabel(t: String) = TextView(ctx).apply {
            text = t
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(0, 12, 0, 4)
        }

        fun makeInput(valStr: String) = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(valStr)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.parseColor("#2E2E36"))
            setPadding(24, 18, 24, 18)
        }

        val inDel = makeInput(node.delayMs.toString())
        val chkJitter = CheckBox(ctx).apply {
            text = "Погрешность задержки (±100 мс)"
            isChecked = node.useJitter
            setTextColor(Color.WHITE)
            setPadding(8, 16, 8, 16)
        }
        val inRad = makeInput(node.radiusPx.toString())

        lay.addView(makeLabel("Задержка (1 - 1000000 мс):"))
        lay.addView(inDel)
        lay.addView(chkJitter)
        lay.addView(makeLabel("Радиус зоны действия (10 - 300 px):"))
        lay.addView(inRad)

        var inSw: EditText? = null
        if (node.isSwipe) {
            inSw = makeInput(node.swipeDurationMs.toString())
            lay.addView(makeLabel("Длительность свайпа (мс):"))
            lay.addView(inSw)
        }

        var inHold: EditText? = null
        if (node.isHold) {
            inHold = makeInput(node.holdDurationMs.toString())
            lay.addView(makeLabel("Длительность зажатия (мс):"))
            lay.addView(inHold)
        }

        val titleView = TextView(ctx).apply {
            text = when {
                node.isHold -> "Настройка зажатия #$idx"
                node.isSwipe -> "Настройка свайпа #$idx"
                else -> "Настройка клика #$idx"
            }
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(44, 32, 44, 12)
            setBackgroundColor(Color.parseColor("#1E1E22"))
        }

        val dialog = AlertDialog.Builder(ctx)
            .setCustomTitle(titleView)
            .setView(lay)
            .setPositiveButton("Сохранить") { _, _ ->
                node.delayMs = (inDel.text.toString().toLongOrNull() ?: 2000L).coerceIn(1L, 1_000_000L)
                node.useJitter = chkJitter.isChecked
                val newRad = (inRad.text.toString().toIntOrNull() ?: 23).coerceIn(10, 300)
                node.radiusPx = newRad
                updateCircleRadius(node.startView, newRad)
                clampToScreen(ctx, node.startView, node.startParams, wm)
                val (srx, sry) = calcRelative(ctx, node.startView, node.startParams)
                node.startRelX = srx
                node.startRelY = sry

                node.endView?.let { ev ->
                    updateCircleRadius(ev, newRad)
                    node.endParams?.let { ep ->
                        clampToScreen(ctx, ev, ep, wm)
                        val (erx, ery) = calcRelative(ctx, ev, ep)
                        node.endRelX = erx
                        node.endRelY = ery
                    }
                }
                if (node.isSwipe && inSw != null) {
                    node.swipeDurationMs = (inSw.text.toString().toLongOrNull() ?: 300L).coerceIn(10L, 60_000L)
                }
                if (node.isHold && inHold != null) {
                    node.holdDurationMs = (inHold.text.toString().toLongOrNull() ?: 3000L).coerceIn(50L, 60_000L)
                }
                onUpdated()
            }
            .setNegativeButton("Отмена", null)
            .create()

        dialog.window?.apply {
            setType(overlayType())
            setBackgroundDrawable(GradientDrawable().apply { setColor(Color.parseColor("#1E1E22")) })
        }
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(Color.parseColor("#4FC3F7"))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(Color.LTGRAY)
    }

    fun showCycleConfigDialog(ctx: Context, currentInterval: Long, currentUseGlobal: Boolean, onSave: (Long, Boolean) -> Unit) {
        val lay = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1E1E22"))
            setPadding(44, 32, 44, 24)
        }

        val chkGlobal = CheckBox(ctx).apply {
            text = "Включить цикл (общий интервал)"
            isChecked = currentUseGlobal
            setTextColor(Color.WHITE)
            setPadding(8, 16, 8, 16)
        }
        val label = TextView(ctx).apply {
            text = "Интервал цикла (1 - 1000000 мс):"
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(0, 12, 0, 4)
        }
        val inInterval = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(currentInterval.toString())
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2E2E36"))
            setPadding(24, 18, 24, 18)
        }

        lay.addView(chkGlobal)
        lay.addView(label)
        lay.addView(inInterval)

        val titleView = TextView(ctx).apply {
            text = "Настройки цикла"
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(44, 32, 44, 12)
            setBackgroundColor(Color.parseColor("#1E1E22"))
        }

        val dialog = AlertDialog.Builder(ctx)
            .setCustomTitle(titleView)
            .setView(lay)
            .setPositiveButton("Сохранить") { _, _ ->
                val v = (inInterval.text.toString().toLongOrNull() ?: 2000L).coerceIn(1L, 1_000_000L)
                onSave(v, chkGlobal.isChecked)
            }
            .setNegativeButton("Отмена", null)
            .create()

        dialog.window?.apply {
            setType(overlayType())
            setBackgroundDrawable(GradientDrawable().apply { setColor(Color.parseColor("#1E1E22")) })
        }
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(Color.parseColor("#4FC3F7"))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(Color.LTGRAY)
    }
}
