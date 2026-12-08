package com.example.miniclicker
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        val info = TextView(this).apply {
            text = "1. Выдай разрешения.\n2. Открой панель.\nВыход из черного экрана: ГРОМКОСТЬ ВНИЗ."
        }
        val btnOverlay = Button(this).apply {
            text = "1. Поверх окон"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }
        val btnAccess = Button(this).apply {
            text = "2. Спец. возможности"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val btnShow = Button(this).apply {
            text = "3. Открыть / Скрыть панель"
            setOnClickListener {
                val s = ClickerService.instance
                if (s == null || !Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Выдай оба разрешения!", Toast.LENGTH_SHORT).show()
                } else s.toggleFloatingPanel()
            }
        }
        listOf(info, btnOverlay, btnAccess, btnShow).forEach { layout.addView(it) }
        setContentView(layout)
    }
}
