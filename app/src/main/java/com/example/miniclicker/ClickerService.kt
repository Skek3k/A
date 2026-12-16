package com.example.miniclicker

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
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
import android.widget.Toast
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
    private var panelParams: WindowManager.LayoutParams? = null
    private var isRunning = false
    private var step = 0
    private var savedDarkLevel = 0
    private lateinit var btnPlay: Button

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

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        handler.post {
            nm.keepAllInBounds()
            val pView = panel
            val pPar = panelParams
            if (pView != null && pPar != null) {
                OverlayHelper.clampToScreen(this, pView, pPar, wm)
            }
        }
    }

    fun toggleFloatingPanel() {
        if (panel != null) removePanel() else createPanel()
    }

    private fun createPanel() {
        val d = resources.displayMetrics.density
        val p = (6 * d).toInt()
        val btnSz = (46 * d).toInt()

        val rootRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 20f
                setColor(Color.parseColor("#F018181C"))
                setStroke(3, Color.parseColor("#6E6E7A"))
            }
            setPadding(p, p, p, p)
        }

        val sliderDrawer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18f
                setColor(Color.parseColor("#F0222228"))
                setStroke(3, Color.parseColor("#6E6E7A"))
            }
            setPadding((12 * d).toInt(), (8 * d).toInt(), (12 * d).toInt(), (8 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins((6 * d).toInt(), (36 * d).toInt(), 0, 0)
            }
        }

        val pctText = TextView(this).apply {
            text = "$savedDarkLevel%"
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            width = (42 * d).toInt()
        }

        val seekBar = SeekBar(this).apply {
            max = 100
            progress = savedDarkLevel
            layoutParams = LinearLayout.LayoutParams((160 * d).toInt(), (36 * d).toInt())
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, prog: Int, fromUser: Boolean) {
                    pctText.text = "$prog%"
                    if (fromUser) {
                        savedDarkLevel = prog
                        bs.setBrightnessLevel(prog)
                    }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }

        lateinit var arrowBtn: TextView

        fun toggleDrawer() {
            if (sliderDrawer.visibility == View.VISIBLE) {
                sliderDrawer.visibility = View.GONE
                arrowBtn.text = "▶"
                if (bs.isActive()) bs.hide()
            } else {
                seekBar.progress = savedDarkLevel
                pctText.text = "$savedDarkLevel%"
                sliderDrawer.visibility = View.VISIBLE
                arrowBtn.text = "◀"
            }
            val pPar = panelParams
            if (pPar != null) {
                rootRow.post { OverlayHelper.clampToScreen(this, rootRow, pPar, wm) }
            }
        }
        val btnHideDrawer = TextView(this).apply {
            text = "◀"
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding((8 * d).toInt(), (4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt())
            setOnClickListener { toggleDrawer() }
        }

        sliderDrawer.addView(seekBar)
        sliderDrawer.addView(pctText)
        sliderDrawer.addView(btnHideDrawer)

        val drag = TextView(this).apply {
            text = "≡"
            setTextColor(Color.WHITE)
            textSize = 22f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 4)
        }

        val sunRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 14f
                setColor(Color.parseColor("#3E3E46"))
                setStroke(2, Color.parseColor("#6E6E7A"))
            }
            layoutParams = LinearLayout.LayoutParams(btnSz, btnSz).apply {
                setMargins(0, 5, 0, 5)
            }
        }

        val sunIcon = TextView(this).apply {
            text = "☀️"
            textSize = 17f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.4f)
            setOnClickListener {
                sliderDrawer.visibility = View.GONE
                arrowBtn.text = "▶"
                panel?.visibility = View.GONE
                nm.nodes.forEach {
                    it.startView.visibility = View.GONE
                    it.endView?.visibility = View.GONE
                }
                val target = if (savedDarkLevel >= 100) 0 else savedDarkLevel
                bs.setBrightnessLevel(target)
                Toast.makeText(this@ClickerService, "Свет вернёт кнопка Громкость Вниз", Toast.LENGTH_SHORT).show()
            }
        }

        arrowBtn = TextView(this).apply {
            text = "▶"
            textSize = 11f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadii = floatArrayOf(0f, 0f, 12f, 12f, 12f, 12f, 0f, 0f)
                setColor(Color.parseColor("#52525C"))
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.8f)
            setOnClickListener { toggleDrawer() }
        }

        sunRow.addView(sunIcon)
        sunRow.addView(arrowBtn)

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

        listOf(drag, sunRow, btnPlay, bAdd, bSw, bDel, bCls).forEach { box.addView(it) }
        rootRow.addView(box)
        rootRow.addView(sliderDrawer)

        val par = OverlayHelper.createOverlayParams(24, 220)
        OverlayHelper.makeViewDraggable(wm, drag, rootRow, par, null)
        wm.addView(rootRow, par)
        panel = rootRow
        panelParams = par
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
        bs.hide(panel, nm.nodes)
    }

    private fun removePanel() {
        stopAll()
        nm.clearAll()
        panel?.let {
            if (it.isAttachedToWindow) wm.removeView(it)
            panel = null
            panelParams = null
        }
    }

    override fun onKeyEvent(e: KeyEvent): Boolean {
        if (bs.isActive() &&
            e.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN &&
            e.action == KeyEvent.ACTION_DOWN
        ) {
            bs.hide(panel, nm.nodes)
            return true
        }
        return super.onKeyEvent(e)
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}

    override fun onInterrupt() {}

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
