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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val statusText = TextView(this).apply {
            text = "狀態：尚未啟動擷取"
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(20, 8, 20, 12)
        }

        val title = TextView(this).apply {
            text = "SOUL KNIGHT AI BOT\nAndroid 獨立運作原型 0.1.0"
            textSize = 22f
            gravity = Gravity.CENTER
            setPadding(20, 24, 20, 16)
        }

        val info = TextView(this).apply {
            text = "目前版本：畫面擷取與輔助操作骨架\nAI 辨識、遊戲策略與自動流程尚未接入。"
            textSize = 16f
            setPadding(20, 12, 20, 20)
        }

        val capture = Button(this).apply {
            text = "啟動畫面辨識（需允許螢幕分享）"
            setOnClickListener {
                val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                @Suppress("DEPRECATION")
                startActivityForResult(manager.createScreenCaptureIntent(), requestCapture)
            }
        }

        val accessibility = Button(this).apply {
            text = "開啟 Android 輔助使用設定"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val stopServiceButton = Button(this).apply {
            text = "停止擷取服務"
            setOnClickListener {
                stopService(Intent(this@MainActivity, CaptureService::class.java))
                statusText.text = "狀態：已停止擷取服務"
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
            addView(stopServiceButton)
        }

        ViewCompat.setOnApplyWindowInsetsListener(layout) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
            view.updatePadding(
                left = 18 + bars.left,
                top = 18 + bars.top,
                right = 18 + bars.right,
                bottom = 18 + bars.bottom
            )
            insets
        }

        setContentView(layout)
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
            findViewById<TextView>(android.R.id.text1)
        }
    }
}
