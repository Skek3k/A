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

object OverlayHelper {
    fun overlayType(): Int = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY

    fun baseFlags(touchable: Boolean = true): Int {
        var f = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (!touchable) f = f or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        return f
    }

    fun clampToScreen(ctx: Context, view: View, p: WindowManager.LayoutParams, wm: WindowManager) {
        val dm = ctx.resources.displayMetrics
        val vw = when {
            view.width > 0 -> view.width
            view.measuredWidth > 0 -> view.measuredWidth
            else -> (48 * dm.density).toInt()
        }
        val vh = when {
            view.height > 0 -> view.height
            view.measuredHeight > 0 -> view.measuredHeight
            else -> (48 * dm.density).toInt()
        }
        val maxX = (dm.widthPixels - vw).coerceAtLeast(0)
        val maxY = (dm.heightPixels - vh).coerceAtLeast(0)
        p.x = p.x.coerceIn(0, maxX)
        p.y = p.y.coerceIn(0, maxY)
        if (view.isAttachedToWindow) {
            wm.updateViewLayout(view, p)
        }
    }

    fun makePanelButton(ctx: Context, label: String, onClick: () -> Unit): Button {
        val d = ctx.resources.displayMetrics.density
        val sz = (46 * d).toInt()
        return Button(ctx).apply {
            text = label
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 0)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 14f
                setColor(Color.parseColor("#3E3E46"))
                setStroke(2, Color.parseColor("#6E6E7A"))
            }
            layoutParams = LinearLayout.LayoutParams(sz, sz).apply { setMargins(0, 5, 0, 5) }
            setOnClickListener { onClick() }
        }
    }

    fun createCircleView(ctx: Context, label: String, color: Int, radiusPx: Int): TextView {
        val sz = (radiusPx * 2).coerceAtLeast(40)
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setStroke(4, Color.WHITE)
        }
        return TextView(ctx).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 14f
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
        click: (() -> Unit)?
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
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) click?.invoke()
                    true
                }
                else -> false
            }
        }
    }

    fun showNodeConfigDialog(ctx: Context, wm: WindowManager, node: ActionNode, idx: Int) {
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
        lay.addView(makeLabel("Радиус зоны клика (10 - 300 px):"))
        lay.addView(inRad)

        var inSw: EditText? = null
        if (node.isSwipe) {
            inSw = makeInput(node.swipeDurationMs.toString())
            lay.addView(makeLabel("Длительность свайпа (мс):"))
            lay.addView(inSw)
        }

        val titleView = TextView(ctx).apply {
            text = "Настройка цели #$idx"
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
                node.endView?.let { ev ->
                    updateCircleRadius(ev, newRad)
                    node.endParams?.let { ep -> clampToScreen(ctx, ev, ep, wm) }
                }
                if (node.isSwipe && inSw != null) {
                    node.swipeDurationMs = (inSw.text.toString().toLongOrNull() ?: 300L).coerceIn(10L, 60_000L)
                }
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
