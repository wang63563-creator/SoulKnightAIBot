package tw.soulknight.aibot

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

class MainActivity : Activity() {
    private val requestCapture = 4101
    private lateinit var statusText: TextView
    private lateinit var toggleBotButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        statusText = TextView(this).apply {
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(20, 8, 20, 12)
        }

        val title = TextView(this).apply {
            text = "SOUL KNIGHT AI BOT\nAndroid 獨立運作原型 0.2.0"
            textSize = 22f
            gravity = Gravity.CENTER
            setPadding(20, 24, 20, 16)
        }

        val info = TextView(this).apply {
            text = "目前進度：畫面擷取、狀態機雛形與手勢控制已接通\n請先允許螢幕分享並開啟輔助使用權限，再切換自動操作。"
            textSize = 15f
            setPadding(20, 12, 20, 20)
        }

        val capture = Button(this).apply {
            text = "1. 啟動畫面擷取（需允許螢幕分享）"
            setOnClickListener {
                val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                @Suppress("DEPRECATION")
                startActivityForResult(manager.createScreenCaptureIntent(), requestCapture)
            }
        }

        val accessibility = Button(this).apply {
            text = "2. 開啟 Android 輔助使用設定"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        toggleBotButton = Button(this).apply {
            text = "開始自動操作"
            setOnClickListener {
                val nextEnabled = !GameAccessibilityService.automationEnabled
                BotEngine.setEnabled(nextEnabled)
                refreshStatusUi()
            }
        }

        val stopServiceButton = Button(this).apply {
            text = "停止擷取服務並關閉自動操作"
            setOnClickListener {
                BotEngine.setEnabled(false)
                stopService(Intent(this@MainActivity, CaptureService::class.java))
                refreshStatusUi("狀態：已停止擷取服務並關閉自動操作")
            }
        }

        val layout = LinearLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(18, 18, 18, 18)
            addView(title)
            addView(info)
            addView(statusText)
            addView(capture)
            addView(accessibility)
            addView(toggleBotButton)
            addView(stopServiceButton)
        }

        ViewCompat.setOnApplyWindowInsetsListener(layout) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars()
            )
            view.updatePadding(
                left = 18 + bars.left,
                top = 18 + bars.top,
                right = 18 + bars.right,
                bottom = 18 + bars.bottom
            )
            insets
        }

        setContentView(layout)
        refreshStatusUi()
    }

    override fun onResume() {
        super.onResume()
        if (::statusText.isInitialized) {
            refreshStatusUi()
        }
    }

    private fun refreshStatusUi(customMessage: String? = null) {
        val accConnected = GameAccessibilityService.instance != null
        val autoOn = GameAccessibilityService.automationEnabled
        val state = BotEngine.currentState
        toggleBotButton.text = if (autoOn) {
            "停止自動操作（目前：執行中）"
        } else {
            "開始自動操作（目前：已停止）"
        }
        statusText.text = customMessage
            ?: "輔助服務：${if (accConnected) "已連線" else "未連線"}｜自動操作：${if (autoOn) "開啟" else "關閉"}｜狀態：$state"
    }

    @Deprecated("Deprecated by Android; kept for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestCapture && resultCode == RESULT_OK && data != null) {
            val serviceIntent = Intent(this, CaptureService::class.java).apply {
                putExtra(CaptureService.EXTRA_RESULT_CODE, resultCode)
                putExtra(CaptureService.EXTRA_RESULT_DATA, data)
            }
            startForegroundService(serviceIntent)
            refreshStatusUi("狀態：已啟動螢幕擷取服務")
        }
    }
}
