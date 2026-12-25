package com.example.miniclicker

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

object GestureExecutor {
    fun perform(service: AccessibilityService, node: ActionNode) {
        val r = node.radiusPx.coerceAtLeast(1)
        val angle = Random.nextDouble(0.0, 2.0 * Math.PI)
        val dist = sqrt(Random.nextDouble()) * r
        val rx = (cos(angle) * dist).toFloat()
        val ry = (sin(angle) * dist).toFloat()

        val sw = if (node.startView.width > 0) node.startView.width else r * 2
        val sh = if (node.startView.height > 0) node.startView.height else r * 2
        val sx = (node.startParams.x + sw / 2f + rx).coerceAtLeast(0f)
        val sy = (node.startParams.y + sh / 2f + ry).coerceAtLeast(0f)

        val path = Path().apply { moveTo(sx, sy) }
        val dur = when {
            node.isHold -> {
                path.lineTo(sx + 1f, sy + 1f)
                val jitterH = if (node.useJitter) Random.nextLong(-100L, 101L) else 0L
                (node.holdDurationMs + jitterH).coerceAtLeast(50L)
            }
            node.isSwipe && node.endView != null && node.endParams != null -> {
                val ew = if (node.endView.width > 0) node.endView.width else r * 2
                val eh = if (node.endView.height > 0) node.endView.height else r * 2
                val ex = (node.endParams.x + ew / 2f + rx).coerceAtLeast(0f)
                val ey = (node.endParams.y + eh / 2f + ry).coerceAtLeast(0f)
                path.lineTo(ex, ey)
                val swJitter = if (node.useJitter) Random.nextLong(-20L, 21L) else 0L
                (node.swipeDurationMs + swJitter).coerceAtLeast(15L)
            }
            else -> {
                if (node.useJitter) Random.nextLong(55L, 76L) else 60L
            }
        }

        val stroke = GestureDescription.StrokeDescription(path, 0, dur)
        service.dispatchGesture(
            GestureDescription.Builder().addStroke(stroke).build(),
            null,
            null
        )
    }
}
