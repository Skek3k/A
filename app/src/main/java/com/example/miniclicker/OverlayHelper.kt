package com.example.miniclicker

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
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

    fun makePanelButton(ctx: Context, label: String, onClick: () -> Unit): Button {
        val sz = (42 * ctx.resources.displayMetrics.density).toInt()
        return Button(ctx).apply {
            text = label
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 0)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 12f
                setColor(Color.parseColor("#333333"))
            }
            layoutParams = LinearLayout.LayoutParams(sz, sz).apply { setMargins(0, 4, 0, 4) }
            setOnClickListener { onClick() }
        }
    }

    fun createCircleView(ctx: Context, label: String, color: Int, radiusPx: Int): TextView {
        val sz = (radiusPx * 2).coerceAtLeast(36)
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setStroke(4, Color.WHITE)
        }
        return TextView(ctx).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 13f
            gravity = Gravity.CENTER
            background = bg
            width = sz
            height = sz
        }
    }

    fun updateCircleRadius(view: TextView, radiusPx: Int) {
        val sz = (radiusPx * 2).coerceAtLeast(36)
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
        x = ix
        y = iy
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
                    if (move.isAttachedToWindow) wm.updateViewLayout(move, p)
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
            setBackgroundColor(Color.parseColor("#1E1E1E"))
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
            setBackgroundColor(Color.parseColor("#2E2E2E"))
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
            setPadding(44, 32, 44, 12)
            setBackgroundColor(Color.parseColor("#1E1E1E"))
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
                if (node.startView.isAttachedToWindow) wm.updateViewLayout(node.startView, node.startParams)
                node.endView?.let { ev ->
                    updateCircleRadius(ev, newRad)
                    if (ev.isAttachedToWindow && node.endParams != null) wm.updateViewLayout(ev, node.endParams)
                }
                if (node.isSwipe && inSw != null) {
                    node.swipeDurationMs = (inSw.text.toString().toLongOrNull() ?: 300L).coerceIn(10L, 60_000L)
                }
            }
            .setNegativeButton("Отмена", null)
            .create()

        dialog.window?.apply {
            setType(overlayType())
            setBackgroundDrawable(GradientDrawable().apply { setColor(Color.parseColor("#1E1E1E")) })
        }
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(Color.parseColor("#4FC3F7"))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(Color.LTGRAY)
    }
}
