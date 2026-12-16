package com.user.silveroverlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import org.json.JSONObject
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private lateinit var textView: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var running = true

    private val updater = object : Runnable {
        override fun run() {
            if (!running) return
            thread {
                try {
                    val url = "https://moex.com"
                    val json = JSONObject(URL(url).readText())
                    val data = json.getJSONObject("marketdata").getJSONArray("data")
                    if (data.length() > 0 && !data.getJSONArray(0).isNull(0)) {
                        val price = data.getJSONArray(0).getDouble(0)
                        handler.post {
                            textView.text = String.format(Locale.US, "%.2f", price)
                        }
                    }
                } catch (_: Exception) {}
            }
            handler.postDelayed(this, 5000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val channelId = "silver_overlay_channel"
        val channel = NotificationChannel(channelId, "Котировки серебра", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("Серебро S1H7 онлайн")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        startForeground(1, notification)

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        textView = TextView(this).apply {
            text = "..."
            setTextColor(Color.parseColor("#00E676"))
            setBackgroundColor(Color.parseColor("#DD121212"))
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(24, 12, 24, 12)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 120
        }

        textView.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager.updateViewLayout(textView, params)
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(textView, params)
        handler.post(updater)
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(updater)
        if (::textView.isInitialized) windowManager.removeView(textView)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
