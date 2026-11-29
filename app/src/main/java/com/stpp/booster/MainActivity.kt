package com.stpp.booster

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(7, 12, 23)
    private val blue = Color.rgb(0, 112, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(160, 177, 201)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(20))
            setBackgroundColor(bg)
        }
        root.addView(text("1-ST PP", 30f, blue, true))
        root.addView(text("GAMING SPACE  •  PERFORMANCE TOOLS", 11f, muted, true))
        root.addView(space(22))
        root.addView(section("MY GAMES"))
        root.addView(text("Game discovery and launch will appear here. Android only lists apps that expose a launcher activity.", 13f, muted))
        root.addView(space(12))
        root.addView(action("SCAN INSTALLED GAMES") { showGames() })
        root.addView(space(20))
        root.addView(section("GAMING TOOLS"))
        root.addView(action("OPEN FLOATING PANEL") { requestOverlayAndStart() })
        root.addView(space(10))
        root.addView(action("GRAPHICS PROFILES  •  ANDROID 11+") {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                showInfo("Graphics profiles", "This section will expose only display options supported by your Android device. It will not edit protected game files or promise unsupported FPS.")
            } else showInfo("Not supported", "Graphics profile controls require Android 11 or newer.")
        })
        root.addView(space(10))
        root.addView(action("ABOUT & PERMISSIONS") {
            showInfo("1-ST PP", "Floating controls require the Android 'Display over other apps' permission. Some tools depend on device and game compatibility.")
        })
        root.addView(space(18))
        root.addView(text("EARLY DEVELOPMENT BUILD  •  ANDROID 10–16 TARGET", 10f, muted, true))
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun showGames() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(pm).toString().lowercase() }
        val names = apps.map { it.loadLabel(pm).toString() }.toTypedArray()
        if (names.isEmpty()) { showInfo("My Games", "No launchable apps were found."); return }
        AlertDialog.Builder(this).setTitle("Installed apps")
            .setItems(names) { _, which ->
                val launch = pm.getLaunchIntentForPackage(apps[which].activityInfo.packageName)
                if (launch != null) startActivity(launch)
            }.setNegativeButton("Close", null).show()
    }

    private fun requestOverlayAndStart() {
        if (Settings.canDrawOverlays(this)) {
            startService(Intent(this, FloatingPanelService::class.java))
        } else {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")))
            Toast.makeText(this, "Allow 'Display over other apps', then return and tap again.", Toast.LENGTH_LONG).show()
        }
    }

    private fun action(title: String, click: () -> Unit): View =
        TextView(this).apply {
            text = title
            textSize = 14f
            setTextColor(white)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(16), 0)
            background = rounded(Color.rgb(19, 34, 55), blue)
            minHeight = dp(54)
            setOnClickListener { click() }
        }

    private fun section(title: String) = text(title, 13f, blue, true)
    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
    private fun space(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, stroke: Int) = android.graphics.drawable.GradientDrawable().apply {
        setColor(color); cornerRadius = dp(14).toFloat(); setStroke(dp(1), stroke)
    }
    private fun showInfo(title: String, message: String) =
        AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("OK", null).show()
}
