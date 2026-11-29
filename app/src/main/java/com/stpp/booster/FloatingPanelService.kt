package com.stpp.booster

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class FloatingPanelService : Service() {
    private lateinit var wm: WindowManager
    private var panel: View? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showPanel()
    }

    private fun showPanel() {
        if (panel != null) return
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xF0121D30.toInt()); cornerRadius = dp(18).toFloat()
                setStroke(dp(1), 0xFF0070FF.toInt())
            }
        }
        val header = TextView(this).apply {
            text = "1-ST PP   ⋮   DRAG"
            textSize = 14f; setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), dp(4), dp(4), dp(12))
        }
        container.addView(header)
        listOf("MAGIC TOUCH / MAPPING", "SENSITIVITY", "FPS MONITOR", "HP OPTIMIZER", "CROSSHAIR", "FLOATING APPS").forEach { label ->
            val item = TextView(this).apply {
                text = label; textSize = 12f; setTextColor(Color.WHITE)
                setPadding(dp(10), dp(12), dp(10), dp(12))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFF1B2B45.toInt()); cornerRadius = dp(10).toFloat()
                }
            }
            val lp = LinearLayout.LayoutParams(dp(220), dp(44))
            lp.bottomMargin = dp(7)
            container.addView(item, lp)
            item.setOnClickListener {
                item.alpha = 0.65f
                item.postDelayed({ item.alpha = 1f }, 140)
            }
        }
        val close = TextView(this).apply {
            text = "CLOSE PANEL"; gravity = Gravity.CENTER
            textSize = 11f; setTextColor(0xFF7CCBFF.toInt())
            setPadding(0, dp(8), 0, dp(4))
            setOnClickListener { stopSelf() }
        }
        container.addView(close)
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                   else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            dp(244), WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(12); y = dp(110) }

        var startX = 0; var startY = 0; var touchX = 0f; var touchY = 0f
        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x; startY = params.y
                    touchX = event.rawX; touchY = event.rawY; true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()
                    wm.updateViewLayout(container, params); true
                }
                else -> false
            }
        }
        panel = container
        wm.addView(container, params)
    }

    override fun onDestroy() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
