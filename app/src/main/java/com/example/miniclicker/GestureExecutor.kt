package com.example.miniclicker
import android.accessibilityservice.*
import android.graphics.Path
import kotlin.random.Random
object GestureExecutor {
    fun perform(service: AccessibilityService, node: ActionNode) {
        val sLoc = IntArray(2); node.startView.getLocationOnScreen(sLoc)
        val rx = Random.nextInt(-4, 5).toFloat(); val ry = Random.nextInt(-4, 5).toFloat()
        val path = Path().apply { moveTo(sLoc[0] + node.startView.width / 2f + rx, sLoc[1] + node.startView.height / 2f + ry) }
        val dur = if (node.isSwipe && node.endView != null) {
            val eLoc = IntArray(2); node.endView.getLocationOnScreen(eLoc)
            path.lineTo(eLoc[0] + node.endView.width / 2f + rx, eLoc[1] + node.endView.height / 2f + ry)
            (node.swipeDurationMs + Random.nextLong(-20L, 21L)).coerceAtLeast(10L)
        } else Random.nextLong(25L, 56L)
        service.dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, dur)).build(), null, null)
    }
}
