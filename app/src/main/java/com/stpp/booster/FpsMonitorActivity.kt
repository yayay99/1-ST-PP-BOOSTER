package com.stpp.booster

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/** Displays device display specifications, not a game's rendered FPS counter. */
class FpsMonitorActivity : Activity() {
    private lateinit var details: LinearLayout
    private val cyan = 0xFF55BFFF.toInt()
    private val muted = 0xFF9AAFC8.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 9, 18)
        window.navigationBarColor = Color.rgb(5, 9, 18)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(20))
            setBackgroundColor(Color.rgb(5, 9, 18))
        }
        root.addView(label("FPS MONITOR", 25f, Color.WHITE, true))
        root.addView(label("DISPLAY & DEVICE INFO", 10f, cyan, true))
        root.addView(label("Informasi di bawah menunjukkan kemampuan layar/perangkat. Ini bukan pengukuran FPS game secara langsung.", 12f, muted).apply { setPadding(0, dp(10), 0, dp(16)) })
        details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable().apply {
                setColor(0xFF13243B.toInt())
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), 0xFF29415F.toInt())
            }
        }
        root.addView(details)
        val refresh = TextView(this).apply {
            text = "REFRESH INFO"
            gravity = Gravity.CENTER
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(0xFF087BFF.toInt())
                cornerRadius = dp(12).toFloat()
            }
            setOnClickListener { renderInfo() }
        }
        val lp = LinearLayout.LayoutParams(-1, dp(48))
        lp.topMargin = dp(14)
        root.addView(refresh, lp)
        root.addView(label("Untuk melihat FPS aktual, gunakan penghitung FPS bawaan game atau fitur sistem yang tersedia di perangkat.", 11f, muted).apply { setPadding(0, dp(14), 0, 0) })
        setContentView(root)
        renderInfo()
    }

    private fun renderInfo() {
        details.removeAllViews()
        val refreshRate = try { readRefreshRate() } catch (_: Exception) { 0f }
        val metrics = resources.displayMetrics
        val supportedModes = try {
            if (Build.VERSION.SDK_INT >= 23) {
                display?.supportedModes
                    ?.map { it.refreshRate }
                    ?.distinct()
                    ?.sorted()
                    ?.joinToString(" / ") { "%.0f Hz".format(it) }
                    ?: "Unavailable"
            } else "Not exposed by this Android version"
        } catch (_: Exception) { "Unavailable" }
        val rows = listOf(
            "DISPLAY REFRESH RATE" to if (refreshRate > 0f) "%.1f Hz".format(refreshRate) else "Unavailable",
            "SUPPORTED SCREEN MODES" to supportedModes,
            "SCREEN RESOLUTION" to "${metrics.widthPixels} × ${metrics.heightPixels}",
            "ANDROID VERSION" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            "DEVICE" to "${Build.MANUFACTURER} ${Build.MODEL}"
        )
        rows.forEach { (name, value) ->
            details.addView(label(name, 10f, cyan, true))
            details.addView(label(value, 16f, Color.WHITE, true).apply { setPadding(0, dp(3), 0, dp(12)) })
        }
        details.addView(label("Refresh rate layar bukan FPS game. Game dapat berjalan pada FPS lebih rendah sesuai dukungan game dan perangkat.", 11f, muted))
    }

    @Suppress("DEPRECATION")
    private fun readRefreshRate(): Float = if (Build.VERSION.SDK_INT >= 30) display?.refreshRate ?: 0f else windowManager.defaultDisplay.refreshRate

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
