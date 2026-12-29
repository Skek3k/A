package com.example.miniclicker

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var btnOverlay: Button
    private lateinit var btnAccess: Button
    private lateinit var btnShow: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val pad = (20 * d).toInt()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(pad, (36 * d).toInt(), pad, pad)
        }

        val title = TextView(this).apply {
            text = "MiniClicker"
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, (8 * d).toInt())
        }

        val info = TextView(this).apply {
            text = "Выполни шаги по порядку. Экстренный стоп кликов и яркости: кнопка ГРОМКОСТЬ ВНИЗ."
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 0, 0, (24 * d).toInt())
        }

        fun makeStepButton(label: String, bgHex: String, onClick: () -> Unit): Button {
            return Button(this).apply {
                text = label
                textSize = 16f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                setPadding((20 * d).toInt(), (16 * d).toInt(), (20 * d).toInt(), (16 * d).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 16 * d
                    setColor(Color.parseColor(bgHex))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, (16 * d).toInt())
                }
                setOnClickListener { onClick() }
            }
        }

        btnOverlay = makeStepButton("1. Разрешение поверх окон", "#263238") {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        }

        btnAccess = makeStepButton("2. Специальные возможности", "#263238") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        btnShow = makeStepButton("3. Открыть / Скрыть панель", "#0277BD") {
            val s = ClickerService.instance
            if (s == null) {
                Toast.makeText(this@MainActivity, "Сначала включи специальные возможности (шаг 2)!", Toast.LENGTH_SHORT).show()
            } else {
                s.toggleFloatingPanel()
            }
        }

        listOf(title, info, btnOverlay, btnAccess, btnShow).forEach { layout.addView(it) }
        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        val overlayOk = Settings.canDrawOverlays(this)
        val accessOk = isAccessibilityEnabled()

        btnOverlay.visibility = if (overlayOk) Button.GONE else Button.VISIBLE
        btnAccess.visibility = if (accessOk) Button.GONE else Button.VISIBLE

        btnShow.text = if (overlayOk && accessOk) {
            "Открыть / Скрыть панель"
        } else {
            "3. Открыть / Скрыть панель"
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        if (ClickerService.instance != null) return true
        val expected = "$packageName/${ClickerService::class.java.name}"
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }
}
