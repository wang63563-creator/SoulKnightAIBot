package tw.soulknight.aibot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import kotlin.math.cos
import kotlin.math.sin

class GameAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "SoulKnightGesture"

        @Volatile
        var instance: GameAccessibilityService? = null
            private set

        @Volatile
        var automationEnabled: Boolean = false
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastActionTimeMs: Long = 0L
    private val minActionIntervalMs: Long = 180L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Log.d(TAG, "GameAccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 目前先由狀態機／辨識模組主動呼叫手勢方法，不依賴事件觸發
    }

    override fun onInterrupt() {
        automationEnabled = false
        Log.d(TAG, "GameAccessibilityService interrupted")
    }

    override fun onDestroy() {
        automationEnabled = false
        if (instance === this) {
            instance = null
        }
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    /**
     * 以像素座標執行單次點擊（受 automationEnabled 與 minActionIntervalMs 限制）
     */
    fun tapAt(x: Float, y: Float, durationMs: Long = 60L): Boolean {
        if (!automationEnabled) return false
        val now = System.currentTimeMillis()
        if (now - lastActionTimeMs < minActionIntervalMs) return false

        val path = Path().apply {
            moveTo(x, y)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceAtLeast(20L))
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        lastActionTimeMs = now
        return dispatchGesture(gesture, null, null)
    }

    /**
     * 以螢幕比例 (0f..1f) 執行單次點擊，方便跨解析度調整
     */
    fun tapNormalized(nx: Float, ny: Float, durationMs: Long = 60L): Boolean {
        val dm = resources.displayMetrics
        val x = dm.widthPixels * nx.coerceIn(0f, 1f)
        val y = dm.heightPixels * ny.coerceIn(0f, 1f)
        return tapAt(x, y, durationMs)
    }

    /**
     * 模擬搖桿往指定角度（弧度，0 為右、PI/2 為下）推動並維持 holdMs
     */
    fun moveJoystick(
        centerX: Float,
        centerY: Float,
        radiusPx: Float,
        angleRad: Double,
        holdMs: Long = 220L
    ): Boolean {
        if (!automationEnabled) return false
        val now = System.currentTimeMillis()
        if (now - lastActionTimeMs < minActionIntervalMs) return false

        val targetX = centerX + (radiusPx * cos(angleRad)).toFloat()
        val targetY = centerY + (radiusPx * sin(angleRad)).toFloat()

        val path = Path().apply {
            moveTo(centerX, centerY)
            lineTo(targetX, targetY)
        }
        val stroke = GestureDescription.StrokeDescription(
            path,
            0L,
            holdMs.coerceAtLeast(50L)
        )
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        lastActionTimeMs = now
        return dispatchGesture(gesture, null, null)
    }
}
