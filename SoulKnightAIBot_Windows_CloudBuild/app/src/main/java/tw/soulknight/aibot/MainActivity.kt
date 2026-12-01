package tw.soulknight.aibot

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity

class MainActivity : Activity() {
    private val requestCapture = 4101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = TextView(this).apply {
            text = "SOUL KNIGHT AI BOT\\nAndroid 獨立運作原型 0.1.0"
            textSize = 22f
            gravity = Gravity.CENTER
            setPadding(20, 28, 20, 28)
        }
        val info = TextView(this).apply {
            text = "目前版本：畫面擷取與輔助操作骨架\\nAI 辨識、遊戲策略與自動流程尚未接入。"
            textSize = 16f
            setPadding(20, 16, 20, 16)
        }
        val capture = Button(this).apply {
            text = "啟動畫面辨識（需允許螢幕分享）"
            setOnClickListener {
                val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                startActivityForResult(manager.createScreenCaptureIntent(), requestCapture)
            }
        }
        val accessibility = Button(this).apply {
            text = "開啟 Android 輔助使用設定"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(18, 18, 18, 18)
            addView(title); addView(info); addView(capture); addView(accessibility)
        }
        setContentView(layout)
    }

    @Deprecated("Deprecated by Android; kept for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestCapture && resultCode == RESULT_OK && data != null) {
            val serviceIntent = Intent(this, CaptureService::class.java).apply {
                putExtra(CaptureService.EXTRA_RESULT_CODE, resultCode)
                putExtra(CaptureService.EXTRA_RESULT_DATA, data)
            }
            startForegroundService(serviceIntent)
        }
    }
}
