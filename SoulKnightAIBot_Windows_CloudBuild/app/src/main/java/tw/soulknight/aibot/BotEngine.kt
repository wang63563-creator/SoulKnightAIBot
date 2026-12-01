package tw.soulknight.aibot

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log

object BotEngine {
    private const val TAG = "SoulKnightBotEngine"

    enum class BotState {
        IDLE,
        ACTIVE,
        RECOVERY
    }

    @Volatile
    var currentState: BotState = BotState.IDLE
        private set

    private var lastSampleTimeMs: Long = 0L
    private var lastLuma: Float = -1f
    private var unchangedSinceMs: Long = 0L
    private var stepCounter: Long = 0L

    fun setEnabled(enabled: Boolean) {
        GameAccessibilityService.automationEnabled = enabled
        currentState = if (enabled) BotState.ACTIVE else BotState.IDLE
        if (!enabled) {
            unchangedSinceMs = 0L
        }
        Log.d(TAG, "Bot enabled=$enabled, state=$currentState")
    }

    /**
     * 由 CaptureService 定期呼叫（例如每 250~500ms 一次），分析縮放後的畫面並驅動狀態機
     */
    fun onFrameSample(bitmap: Bitmap) {
        val now = System.currentTimeMillis()
        if (now - lastSampleTimeMs < 300L) return
        lastSampleTimeMs = now

        val avgLuma = computeAverageLuma(bitmap)
        val deltaLuma = if (lastLuma >= 0f) kotlin.math.abs(avgLuma - lastLuma) else 0f
        lastLuma = avgLuma

        if (!GameAccessibilityService.automationEnabled) {
            currentState = BotState.IDLE
            return
        }

        if (deltaLuma < 1.2f) {
            if (unchangedSinceMs == 0L) {
                unchangedSinceMs = now
            } else if (now - unchangedSinceMs > 6000L) {
                currentState = BotState.RECOVERY
            }
        } else {
            unchangedSinceMs = 0L
            currentState = BotState.ACTIVE
        }

        stepCounter++
        val service = GameAccessibilityService.instance ?: return

        when (currentState) {
            BotState.IDLE -> Unit
            BotState.ACTIVE -> {
                // 範例：先做安全節流下的週期性測試動作（實際掛機時替換為遊戲座標與狀態決策）
                if (stepCounter % 6L == 0L) {
                    service.tapNormalized(0.5f, 0.8f, durationMs = 50L)
                }
            }
            BotState.RECOVERY -> {
                // 畫面長時間幾乎沒變化時的防呆嘗試（例如輕觸畫面或等待）
                service.tapNormalized(0.5f, 0.5f, durationMs = 60L)
                unchangedSinceMs = now
                currentState = BotState.ACTIVE
            }
        }
    }

    private fun computeAverageLuma(bitmap: Bitmap): Float {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return 0f

        var sum = 0.0
        var count = 0
        val stepX = (w / 24).coerceAtLeast(1)
        val stepY = (h / 24).coerceAtLeast(1)

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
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
