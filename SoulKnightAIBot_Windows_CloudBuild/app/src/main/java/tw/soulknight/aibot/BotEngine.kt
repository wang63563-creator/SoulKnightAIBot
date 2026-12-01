package tw.soulknight.aibot

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import kotlin.math.PI
import kotlin.math.abs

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
    private var moveAngleIndex: Int = 0

    // 避開一直往右撞牆：優先往左、左下、左上、下移動嘗試走位
    private val candidateAngles = doubleArrayOf(
        PI,           // 左
        PI * 0.75,    // 左下
        -PI * 0.75,   // 左上
        PI * 0.5      // 下
    )

    fun setEnabled(enabled: Boolean) {
        GameAccessibilityService.automationEnabled = enabled
        currentState = if (enabled) BotState.RUNNING else BotState.IDLE
        if (!enabled) {
            unchangedSinceMs = 0L
            cycleStep = 0
            moveAngleIndex = 0
        }
        Log.d(TAG, "Bot enabled=$enabled, state=$currentState")
    }

    fun onFrameSample(bitmap: Bitmap) {
        val now = System.currentTimeMillis()
        if (now - lastSampleTimeMs < 350L) return
        lastSampleTimeMs = now

        val avgLuma = sampleRegionLuma(bitmap, 0f, 1f, 0f, 1f)
        val topBarLuma = sampleRegionLuma(bitmap, 0f, 1f, 0f, 0.18f)
        val centerLuma = sampleRegionLuma(bitmap, 0.25f, 0.75f, 0.25f, 0.75f)
        val deltaLuma = if (prevLuma >= 0f) abs(avgLuma - prevLuma) else 0f
        prevLuma = avgLuma

        lastMetrics = FrameMetrics(avgLuma, topBarLuma, centerLuma, deltaLuma)

        if (!GameAccessibilityService.automationEnabled) {
            currentState = BotState.IDLE
            return
        }

        // 畫面變化很小超過 2.5 秒，可能撞牆或卡住，切到 RECOVERY 換方向
        if (deltaLuma < 1.2f) {
            if (unchangedSinceMs == 0L) {
                unchangedSinceMs = now
            } else if (now - unchangedSinceMs > 2500L) {
                currentState = BotState.RECOVERY
            }
        } else {
            unchangedSinceMs = 0L
            currentState = BotState.RUNNING
        }

        val service = GameAccessibilityService.instance ?: return
        val dm = service.resources.displayMetrics
        val screenW = dm.widthPixels.toFloat()
        val screenH = dm.heightPixels.toFloat()

        // 橫向畫面左下角移動搖桿中心與右下角攻擊鍵位置
        val joyCenterX = screenW * 0.16f
        val joyCenterY = screenH * 0.76f
        val joyRadius = dm.density * 46f

        when (currentState) {
            BotState.IDLE -> Unit
            BotState.RUNNING -> {
                cycleStep = (cycleStep + 1) % 6
                when (cycleStep) {
                    1, 2 -> {
                        val angle = candidateAngles[moveAngleIndex % candidateAngles.size]
                        service.moveJoystick(
                            centerX = joyCenterX,
                            centerY = joyCenterY,
                            radiusPx = joyRadius,
                            angleRad = angle,
                            holdMs = 260L
                        )
                    }
                    4 -> {
                        // 輕點右下角攻擊鍵測試
                        service.tapAt(screenW * 0.78f, screenH * 0.78f, durationMs = 55L)
                    }
                }
            }
            BotState.RECOVERY -> {
                moveAngleIndex = (moveAngleIndex + 1) % candidateAngles.size
                val nextAngle = candidateAngles[moveAngleIndex]
                service.moveJoystick(
                    centerX = joyCenterX,
                    centerY = joyCenterY,
                    radiusPx = joyRadius,
                    angleRad = nextAngle,
                    holdMs = 300L
                )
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
