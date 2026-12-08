package com.example.miniclicker
import android.app.AlertDialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.*
import android.widget.*
import kotlin.math.abs
object OverlayHelper {
    fun makePanelButton(ctx: Context, label: String, onClick: () -> Unit): Button {
        val sz = (44 * ctx.resources.displayMetrics.density).toInt()
        return Button(ctx).apply {
            text = label; textSize = 15f; setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(sz, sz).apply { setMargins(0, 4, 0, 4) }
            setOnClickListener { onClick() }
        }
    }
    fun createCircleView(ctx: Context, label: String, color: Int): TextView {
        val sz = (46 * ctx.resources.displayMetrics.density).toInt()
        val bg = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color); setStroke(4, Color.WHITE) }
        return TextView(ctx).apply {
            text = label; setTextColor(Color.WHITE); textSize = 14f
            gravity = Gravity.CENTER; background = bg; width = sz; height = sz
        }
    }
    fun createOverlayParams(ix: Int, iy: Int) = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START; x = ix; y = iy }
    fun makeViewDraggable(wm: WindowManager, touch: View, move: View, p: WindowManager.LayoutParams, click: (() -> Unit)?) {
        var ix = 0; var iy = 0; var tx = 0f; var ty = 0f; var moved = false
        touch.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { ix = p.x; iy = p.y; tx = e.rawX; ty = e.rawY; moved = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tx).toInt(); val dy = (e.rawY - ty).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    p.x = ix + dx; p.y = iy + dy; wm.updateViewLayout(move, p); true
                }
                MotionEvent.ACTION_UP -> { if (!moved) click?.invoke(); true }
                else -> false
            }
        }
    }
    fun showNodeConfigDialog(ctx: Context, node: ActionNode, idx: Int) {
        val lay = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 20, 40, 20) }
        val inDel = EditText(ctx).apply { inputType = InputType.TYPE_CLASS_NUMBER; setText(node.delayMs.toString()) }
        lay.addView(TextView(ctx).apply { text = "Базовая задержка ±100мс (1 - 1000000 мс):" }); lay.addView(inDel)
        var inSw: EditText? = null
        if (node.isSwipe) {
            inSw = EditText(ctx).apply { inputType = InputType.TYPE_CLASS_NUMBER; setText(node.swipeDurationMs.toString()) }
            lay.addView(TextView(ctx).apply { text = "Длительность свайпа (мс):" }); lay.addView(inSw)
        }
        AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Цель #$idx").setView(lay)
            .setPositiveButton("ОК") { _, _ ->
                node.delayMs = (inDel.text.toString().toLongOrNull() ?: 2000L).coerceIn(1L, 1_000_000L)
                if (node.isSwipe && inSw != null) node.swipeDurationMs = (inSw.text.toString().toLongOrNull() ?: 300L).coerceIn(10L, 60_000L)
            }.setNegativeButton("Отмена", null).create().apply {
                window?.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY); show()
            }
    }
}
