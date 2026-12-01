package tw.soulknight.aibot

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.Log

class CaptureService : Service() {
    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val CHANNEL_ID = "screen_capture"
        private const val NOTIFICATION_ID = 16
        private const val TAG = "SoulKnightCapture"
    }

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null
    private var frameCount = 0L

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            Log.d(TAG, "MediaProjection stopped")
            BotEngine.setEnabled(false)
            releaseCaptureResources()
            stopSelf()
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AI 畫面辨識",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Soul Knight AI BOT")
            .setContentText("螢幕擷取服務運作中")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        @Suppress("DEPRECATION")
        val data = intent?.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)

        if (resultCode == Activity.RESULT_OK && data != null) {
            startCapture(resultCode, data)
        } else {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, data: Intent) {
        releaseCaptureResources()

        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val mp = manager.getMediaProjection(resultCode, data) ?: run {
            stopSelf()
            return
        }
        projection = mp

        val metrics = resources.displayMetrics
        val safeWidth = metrics.widthPixels.coerceAtLeast(1)
        val safeHeight = metrics.heightPixels.coerceAtLeast(1)
        val targetWidth = 540
        val targetHeight = (safeHeight * (targetWidth.toFloat() / safeWidth))
            .toInt()
            .coerceAtLeast(1)

        val thread = HandlerThread("CaptureFrameThread").apply { start() }
        captureThread = thread
        val handler = Handler(thread.looper)
        captureHandler = handler

        mp.registerCallback(projectionCallback, handler)

        val reader = ImageReader.newInstance(
            targetWidth,
            targetHeight,
            PixelFormat.RGBA_8888,
            2
        )
        imageReader = reader

        reader.setOnImageAvailableListener({ ir ->
            val image = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
            var bitmap: Bitmap? = null
            try {
                frameCount++
                val plane = image.planes.firstOrNull() ?: return@setOnImageAvailableListener
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * image.width

                val rawBitmap = Bitmap.createBitmap(
                    image.width + rowPadding / pixelStride,
                    image.height,
                    Bitmap.Config.ARGB_8888
                )
                buffer.rewind()
                rawBitmap.copyPixelsFromBuffer(buffer)

                bitmap = if (rowPadding == 0) {
                    rawBitmap
                } else {
                    Bitmap.createBitmap(rawBitmap, 0, 0, image.width, image.height).also {
                        rawBitmap.recycle()
                    }
                }

                if (frameCount % 30L == 1L) {
                    Log.d(TAG, "Captured frame #$frameCount (${bitmap.width}x${bitmap.height})")
                }

                BotEngine.onFrameSample(bitmap)
            } catch (e: Exception) {
                Log.e(TAG, "Frame conversion failed", e)
            } finally {
                bitmap?.recycle()
                image.close()
            }
        }, handler)

        virtualDisplay = mp.createVirtualDisplay(
            "SoulKnightVirtualDisplay",
            targetWidth,
            targetHeight,
            metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            handler
        )
    }

    private fun releaseCaptureResources() {
        virtualDisplay?.release()
        virtualDisplay = null

        imageReader?.setOnImageAvailableListener(null, null)
        imageReader?.close()
        imageReader = null

        captureThread?.quitSafely()
        captureThread = null
        captureHandler = null

        projection?.unregisterCallback(projectionCallback)
        projection?.stop()
        projection = null
    }

    override fun onDestroy() {
        BotEngine.setEnabled(false)
        releaseCaptureResources()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
