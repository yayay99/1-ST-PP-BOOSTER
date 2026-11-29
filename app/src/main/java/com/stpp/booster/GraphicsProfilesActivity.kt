package com.stpp.booster

import android.app.Activity
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class GraphicsProfilesActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("stpp_graphics", MODE_PRIVATE) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < 30) {
            Toast.makeText(this, "Graphics profiles need Android 11+", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val bg = Color.rgb(5, 9, 18)
        val cyan = Color.rgb(56, 189, 248)
        val muted = Color.rgb(151, 170, 196)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(24))
            setBackgroundColor(bg)
        }
        fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(this).apply {
                text = value; textSize = size; setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
        root.addView(label("GRAPHICS MC", 26f, Color.WHITE, true))
        root.addView(label("ANDROID 11+  •  DEVICE PROFILE PRESETS", 10f, cyan, true))
        root.addView(label("Choose a recommended setup", 17f, Color.WHITE, true).apply { setPadding(0, dp(20), 0, dp(8)) })
        root.addView(label("These are saved recommendations inside 1-ST PP. They do not rewrite protected Free Fire files or guarantee a particular FPS.", 13f, muted))
        val presets = listOf(
            "BALANCED" to "Balanced image quality and battery use.",
            "SMOOTH" to "Prioritize stable gameplay and lower device load.",
            "HIGH CLARITY" to "Prefer sharper visuals when the device can handle it."
        )
        val selected = prefs.getString("profile", "BALANCED") ?: "BALANCED"
        presets.forEach { (name, description) ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(15), dp(14), dp(15), dp(14))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFF13243B.toInt()); cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), if (name == selected) 0xFF0070FF.toInt() else 0xFF29415F.toInt())
                }
                setOnClickListener {
                    prefs.edit().putString("profile", name).apply()
                    Toast.makeText(this@GraphicsProfilesActivity, "$name profile saved", Toast.LENGTH_SHORT).show()
                    recreate()
                }
            }
            card.addView(label(if (name == selected) "✓  $name" else name, 14f, cyan, true))
            card.addView(label(description, 12f, muted).apply { setPadding(0, dp(5), 0, 0) })
            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.bottomMargin = dp(10)
            root.addView(card, lp)
        }
        root.addView(label("Note: these presets are guidance only. Use the game's own graphics menu to change supported in-game options.", 11f, muted).apply { setPadding(0, dp(12), 0, 0) })
        setContentView(root)
    }
}
