package tw.soulknight.aibot

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log

object BotEngine {
    private const val TAG = "SoulKnightBotEngine"

    enum class BotState {
        IDLE,
        RUNNING,
        RECOVERY
    }

    data class FrameMetrics(
        val avgLuma: Float,
        val topBarLuma: Float,
        val centerLuma: Float,
        val deltaLuma: Float
    )

    @Volatile
    var currentState: BotState = BotState.IDLE
        private set

    @Volatile
    var lastMetrics: FrameMetrics? = null
        private set

    private var lastSampleTimeMs: Long = 0L
    private var prevLuma: Float = -1f
    private var unchangedSinceMs: Long = 0L
    private var cycleStep: Int = 0

    fun setEnabled(enabled: Boolean) {
        GameAccessibilityService.automationEnabled = enabled
        currentState = if (enabled) BotState.RUNNING else BotState.IDLE
        if (!enabled) {
            unchangedSinceMs = 0L
            cycleStep = 0
        }
        Log.d(TAG, "Bot enabled=$enabled, state=$currentState")
    }

    fun onFrameSample(bitmap: Bitmap) {
        val now = System.currentTimeMillis()
        // 控制在約 3.3 FPS（每 300ms 取樣一次），兼顧反應速度與手機負載
        if (now - lastSampleTimeMs < 300L) return
        lastSampleTimeMs = now

        val avgLuma = sampleRegionLuma(bitmap, 0f, 1f, 0f, 1f)
        val topBarLuma = sampleRegionLuma(bitmap, 0f, 1f, 0f, 0.18f)
        val centerLuma = sampleRegionLuma(bitmap, 0.25f, 0.75f, 0.25f, 0.75f)
        val deltaLuma = if (prevLuma >= 0f) kotlin.math.abs(avgLuma - prevLuma) else 0f
        prevLuma = avgLuma

        val metrics = FrameMetrics(avgLuma, topBarLuma, centerLuma, deltaLuma)
        lastMetrics = metrics

        if (!GameAccessibilityService.automationEnabled) {
            currentState = BotState.IDLE
            return
        }

        // 畫面變化很小，累計靜止時間；超過 5 秒視為卡住或停留在靜態選單／結算畫面
        if (deltaLuma < 1.5f) {
            if (unchangedSinceMs == 0L) {
                unchangedSinceMs = now
            } else if (now - unchangedSinceMs > 5000L) {
                currentState = BotState.RECOVERY
            }
        } else {
            unchangedSinceMs = 0L
            currentState = BotState.RUNNING
        }

        val service = GameAccessibilityService.instance ?: return

        when (currentState) {
            BotState.IDLE -> Unit
            BotState.RUNNING -> {
                // 循環示範：先做安全節流下的基礎操作，之後替換為《元氣騎士》搖桿／攻擊／互動座標
                cycleStep = (cycleStep + 1) % 8
                when (cycleStep) {
                    2 -> service.tapNormalized(0.5f, 0.78f, durationMs = 55L)
                    5 -> service.moveJoystick(
                        centerX = service.resources.displayMetrics.widthPixels * 0.18f,
                        centerY = service.resources.displayMetrics.heightPixels * 0.78f,
                        radiusPx = service.resources.displayMetrics.density * 48f,
                        angleRad = 0.0,
                        holdMs = 240L
                    )
                }
            }
            BotState.RECOVERY -> {
                // 卡住或靜態畫面時嘗試點擊中下方常見確認／繼續／重開區域並重設計時
                service.tapNormalized(0.5f, 0.75f, durationMs = 70L)
                unchangedSinceMs = now
                currentState = BotState.RUNNING
            }
        }
    }

    private fun sampleRegionLuma(
        bitmap: Bitmap,
        leftRatio: Float,
        rightRatio: Float,
        topRatio: Float,
        bottomRatio: Float
    ): Float {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return 0f

        val startX = (w * leftRatio).toInt().coerceIn(0, w - 1)
        val endX = (w * rightRatio).toInt().coerceIn(startX + 1, w)
        val startY = (h * topRatio).toInt().coerceIn(0, h - 1)
        val endY = (h * bottomRatio).toInt().coerceIn(startY + 1, h)

        val stepX = ((endX - startX) / 16).coerceAtLeast(1)
        val stepY = ((endY - startY) / 16).coerceAtLeast(1)

        var sum = 0.0
        var count = 0
        var y = startY
        while (y < endY) {
            var x = startX
            while (x < endX) {
                val px = bitmap.getPixel(x, y)
                val luma = 0.299 * Color.red(px) + 0.587 * Color.green(px) + 0.114 * Color.blue(px)
                sum += luma
                count++
                x += stepX
            }
            y += stepY
        }
        return if (count > 0) (sum / count).toFloat() else 0f
    }
}
