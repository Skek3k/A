package com.example.miniclicker
import android.accessibilityservice.AccessibilityService
import android.content.*
import android.graphics.Color
import android.os.*
import android.view.*
import android.view.accessibility.AccessibilityEvent
import android.widget.*
class ClickerService : AccessibilityService() {
    companion object { var instance: ClickerService? = null }
    private lateinit var wm: WindowManager
    private lateinit var nm: NodeManager
    private lateinit var bs: BlackScreenManager
    private val handler = Handler(Looper.getMainLooper())
    private var panel: LinearLayout? = null
    private var isRunning = false
    private var step = 0
    private lateinit var btnPlay: Button
    private val offRec = object : BroadcastReceiver() { override fun onReceive(c: Context?, i: Intent?) { if (i?.action == Intent.ACTION_SCREEN_OFF) stopAll() } }
    private val loop = object : Runnable {
        override fun run() {
            if (!isRunning || nm.nodes.isEmpty()) return
            if (step >= nm.nodes.size) step = 0
            val n = nm.nodes[step]; GestureExecutor.perform(this@ClickerService, n)
            step = (step + 1) % nm.nodes.size
            val jitter = kotlin.random.Random.nextLong(-100L, 101L)
            val nextDelay = (n.delayMs + jitter).coerceIn(1L, 1_000_000L)
            handler.postDelayed(this, nextDelay)
        }
    }
    override fun onServiceConnected() {
        super.onServiceConnected(); instance = this; wm = getSystemService(WINDOW_SERVICE) as WindowManager
        nm = NodeManager(this, wm); bs = BlackScreenManager(this, wm); registerReceiver(offRec, IntentFilter(Intent.ACTION_SCREEN_OFF))
    }
    fun toggleFloatingPanel() { if (panel != null) removePanel() else createPanel() }
    private fun createPanel() {
        val p = (6 * resources.displayMetrics.density).toInt()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#DD222222")); setPadding(p, p, p, p) }
        val drag = TextView(this).apply { text = "≡"; setTextColor(Color.LTGRAY); textSize = 18f; gravity = Gravity.CENTER }
        btnPlay = OverlayHelper.makePanelButton(this, "▶") { if (isRunning) stopClicks() else startClicks() }
        val bAdd = OverlayHelper.makePanelButton(this, "➕") { if (!isRunning) nm.addNode(false) { isRunning } }
        val bSw = OverlayHelper.makePanelButton(this, "〰️") { if (!isRunning) nm.addNode(true) { isRunning } }
        val bDel = OverlayHelper.makePanelButton(this, "➖") { if (!isRunning) nm.removeLast() }
        val bDark = OverlayHelper.makePanelButton(this, "🌙") { if (nm.nodes.isNotEmpty()) { if (!isRunning) startClicks(); bs.show(panel, nm.nodes) } }
        val bCls = OverlayHelper.makePanelButton(this, "✖") { removePanel() }
        listOf(drag, btnPlay, bAdd, bSw, bDel, bDark, bCls).forEach { box.addView(it) }
        val par = OverlayHelper.createOverlayParams(20, 250); OverlayHelper.makeViewDraggable(wm, drag, box, par, null); wm.addView(box, par); panel = box
    }
    private fun startClicks() { if (nm.nodes.isEmpty()) return; isRunning = true; step = 0; btnPlay.text = "⏸"; nm.setTouchable(false); handler.post(loop) }
    private fun stopClicks() { isRunning = false; handler.removeCallbacks(loop); if (::btnPlay.isInitialized) btnPlay.text = "▶"; nm.setTouchable(true) }
    fun stopAll() { stopClicks(); bs.hide(panel, nm.nodes) }
    private fun removePanel() { stopAll(); nm.clearAll(); panel?.let { wm.removeView(it); panel = null } }
    override fun onKeyEvent(e: KeyEvent): Boolean {
        if ((isRunning || bs.isActive()) && e.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && e.action == KeyEvent.ACTION_DOWN) { stopAll(); return true }
        return super.onKeyEvent(e)
    }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() { stopAll() }
    override fun onDestroy() { removePanel(); unregisterReceiver(offRec); instance = null; super.onDestroy() }
}
