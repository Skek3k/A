package com.example.miniclicker

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.random.Random

class ClickerService : AccessibilityService() {
    companion object {
        var instance: ClickerService? = null
    }

    private lateinit var wm: WindowManager
    private lateinit var nm: NodeManager
    private lateinit var bs: BlackScreenManager
    private val handler = Handler(Looper.getMainLooper())
    private var panel: LinearLayout? = null
    private var isRunning = false
    private var step = 0
    private lateinit var btnPlay: Button
    private var seekBrightness: SeekBar? = null

    private val offRec = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            if (i?.action == Intent.ACTION_SCREEN_OFF) stopAll()
        }
    }

    private val loop = object : Runnable {
        override fun run() {
            if (!isRunning || nm.nodes.isEmpty()) return
            if (step >= nm.nodes.size) step = 0
            val n = nm.nodes[step]
            GestureExecutor.perform(this@ClickerService, n)
            step = (step + 1) % nm.nodes.size
            val jitter = if (n.useJitter) Random.nextLong(-100L, 101L) else 0L
            val nextDelay = (n.delayMs + jitter).coerceIn(1L, 1_000_000L)
            handler.postDelayed(this, nextDelay)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        nm = NodeManager(this, wm)
        bs = BlackScreenManager(this, wm)
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(offRec, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(offRec, filter)
        }
    }

    fun toggleFloatingPanel() {
        if (panel != null) removePanel() else createPanel()
    }

    private fun createPanel() {
        val d = resources.displayMetrics.density
        val p = (6 * d).toInt()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18f
                setColor(Color.parseColor("#E61C1C1C"))
                setStroke(2, Color.parseColor("#444444"))
            }
            setPadding(p, p, p, p)
        }

        val drag = TextView(this).apply {
            text = "≡"
            setTextColor(Color.LTGRAY)
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 4)
        }

        // Полоска яркости: от 0 (абсолютный черный) до 100 (системная яркость)
        val brightBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, 4, 0, 6)
        }
        val sunLabel = TextView(this).apply {
            text = "☀️"
            textSize = 11f
            gravity = Gravity.CENTER
        }
        val sb = SeekBar(this).apply {
            max = 100
            progress = bs.level
            layoutParams = LinearLayout.LayoutParams((44 * d).toInt(), (24 * d).toInt())
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, prog: Int, fromUser: Boolean) {
                    if (fromUser) bs.setBrightnessLevel(prog)
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        seekBrightness = sb
        brightBox.addView(sunLabel)
        brightBox.addView(sb)

        // Логичная последовательность кнопок: Старт/Пауза -> +Клик -> +Свайп -> -Удалить -> Закрыть
        btnPlay = OverlayHelper.makePanelButton(this, "▶") {
            if (isRunning) stopClicks() else startClicks()
        }
        val bAdd = OverlayHelper.makePanelButton(this, "➕") {
            if (!isRunning) nm.addNode(false) { isRunning }
        }
        val bSw = OverlayHelper.makePanelButton(this, "〰️") {
            if (!isRunning) nm.addNode(true) { isRunning }
        }
        val bDel = OverlayHelper.makePanelButton(this, "➖") {
            if (!isRunning) nm.removeLast()
        }
        val bCls = OverlayHelper.makePanelButton(this, "✖") {
            removePanel()
        }

        listOf(drag, brightBox, btnPlay, bAdd, bSw, bDel, bCls).forEach { box.addView(it) }

        val par = OverlayHelper.createOverlayParams(20, 220)
        OverlayHelper.makeViewDraggable(wm, drag, box, par, null)
        wm.addView(box, par)
        panel = box
    }

    private fun startClicks() {
        if (nm.nodes.isEmpty()) return
        isRunning = true
        step = 0
        btnPlay.text = "⏸"
        nm.setTouchable(false)
        handler.post(loop)
    }

    private fun stopClicks() {
        isRunning = false
        handler.removeCallbacks(loop)
        if (::btnPlay.isInitialized) btnPlay.text = "▶"
        nm.setTouchable(true)
    }

    fun stopAll() {
        stopClicks()
        bs.hide()
        seekBrightness?.progress = 100
    }

    private fun removePanel() {
        stopAll()
        nm.clearAll()
        panel?.let {
            if (it.isAttachedToWindow) wm.removeView(it)
            panel = null
        }
    }

    override fun onKeyEvent(e: KeyEvent): Boolean {
        if ((isRunning || bs.isActive()) &&
            e.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN &&
            e.action == KeyEvent.ACTION_DOWN
        ) {
            stopAll()
            return true
        }
        return super.onKeyEvent(e)
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}

    override fun onInterrupt() {
        // Не сбрасываем состояние при временных системных прерываниях
    }

    override fun onDestroy() {
        removePanel()
        try {
            unregisterReceiver(offRec)
        } catch (_: Exception) {
        }
        instance = null
        super.onDestroy()
    }
}
