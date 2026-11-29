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
import android.widget.Toast

class FloatingPanelService : Service() {
    private lateinit var wm: WindowManager
    private var panel: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var collapsed = false
    private val rows = mutableListOf<View>()

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showPanel()
    }

    private fun showPanel() {
        if (panel != null) return
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xF0101B2D.toInt())
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), 0xFF087BFF.toInt())
            }
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "1-ST PP"
            textSize = 15f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(3), dp(5), 0, dp(12))
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f)
        }
        val fold = TextView(this).apply {
            text = "−"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(0xFF55BFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
            setOnClickListener { toggleCollapsed() }
        }
        header.addView(title)
        header.addView(fold)
        root.addView(header)

        val toolItems = listOf(
            "MAGIC TOUCH & MAPPING" to "Touch overlay and mapping controls are being developed. Availability depends on Android permissions and game compatibility.",
            "SENSITIVITY" to "Sensitivity helper presets are planned. Android apps cannot directly change a game's private sensitivity setting.",
            "FPS MONITOR" to "FPS and refresh information will be shown where Android exposes measurable data. This does not unlock unsupported FPS.",
            "HP OPTIMIZER" to "Device status and battery tools are planned. Android does not let this app clear another app's private cache.",
            "CROSSHAIR" to "Custom crosshair overlay is planned and will require the display-over-other-apps permission.",
            "FLOATING APPS" to "This opens the app-launcher workflow. Full floating windows depend on the selected app and Android multi-window support."
        )
        toolItems.forEach { (label, message) ->
            val item = TextView(this).apply {
                text = label
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(11), 0, dp(8), 0)
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFF1A2B45.toInt())
                    cornerRadius = dp(10).toFloat()
                }
                setOnClickListener {
                    if (label == "MAGIC TOUCH & MAPPING") {
                        val intent = Intent(this@FloatingPanelService, MappingEditorActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                    } else {
                        Toast.makeText(this@FloatingPanelService, message, Toast.LENGTH_LONG).show()
                    }
                }
            }
            val lp = LinearLayout.LayoutParams(dp(224), dp(43))
            lp.bottomMargin = dp(7)
            root.addView(item, lp)
            rows.add(item)
        }

        val close = TextView(this).apply {
            text = "CLOSE PANEL"
            gravity = Gravity.CENTER
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF70C9FF.toInt())
            setPadding(0, dp(8), 0, dp(4))
            setOnClickListener { stopSelf() }
        }
        root.addView(close)

        val windowType = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

        val layoutParams = WindowManager.LayoutParams(
            dp(248), WindowManager.LayoutParams.WRAP_CONTENT, windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(110)
        }

        var downX = 0f
        var downY = 0f
        var originX = 0
        var originY = 0
        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    originX = layoutParams.x; originY = layoutParams.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    layoutParams.x = originX + (event.rawX - downX).toInt()
                    layoutParams.y = originY + (event.rawY - downY).toInt()
                    try { wm.updateViewLayout(root, layoutParams) } catch (_: Exception) {}
                    true
                }
                else -> false
            }
        }
        panel = root
        params = layoutParams
        wm.addView(root, layoutParams)
    }

    private fun toggleCollapsed() {
        collapsed = !collapsed
        rows.forEach { it.visibility = if (collapsed) View.GONE else View.VISIBLE }
        panel?.let { view ->
            val header = view.getChildAt(0) as? LinearLayout
            val fold = header?.getChildAt(1) as? TextView
            fold?.text = if (collapsed) "+" else "−"
            val close = view.getChildAt(view.childCount - 1)
            close.visibility = if (collapsed) View.GONE else View.VISIBLE
            try { params?.let { wm.updateViewLayout(view, it) } } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null
        params = null
        rows.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
