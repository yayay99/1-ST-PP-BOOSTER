package com.stpp.booster

import android.app.Activity
import android.app.AlertDialog
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(5, 9, 18)
    private val surface = Color.rgb(15, 25, 42)
    private val tile = Color.rgb(21, 36, 58)
    private val blue = Color.rgb(0, 112, 255)
    private val cyan = Color.rgb(56, 189, 248)
    private val white = Color.WHITE
    private val muted = Color.rgb(151, 170, 196)
    private val prefs by lazy { getSharedPreferences("stpp_games", MODE_PRIVATE) }
    private lateinit var gamesContainer: LinearLayout

    data class Game(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        buildHome()
    }

    override fun onResume() {
        super.onResume()
        if (::gamesContainer.isInitialized) renderGames()
    }

    private fun buildHome() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(22), dp(16), dp(26))
            setBackgroundColor(bg)
        }
        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        brand.addView(ImageView(this).apply {
            setImageResource(R.drawable.logo_1stpp)
            contentDescription = "1-ST PP logo"
            scaleType = ImageView.ScaleType.FIT_START
        }, LinearLayout.LayoutParams(dp(158), dp(38)))
        brand.addView(text("G A M I N G   S P A C E", 9f, muted, true))
        brandRow.addView(brand)
        brandRow.addView(pill("BOOSTER", cyan))
        page.addView(brandRow)
        page.addView(space(18))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(17))
            background = rounded(Color.rgb(12, 39, 75), Color.rgb(28, 112, 205), 20)
        }
        hero.addView(text("YOUR GAME. YOUR RULES.", 10f, cyan, true))
        hero.addView(space(7))
        hero.addView(text("Ready to play?", 25f, white, true))
        hero.addView(space(5))
        hero.addView(text("Atur tools favoritmu, lalu masuk ke game dengan satu sentuhan.", 12f, muted))
        hero.addView(space(15))
        hero.addView(action("OPEN FLOATING TOOLS", true) { requestOverlayAndStart() })
        page.addView(hero)
        page.addView(space(20))

        val gamesHeader = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        gamesHeader.addView(text("MY GAMES", 15f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
        gamesHeader.addView(smallAction("+ ADD GAME") { chooseGames() })
        page.addView(gamesHeader)
        page.addView(space(10))
        gamesContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.addView(gamesContainer)
        page.addView(space(20))

        page.addView(text("QUICK TOOLS", 15f, white, true))
        page.addView(space(4))
        page.addView(text("Semua fitur utama dalam satu tempat.", 11f, muted))
        page.addView(space(11))

        fun toolCard(title: String, subtitle: String, symbol: String, click: () -> Unit): View {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(12), dp(10), dp(12))
                background = rounded(tile, Color.rgb(35, 75, 120), 15)
                isClickable = true
                isFocusable = true
                setOnClickListener { click() }
            }
            val icon = TextView(this).apply {
                text = symbol
                textSize = 19f
                gravity = Gravity.CENTER
                setTextColor(cyan)
                background = rounded(Color.rgb(10, 49, 85), Color.rgb(28, 100, 165), 11)
            }
            card.addView(icon, LinearLayout.LayoutParams(dp(38), dp(38)))
            card.addView(space(10))
            card.addView(text(title, 11f, white, true))
            card.addView(space(4))
            card.addView(text(subtitle, 10f, muted))
            return card
        }

        fun addToolRow(left: View, right: View) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(left, LinearLayout.LayoutParams(0, dp(126), 1f).apply { marginEnd = dp(6) })
            row.addView(right, LinearLayout.LayoutParams(0, dp(126), 1f).apply { marginStart = dp(6) })
            page.addView(row)
            page.addView(space(10))
        }
        addToolRow(
            toolCard("MAGIC TOUCH", "Editor mapping visual", "✥") {
                startActivity(Intent(this, MappingEditorActivity::class.java))
            },
            toolCard("FF GRAPHICS", "Profil rekomendasi FF / MAX", "▦") { startActivity(Intent(this, GraphicsTuningActivity::class.java)) }
        )
        addToolRow(
            toolCard("FLOATING PANEL", "Panel game ringkas", "◫") { requestOverlayAndStart() },
            toolCard("DEVICE CARE", "Baterai & RAM", "⚡") {
                startActivity(Intent(this, DeviceOptimizerActivity::class.java))
            }
        )
        addToolRow(
            toolCard("MINECRAFT GRAPHICS", "Profil rekomendasi video", "▤") { openGraphicsInfo() },
            toolCard("FPS / SCREEN INFO", "Info layar & refresh rate", "◷") {
                startActivity(Intent(this, FpsMonitorActivity::class.java))
            }
        )
        page.addView(text("Catatan: profil grafis FF/FF MAX dan Minecraft adalah panduan untuk diterapkan manual di pengaturan game. Mapping adalah panduan visual, bukan injeksi sentuhan. Indikator Hz menunjukkan refresh rate layar, bukan FPS game.", 10f, muted))
        page.addView(space(10))
        val appVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "unknown"
        } catch (_: Exception) { "unknown" }
        page.addView(text("1-ST PP  •  v$appVersion  •  ANDROID 10+", 9f, muted, true))
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(page)
            setBackgroundColor(bg)
        }
        setContentView(scroll)
        renderGames()
    }

    private fun chooseGames() {
        val pm = packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val candidates = pm.queryIntentActivities(launcher, 0)
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(pm).toString().lowercase() }
        if (candidates.isEmpty()) {
            showInfo("Add games", "No launchable apps were found on this device.")
            return
        }
        val selected = prefs.getStringSet("selected_packages", emptySet())!!.toMutableSet()
        val labels = candidates.map { it.loadLabel(pm).toString() }.toTypedArray()
        val checked = BooleanArray(candidates.size) { candidates[it].activityInfo.packageName in selected }
        AlertDialog.Builder(this)
            .setTitle("Choose games")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                val pkg = candidates[which].activityInfo.packageName
                if (isChecked) selected.add(pkg) else selected.remove(pkg)
            }
            .setPositiveButton("SAVE") { _, _ ->
                prefs.edit().putStringSet("selected_packages", selected).apply()
                renderGames()
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun renderGames() {
        if (!::gamesContainer.isInitialized) return
        gamesContainer.removeAllViews()
        val selected = prefs.getStringSet("selected_packages", emptySet()) ?: emptySet()
        val pm = packageManager
        val games = selected.mapNotNull { pkg ->
            try {
                val app = pm.getApplicationInfo(pkg, 0)
                Game(pm.getApplicationLabel(app).toString(), pkg, pm.getApplicationIcon(app))
            } catch (_: Exception) { null }
        }.sortedBy { it.label.lowercase() }

        if (games.isEmpty()) {
            val empty = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(24), dp(16), dp(24))
                background = rounded(surface, Color.rgb(35, 55, 80), 16)
            }
            empty.addView(text("NO GAMES ADDED", 13f, white, true))
            empty.addView(space(5))
            empty.addView(text("Tap + ADD GAME to choose installed apps.", 11f, muted))
            gamesContainer.addView(empty)
            return
        }

        games.chunked(2).forEach { rowGames ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowGames.forEach { game ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(10), dp(14), dp(10), dp(12))
                    background = rounded(tile, Color.rgb(35, 65, 105), 15)
                    setOnClickListener {
                        val launch = pm.getLaunchIntentForPackage(game.packageName)
                        if (launch != null) startActivity(launch)
                        else Toast.makeText(this@MainActivity, "Cannot launch this app", Toast.LENGTH_SHORT).show()
                    }
                    setOnLongClickListener {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(game.label)
                            .setMessage("Remove this game from 1-ST PP?")
                            .setPositiveButton("REMOVE") { _, _ ->
                                val updated = selected.toMutableSet()
                                updated.remove(game.packageName)
                                prefs.edit().putStringSet("selected_packages", updated).apply()
                                renderGames()
                            }
                            .setNegativeButton("CANCEL", null).show()
                        true
                    }
                }
                val icon = ImageView(this).apply { setImageDrawable(game.icon); scaleType = ImageView.ScaleType.FIT_CENTER }
                card.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
                card.addView(space(8))
                card.addView(text(game.label, 12f, white, true).apply { gravity = Gravity.CENTER; maxLines = 2 })
                val lp = LinearLayout.LayoutParams(0, dp(116), 1f)
                lp.marginEnd = dp(7)
                row.addView(card, lp)
            }
            if (rowGames.size == 1) row.addView(View(this), LinearLayout.LayoutParams(0, dp(116), 1f))
            val rowLp = LinearLayout.LayoutParams(-1, -2)
            rowLp.bottomMargin = dp(8)
            gamesContainer.addView(row, rowLp)
        }
        gamesContainer.addView(text("Tip: long-press a game card to remove it.", 10f, muted))
    }

    private fun requestOverlayAndStart() {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val usageAllowed = try {
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) { false }
        if (!usageAllowed) {
            Toast.makeText(this, "Aktifkan akses penggunaan aplikasi agar panel otomatis hilang saat game ditutup.", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            return
        }
        if (Settings.canDrawOverlays(this)) {
            startService(Intent(this, FloatingPanelService::class.java))
        } else {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            Toast.makeText(this, "Allow 'Display over other apps', then return and tap OPEN FLOATING TOOLS.", Toast.LENGTH_LONG).show()
        }
    }

    private fun openGraphicsInfo() {
        if (Build.VERSION.SDK_INT >= 30) {
            startActivity(Intent(this, GraphicsProfilesActivity::class.java))
        } else {
            showInfo("Android version", "Graphics profiles require Android 11 or newer. Other 1-ST PP features remain available on Android 10.")
        }
    }

    private fun action(title: String, primary: Boolean, click: () -> Unit): View =
        TextView(this).apply {
            text = title; textSize = 12f; setTypeface(typeface, Typeface.BOLD)
            setTextColor(white); gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(15), 0, dp(15), 0)
            background = rounded(if (primary) blue else surface, if (primary) cyan else Color.rgb(38, 65, 100), 13)
            minHeight = dp(50); setOnClickListener { click() }
        }

    private fun smallAction(title: String, click: () -> Unit) = TextView(this).apply {
        text = title; textSize = 11f; setTypeface(typeface, Typeface.BOLD)
        setTextColor(cyan); setPadding(dp(12), dp(8), dp(12), dp(8))
        background = rounded(surface, Color.rgb(35, 85, 145), 20)
        setOnClickListener { click() }
    }

    private fun pill(title: String, color: Int) = TextView(this).apply {
        text = title; textSize = 9f; setTypeface(typeface, Typeface.BOLD)
        setTextColor(color); setPadding(dp(10), dp(7), dp(10), dp(7))
        background = rounded(surface, color, 20)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), stroke)
    }

    private fun showInfo(title: String, message: String) {
        AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("OK", null).show()
    }
}
