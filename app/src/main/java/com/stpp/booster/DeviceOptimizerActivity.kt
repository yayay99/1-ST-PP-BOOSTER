package com.stpp.booster

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/** Shows safe device status and shortcuts to Android's own battery settings. */
class DeviceOptimizerActivity : Activity() {
    private val cyan = 0xFF55BFFF.toInt()
    private val muted = 0xFF9AAFC8.toInt()
    private lateinit var info: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 9, 18)
        window.navigationBarColor = Color.rgb(5, 9, 18)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(20))
            setBackgroundColor(Color.rgb(5, 9, 18))
        }
        root.addView(label("DEVICE OPTIMIZER", 24f, Color.WHITE, true))
        root.addView(label("SAFE DEVICE STATUS", 10f, cyan, true))
        root.addView(label("Pantau kondisi dasar perangkat dan buka pengaturan sistem. 1-ST PP tidak mematikan proses paksa atau menghapus data aplikasi lain.", 12f, muted).apply { setPadding(0, dp(10), 0, dp(14)) })
        info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable().apply {
                setColor(0xFF13243B.toInt())
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), 0xFF29415F.toInt())
            }
        }
        root.addView(info)
        root.addView(action("OPEN BATTERY SETTINGS") {
            startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
        }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(14) })
        root.addView(action("OPEN APP SETTINGS") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(android.net.Uri.parse("package:$packageName")))
        }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(8) })
        root.addView(label("Tips: turunkan kecerahan, tutup unduhan yang tidak diperlukan, dan gunakan mode performa bawaan perangkat bila tersedia.", 11f, muted).apply { setPadding(0, dp(14), 0, 0) })
        setContentView(root)
        refreshInfo()
    }

    override fun onResume() {
        super.onResume()
        if (::info.isInitialized) refreshInfo()
    }

    private fun refreshInfo() {
        info.removeAllViews()
        val battery = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) (level * 100 / scale).toString() + "%" else "Unavailable"
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val memory = ActivityManager.MemoryInfo()
        (getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
        val availableRam = memory.availMem / (1024L * 1024L)
        val totalRam = memory.totalMem / (1024L * 1024L)
        val storage = StatFs(filesDir.absolutePath)
        val freeStorageMb = storage.availableBytes / (1024L * 1024L)
        val totalStorageMb = storage.totalBytes / (1024L * 1024L)
        listOf(
            "BATTERY" to percent,
            "CHARGING" to if (charging) "Yes" else "No",
            "AVAILABLE RAM" to "$availableRam MB",
            "TOTAL RAM" to "$totalRam MB",
            "FREE STORAGE" to "$freeStorageMb MB",
            "TOTAL STORAGE" to "$totalStorageMb MB",
            "ANDROID" to "Android ${Build.VERSION.RELEASE}"
        ).forEach { (name, value) ->
            info.addView(label(name, 10f, cyan, true))
            info.addView(label(value, 16f, Color.WHITE, true).apply { setPadding(0, dp(3), 0, dp(11)) })
        }
    }

    private fun action(title: String, click: () -> Unit) = TextView(this).apply {
        text = title
        gravity = Gravity.CENTER
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply {
            setColor(0xFF087BFF.toInt())
            cornerRadius = dp(12).toFloat()
        }
        setOnClickListener { click() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
