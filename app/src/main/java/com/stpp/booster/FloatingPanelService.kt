package com.stpp.booster

import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.ServiceInfo
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.HorizontalScrollView
import android.widget.TextView
import android.widget.Toast

class FloatingPanelService : Service() {
    private lateinit var wm: WindowManager
    private var panel: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var collapsed = false
    private val rows = mutableListOf<View>()
    private var panelTransparencyIndex = 0
    private val panelAlphaValues = intArrayOf(255, 220, 185)
    private var crosshairView: View? = null
    private var crosshairEnabled = false
    private var crosshairButton: TextView? = null
    private var crosshairStyleButton: TextView? = null
    private var crosshairColorIndex = 0
    private var crosshairSizeIndex = 1
    private var crosshairThicknessIndex = 1
    private var crosshairParams: WindowManager.LayoutParams? = null
    private val crosshairSizes = intArrayOf(36, 44, 56)
    private val crosshairThicknesses = intArrayOf(1, 2, 3)
    private val crosshairColors = intArrayOf(0xFF55FF9A.toInt(), 0xFF55BFFF.toInt(), 0xFFFF6464.toInt(), 0xFFFFD166.toInt())
    private var refreshOverlay: TextView? = null
    private var refreshOverlayButton: TextView? = null
    private val overlayHandler = Handler(Looper.getMainLooper())
    private var gameMonitorStartedAt = 0L
    private var hasSeenGame = false
    private val gameMonitor = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            val foreground = currentForegroundPackage()
            val selected = getSharedPreferences("stpp_games", MODE_PRIVATE)
                .getStringSet("selected_packages", emptySet()) ?: emptySet()
            val isGame = foreground != null && (foreground in selected || foreground == "com.mojang.minecraftpe")
            if (isGame) {
                hasSeenGame = true
                gameMonitorStartedAt = now
                if (panel == null) showPanel()
            } else if (foreground == packageName) {
                // Keep the monitor alive while a 1-ST PP helper screen is open.
                gameMonitorStartedAt = now
            } else if (gameMonitorStartedAt == 0L) {
                gameMonitorStartedAt = now
            } else if ((!hasSeenGame && now - gameMonitorStartedAt > 60000L) || (hasSeenGame && now - gameMonitorStartedAt > 5000L)) {
                stopSelf()
                return
            }
            overlayHandler.postDelayed(this, 1500L)
        }
    }

    private fun currentForegroundPackage(): String? {
        return try {
            val now = System.currentTimeMillis()
            val usage = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            // Read a short recent window instead of rescanning an entire day every 1.5 seconds.
            val events = usage.queryEvents(now - 120000L, now)
            val event = UsageEvents.Event()
            var latestPackage: String? = null
            var latestTime = 0L
            var latestIsForeground = false
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isForegroundEvent: Boolean
                val isBackgroundEvent: Boolean
                if (Build.VERSION.SDK_INT >= 29) {
                    isForegroundEvent = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                    isBackgroundEvent = event.eventType == UsageEvents.Event.ACTIVITY_PAUSED
                } else {
                    isForegroundEvent = event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                    isBackgroundEvent = event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
                }
                if ((isForegroundEvent || isBackgroundEvent) && event.timeStamp >= latestTime) {
                    latestTime = event.timeStamp
                    latestPackage = event.packageName
                    latestIsForeground = isForegroundEvent
                }
            }
            if (latestIsForeground) latestPackage else null
        } catch (_: Exception) { null }
    }
    private val refreshOverlayUpdater = object : Runnable {
        override fun run() {
            refreshOverlay?.text = readScreenRefreshLabel()
            if (refreshOverlay != null) overlayHandler.postDelayed(this, 2000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val saved = getSharedPreferences("stpp_crosshair", MODE_PRIVATE)
        crosshairColorIndex = saved.getInt("color", 0).coerceIn(0, crosshairColors.lastIndex)
        crosshairSizeIndex = saved.getInt("size", 1).coerceIn(0, crosshairSizes.lastIndex)
        crosshairThicknessIndex = saved.getInt("thickness", 1).coerceIn(0, crosshairThicknesses.lastIndex)
        panelTransparencyIndex = saved.getInt("panel_transparency", 0).coerceIn(0, panelAlphaValues.lastIndex)
        startPanelMonitorForeground()
        gameMonitorStartedAt = System.currentTimeMillis()
        overlayHandler.postDelayed(gameMonitor, 1500L)
    }

    private fun startPanelMonitorForeground() {
        val channelId = "stpp_game_panel"
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "Game panel monitor", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Keeps the 1-ST PP game panel available while a selected game is open."
                    setShowBadge(false)
                }
            )
        }
        val notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }.setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("1-ST PP game tools")
            .setContentText("Monitoring selected game sessions")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(41, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(41, notification)
        }
    }

    private fun showPanel() {
        if (panel != null) return
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(9), dp(7), dp(9), dp(8))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.argb(panelAlphaValues[panelTransparencyIndex], 16, 27, 45))
                cornerRadius = dp(15).toFloat()
                setStroke(dp(1), 0xFF087BFF.toInt())
            }
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "1-ST PP  •  GAME TOOLS"
            textSize = 12f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(3), dp(5), 0, dp(12))
            layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f)
        }
        val fold = TextView(this).apply {
            text = "−"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(0xFF55BFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(30))
            setOnClickListener { toggleCollapsed() }
        }
        header.addView(title)
        header.addView(fold)
        root.addView(header)

        val horizontalScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
            setPadding(0, 0, 0, 0)
        }
        val contentRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        horizontalScroll.addView(contentRow, android.widget.FrameLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        root.addView(horizontalScroll, LinearLayout.LayoutParams(dp(302), dp(54)))

        fun addSectionLabel(label: String) {
            val heading = TextView(this).apply {
                text = label
                textSize = 9f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(0xFF70C9FF.toInt())
                gravity = Gravity.CENTER_VERTICAL
                letterSpacing = 0.14f
                setPadding(dp(4), dp(8), 0, dp(5))
            }
            heading.gravity = Gravity.CENTER
            heading.textSize = 8f
            heading.maxLines = 2
            contentRow.addView(heading, LinearLayout.LayoutParams(dp(76), dp(44)))
            rows.add(heading)
        }

        addSectionLabel("GAME TOOLS")
        val toolItems = listOf(
            "MAGIC TOUCH & MAPPING" to "Open the visual mapping editor to arrange MOVE, FIRE, AIM and JUMP markers, choose marker size and opacity, and save a layout. Visual guide only; it does not inject game touches.",
            "SENSITIVITY" to "Open personal sensitivity presets.",
            "FPS / SCREEN INFO" to "View measured screen refresh rate and device display information. This is not the game FPS counter.",
            "HP OPTIMIZER" to "Open battery and device status tools.",
            "FLOATING APPS" to "Open the 1-ST PP game launcher to choose another installed game or app. Full floating windows depend on Android multi-window support."
        )
        toolItems.forEach { (label, message) ->
            val item = TextView(this).apply {
                text = label
                textSize = 9f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                maxLines = 2
                setPadding(dp(5), 0, dp(5), 0)
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFF1A2B45.toInt())
                    cornerRadius = dp(10).toFloat()
                }
                setOnClickListener {
                    if (label == "HP OPTIMIZER") {
                        startActivity(Intent(this@FloatingPanelService, DeviceOptimizerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } else if (label == "FPS / SCREEN INFO") {
                        startActivity(Intent(this@FloatingPanelService, FpsMonitorActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } else if (label == "SENSITIVITY") {
                        startActivity(Intent(this@FloatingPanelService, SensitivityActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } else if (label == "MAGIC TOUCH & MAPPING") {
                        val intent = Intent(this@FloatingPanelService, MappingEditorActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                    } else if (label == "FLOATING APPS") {
                        startActivity(Intent(this@FloatingPanelService, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                    } else {
                        Toast.makeText(this@FloatingPanelService, message, Toast.LENGTH_LONG).show()
                    }
                }
            }
            val lp = LinearLayout.LayoutParams(dp(112), dp(36))
            lp.bottomMargin = dp(5)
            contentRow.addView(item, lp)
            rows.add(item)
        }

        addSectionLabel("CROSSHAIR SETTINGS")
        val crosshair = TextView(this).apply {
            text = "CROSSHAIR: OFF"
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(5), 0, dp(5), 0)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF1A2B45.toInt())
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { toggleCrosshair() }
        }
        crosshairButton = crosshair
        val crossLp = LinearLayout.LayoutParams(dp(112), dp(36))
        crossLp.bottomMargin = dp(7)
        contentRow.addView(crosshair, crossLp)
        rows.add(crosshair)

        val crosshairStyle = TextView(this).apply {
            text = "CROSSHAIR COLOR: " + listOf("GREEN", "CYAN", "RED", "YELLOW")[crosshairColorIndex]
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(5), 0, dp(5), 0)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF1A2B45.toInt())
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { cycleCrosshairColor() }
        }
        crosshairStyleButton = crosshairStyle
        val styleLp = LinearLayout.LayoutParams(dp(112), dp(36))
        styleLp.bottomMargin = dp(7)
        contentRow.addView(crosshairStyle, styleLp)
        rows.add(crosshairStyle)

        val crosshairSize = TextView(this).apply {
            text = "CROSSHAIR SIZE: " + listOf("SMALL", "NORMAL", "LARGE")[crosshairSizeIndex]
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(5), 0, dp(5), 0)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF1A2B45.toInt())
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { cycleCrosshairSize() }
        }
        val sizeLp = LinearLayout.LayoutParams(dp(112), dp(36)).apply { bottomMargin = dp(7) }
        contentRow.addView(crosshairSize, sizeLp)
        rows.add(crosshairSize)

        val crosshairThickness = TextView(this).apply {
            text = "CROSSHAIR THICKNESS: " + listOf("THIN", "NORMAL", "THICK")[crosshairThicknessIndex]
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(5), 0, dp(5), 0)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF1A2B45.toInt())
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { cycleCrosshairThickness() }
        }
        val thicknessLp = LinearLayout.LayoutParams(dp(112), dp(36)).apply { bottomMargin = dp(7) }
        contentRow.addView(crosshairThickness, thicknessLp)
        rows.add(crosshairThickness)

        val centerCrosshair = TextView(this).apply {
            text = "CENTER CROSSHAIR"
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(5), 0, dp(5), 0)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF1A2B45.toInt())
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { centerCrosshair() }
        }
        contentRow.addView(centerCrosshair, LinearLayout.LayoutParams(dp(112), dp(36)).apply { bottomMargin = dp(7) })
        rows.add(centerCrosshair)

        addSectionLabel("DISPLAY")
        val refreshChipButton = TextView(this).apply {
            text = "SCREEN Hz OVERLAY: OFF"
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(5), 0, dp(5), 0)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF1A2B45.toInt())
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { toggleRefreshOverlay() }
        }
        refreshOverlayButton = refreshChipButton
        contentRow.addView(refreshChipButton, LinearLayout.LayoutParams(dp(112), dp(36)).apply { bottomMargin = dp(7) })
        rows.add(refreshChipButton)

        val centerRefreshChip = TextView(this).apply {
            text = "CENTER SCREEN Hz OVERLAY"
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(5), 0, dp(5), 0)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF1A2B45.toInt())
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { centerRefreshOverlay() }
        }
        contentRow.addView(centerRefreshChip, LinearLayout.LayoutParams(dp(112), dp(36)).apply { bottomMargin = dp(7) })
        rows.add(centerRefreshChip)

        addSectionLabel("PANEL APPEARANCE")
        val transparencyButton = TextView(this).apply {
            text = "PANEL OPACITY: " + listOf("100%", "85%", "70%")[panelTransparencyIndex]
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(5), 0, dp(5), 0)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF1A2B45.toInt())
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { cyclePanelTransparency() }
        }
        contentRow.addView(transparencyButton, LinearLayout.LayoutParams(dp(112), dp(36)).apply { bottomMargin = dp(7) })
        rows.add(transparencyButton)

        addSectionLabel("PANEL START POSITION")
        val positionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf("LEFT", "CENTER", "RIGHT").forEachIndexed { index, label ->
            val choice = TextView(this).apply {
                text = label
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFF1A2B45.toInt())
                    cornerRadius = dp(9).toFloat()
                }
                setOnClickListener { setPanelPosition(index) }
            }
            val lp = LinearLayout.LayoutParams(0, dp(36), 1f)
            if (index < 2) lp.marginEnd = dp(5)
            positionRow.addView(choice, lp)
        }
        contentRow.addView(positionRow, LinearLayout.LayoutParams(dp(112), dp(32)).apply { bottomMargin = dp(7) })
        rows.add(positionRow)

        val resetPosition = TextView(this).apply {
            text = "RESET PANEL POSITION"
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 2
            setPadding(dp(5), 0, dp(5), 0)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF1A2B45.toInt())
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener {
                setPanelPosition(0)
            }
        }
        contentRow.addView(resetPosition, LinearLayout.LayoutParams(dp(112), dp(36)).apply { bottomMargin = dp(7) })
        rows.add(resetPosition)

        val close = TextView(this).apply {
            text = "CLOSE PANEL"
            gravity = Gravity.CENTER
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF70C9FF.toInt())
            setPadding(0, dp(8), 0, dp(4))
            setOnClickListener { stopSelf() }
        }
        contentRow.addView(close, LinearLayout.LayoutParams(dp(76), dp(44)))
        rows.add(close)

        val windowType = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

        val layoutParams = WindowManager.LayoutParams(
            dp(320), WindowManager.LayoutParams.WRAP_CONTENT, windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val positionPrefs = getSharedPreferences("stpp_panel", MODE_PRIVATE)
            x = positionPrefs.getInt("x", dp(12)).coerceIn(0, (resources.displayMetrics.widthPixels - dp(320)).coerceAtLeast(0))
            y = positionPrefs.getInt("y", dp(110)).coerceIn(0, (resources.displayMetrics.heightPixels - dp(80)).coerceAtLeast(0))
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
                    layoutParams.x = (originX + (event.rawX - downX).toInt()).coerceIn(0, (resources.displayMetrics.widthPixels - dp(320)).coerceAtLeast(0))
                    layoutParams.y = (originY + (event.rawY - downY).toInt()).coerceIn(0, (resources.displayMetrics.heightPixels - dp(80)).coerceAtLeast(0))
                    try { wm.updateViewLayout(root, layoutParams) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    getSharedPreferences("stpp_panel", MODE_PRIVATE).edit()
                        .putInt("x", layoutParams.x)
                        .putInt("y", layoutParams.y)
                        .apply()
                    false
                }
                else -> false
            }
        }
        panel = root
        params = layoutParams
        wm.addView(root, layoutParams)
    }


    private fun setPanelPosition(position: Int) {
        val lp = params ?: return
        val availableWidth = (resources.displayMetrics.widthPixels - dp(320)).coerceAtLeast(0)
        lp.x = when (position.coerceIn(0, 2)) {
            0 -> dp(12).coerceAtMost(availableWidth)
            1 -> availableWidth / 2
            else -> (availableWidth - dp(12)).coerceAtLeast(0)
        }
        lp.y = dp(110)
        try { panel?.let { wm.updateViewLayout(it, lp) } } catch (_: Exception) {}
        getSharedPreferences("stpp_panel", MODE_PRIVATE).edit()
            .putInt("x", lp.x).putInt("y", lp.y).apply()
    }

    private fun cyclePanelTransparency() {
        panelTransparencyIndex = (panelTransparencyIndex + 1) % panelAlphaValues.size
        getSharedPreferences("stpp_crosshair", MODE_PRIVATE).edit()
            .putInt("panel_transparency", panelTransparencyIndex)
            .apply()
        val names = listOf("100%", "85%", "70%")
        panel?.background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.argb(panelAlphaValues[panelTransparencyIndex], 16, 27, 45))
            cornerRadius = dp(18).toFloat()
            setStroke(dp(1), 0xFF087BFF.toInt())
        }
        val button = rows.firstOrNull { it is TextView && it.text.toString().startsWith("PANEL OPACITY:") } as? TextView
        button?.text = "PANEL OPACITY: ${names[panelTransparencyIndex]}"
    }

    @Suppress("DEPRECATION")
    private fun readScreenRefreshLabel(): String {
        val rate = try {
            if (Build.VERSION.SDK_INT >= 30) display?.refreshRate ?: 0f else wm.defaultDisplay.refreshRate
        } catch (_: Exception) { 0f }
        return if (rate > 0f) "SCREEN  %.0f Hz".format(rate) else "SCREEN  Hz unavailable"
    }

    private fun centerRefreshOverlay() {
        val chip = refreshOverlay ?: run {
            Toast.makeText(this, "Aktifkan SCREEN Hz OVERLAY terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        val lp = chip.layoutParams as? WindowManager.LayoutParams ?: return
        lp.x = ((resources.displayMetrics.widthPixels - chip.width) / 2).coerceAtLeast(0)
        lp.y = ((resources.displayMetrics.heightPixels - chip.height) / 2).coerceAtLeast(0)
        try {
            wm.updateViewLayout(chip, lp)
            getSharedPreferences("stpp_crosshair", MODE_PRIVATE).edit()
                .putInt("refresh_x", lp.x)
                .putInt("refresh_y", lp.y)
                .apply()
            Toast.makeText(this, "Posisi overlay SCREEN Hz dipusatkan.", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat memindahkan overlay.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleRefreshOverlay() {
        if (refreshOverlay != null) {
            overlayHandler.removeCallbacks(refreshOverlayUpdater)
            refreshOverlay?.let { try { wm.removeView(it) } catch (_: Exception) {} }
            refreshOverlay = null
            refreshOverlayButton?.text = "SCREEN Hz OVERLAY: OFF"
            Toast.makeText(this, "Indikator refresh rate dimatikan.", Toast.LENGTH_SHORT).show()
            return
        }
        if (Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Izinkan tampil di atas aplikasi lain untuk memakai indikator.", Toast.LENGTH_LONG).show()
            return
        }
        val chip = TextView(this).apply {
            text = readScreenRefreshLabel()
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFBDEBFF.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(7), dp(12), dp(7))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xE6101B2D.toInt())
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), 0xFF087BFF.toInt())
            }
        }
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val chipParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            val prefs = getSharedPreferences("stpp_crosshair", MODE_PRIVATE)
            x = prefs.getInt("refresh_x", dp(14)).coerceAtLeast(0)
            y = prefs.getInt("refresh_y", dp(90)).coerceAtLeast(0)
        }
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        chip.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = chipParams.x; startY = chipParams.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val maxX = (resources.displayMetrics.widthPixels - chip.width).coerceAtLeast(0)
                    val maxY = (resources.displayMetrics.heightPixels - chip.height).coerceAtLeast(0)
                    chipParams.x = (startX + downX - event.rawX).toInt().coerceIn(0, maxX)
                    chipParams.y = (startY + event.rawY - downY).toInt().coerceIn(0, maxY)
                    try { wm.updateViewLayout(chip, chipParams) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    getSharedPreferences("stpp_crosshair", MODE_PRIVATE).edit()
                        .putInt("refresh_x", chipParams.x)
                        .putInt("refresh_y", chipParams.y)
                        .apply()
                    true
                }
                else -> false
            }
        }
        try {
            wm.addView(chip, chipParams)
            refreshOverlay = chip
            refreshOverlayButton?.text = "SCREEN Hz OVERLAY: ON"
            overlayHandler.post(refreshOverlayUpdater)
            Toast.makeText(this, "Indikator SCREEN Hz aktif. Ini refresh rate layar, bukan FPS game.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            refreshOverlay = null
            refreshOverlayButton?.text = "SCREEN Hz OVERLAY: OFF"
            Toast.makeText(this, "Indikator tidak dapat ditampilkan.", Toast.LENGTH_LONG).show()
        }
    }

    private fun cycleCrosshairSize() {
        crosshairSizeIndex = (crosshairSizeIndex + 1) % crosshairSizes.size
        getSharedPreferences("stpp_crosshair", MODE_PRIVATE).edit().putInt("size", crosshairSizeIndex).apply()
        val names = listOf("SMALL", "NORMAL", "LARGE")
        val button = rows.firstOrNull { it is TextView && it.text.toString().startsWith("CROSSHAIR SIZE:") } as? TextView
        button?.text = "CROSSHAIR SIZE: ${names[crosshairSizeIndex]}"
        crosshairParams?.let { lp ->
            val oldSize = lp.width
            val newSize = dp(crosshairSizes[crosshairSizeIndex])
            lp.width = newSize
            lp.height = newSize
            lp.x = (lp.x - (newSize - oldSize) / 2)
                .coerceIn(0, (resources.displayMetrics.widthPixels - newSize).coerceAtLeast(0))
            lp.y = (lp.y - (newSize - oldSize) / 2)
                .coerceIn(0, (resources.displayMetrics.heightPixels - newSize).coerceAtLeast(0))
            crosshairView?.let { try { wm.updateViewLayout(it, lp) } catch (_: Exception) {} }
        }
        crosshairView?.invalidate()
    }

    private fun centerCrosshair() {
        val size = dp(crosshairSizes[crosshairSizeIndex])
        val metrics = resources.displayMetrics
        val x = ((metrics.widthPixels - size) / 2).coerceAtLeast(0)
        val y = ((metrics.heightPixels - size) / 2).coerceAtLeast(0)
        getSharedPreferences("stpp_crosshair", MODE_PRIVATE).edit()
            .putInt("position_x", x)
            .putInt("position_y", y)
            .apply()
        crosshairParams?.let { lp ->
            lp.x = x
            lp.y = y
            crosshairView?.let { try { wm.updateViewLayout(it, lp) } catch (_: Exception) {} }
        }
        Toast.makeText(this, "Crosshair dipindahkan ke tengah layar.", Toast.LENGTH_SHORT).show()
    }

    private fun cycleCrosshairThickness() {
        crosshairThicknessIndex = (crosshairThicknessIndex + 1) % crosshairThicknesses.size
        getSharedPreferences("stpp_crosshair", MODE_PRIVATE).edit().putInt("thickness", crosshairThicknessIndex).apply()
        val names = listOf("THIN", "NORMAL", "THICK")
        val button = rows.firstOrNull { it is TextView && it.text.toString().startsWith("CROSSHAIR THICKNESS:") } as? TextView
        button?.text = "CROSSHAIR THICKNESS: ${names[crosshairThicknessIndex]}"
        crosshairView?.invalidate()
    }

    private fun cycleCrosshairColor() {
        crosshairColorIndex = (crosshairColorIndex + 1) % crosshairColors.size
        getSharedPreferences("stpp_crosshair", MODE_PRIVATE).edit().putInt("color", crosshairColorIndex).apply()
        val names = listOf("GREEN", "CYAN", "RED", "YELLOW")
        crosshairStyleButton?.text = "CROSSHAIR COLOR: ${names[crosshairColorIndex]}"
        crosshairView?.invalidate()
    }

    private fun toggleCrosshair() {
        if (crosshairEnabled) {
            crosshairView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
            crosshairView = null
            crosshairParams = null
            crosshairEnabled = false
            crosshairButton?.text = "CROSSHAIR: OFF"
            return
        }
        if (Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Izinkan tampil di atas aplikasi lain untuk memakai Crosshair.", Toast.LENGTH_LONG).show()
            return
        }
        val marker = object : View(this) {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = crosshairColors[crosshairColorIndex]
                strokeWidth = dp(crosshairThicknesses[crosshairThicknessIndex]).toFloat()
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                paint.color = crosshairColors[crosshairColorIndex]
                val cx = width / 2f
                val cy = height / 2f
                val scale = crosshairSizes[crosshairSizeIndex] / 44f
                val arm = dp(10).toFloat() * scale
                val gap = dp(4).toFloat() * scale
                canvas.drawLine(cx - arm, cy, cx - gap, cy, paint)
                canvas.drawLine(cx + gap, cy, cx + arm, cy, paint)
                canvas.drawLine(cx, cy - arm, cx, cy - gap, paint)
                canvas.drawLine(cx, cy + gap, cx, cy + arm, paint)
                canvas.drawCircle(cx, cy, dp(1).toFloat() * scale, paint)
            }
        }
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val displayMetrics = resources.displayMetrics
        val markerParams = WindowManager.LayoutParams(
            dp(crosshairSizes[crosshairSizeIndex]), dp(crosshairSizes[crosshairSizeIndex]), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val prefs = getSharedPreferences("stpp_crosshair", MODE_PRIVATE)
            val markerSize = dp(crosshairSizes[crosshairSizeIndex])
            x = prefs.getInt("position_x", (displayMetrics.widthPixels - markerSize) / 2)
            y = prefs.getInt("position_y", (displayMetrics.heightPixels - markerSize) / 2)
        }
        var downX = 0f
        var downY = 0f
        var startX = markerParams.x
        var startY = markerParams.y
        marker.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = markerParams.x; startY = markerParams.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val maxX = (resources.displayMetrics.widthPixels - markerParams.width).coerceAtLeast(0)
                    val maxY = (resources.displayMetrics.heightPixels - markerParams.height).coerceAtLeast(0)
                    markerParams.x = (startX + (event.rawX - downX).toInt()).coerceIn(0, maxX)
                    markerParams.y = (startY + (event.rawY - downY).toInt()).coerceIn(0, maxY)
                    try { wm.updateViewLayout(marker, markerParams) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    getSharedPreferences("stpp_crosshair", MODE_PRIVATE).edit()
                        .putInt("position_x", markerParams.x)
                        .putInt("position_y", markerParams.y)
                        .apply()
                    true
                }
                else -> true
            }
        }
        try {
            wm.addView(marker, markerParams)
            crosshairView = marker
            crosshairParams = markerParams
            crosshairEnabled = true
            crosshairButton?.text = "CROSSHAIR: ON"
        } catch (_: Exception) {
            Toast.makeText(this, "Crosshair tidak dapat ditampilkan pada perangkat ini.", Toast.LENGTH_LONG).show()
        }
    }

    private fun toggleCollapsed() {
        collapsed = !collapsed
        rows.forEach { it.visibility = if (collapsed) View.GONE else View.VISIBLE }
        panel?.let { view ->
            // Hide the horizontal scroller too; otherwise a blank 54dp strip remains when collapsed.
            if (view.childCount > 1) {
                view.getChildAt(1).visibility = if (collapsed) View.GONE else View.VISIBLE
            }
            val header = view.getChildAt(0) as? LinearLayout
            val fold = header?.getChildAt(1) as? TextView
            fold?.text = if (collapsed) "+" else "−"
            try { params?.let { wm.updateViewLayout(view, it) } } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        overlayHandler.removeCallbacks(gameMonitor)
        overlayHandler.removeCallbacks(refreshOverlayUpdater)
        refreshOverlay?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        refreshOverlay = null
        refreshOverlayButton = null
        crosshairView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        crosshairView = null
        crosshairParams = null
        crosshairEnabled = false
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null
        params = null
        rows.clear()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
