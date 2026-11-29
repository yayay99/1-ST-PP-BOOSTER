package com.stpp.booster

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class GraphicsProfilesActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("stpp_graphics", MODE_PRIVATE) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private data class Profile(
        val name: String,
        val summary: String,
        val renderDistance: String,
        val graphics: String,
        val lighting: String,
        val particles: String,
        val clouds: String,
        val frameRate: String
    )

    private val profiles = listOf(
        Profile(
            "LOW LAG", "Prioritaskan gameplay ringan dan stabil.",
            "6–8 chunks", "Fast / Fancy OFF", "Smooth Lighting OFF",
            "Minimal / Decreased", "OFF", "Pilih batas FPS stabil yang tersedia"
        ),
        Profile(
            "BALANCED", "Keseimbangan visual, suhu, dan performa.",
            "8–12 chunks", "Fancy jika lancar", "Low / ON jika tersedia",
            "Decreased", "OFF atau Fast", "Pilih 30/60 sesuai kestabilan perangkat"
        ),
        Profile(
            "HIGH VISUAL", "Visual lebih lengkap untuk perangkat yang kuat.",
            "12–16 chunks", "Fancy", "ON", "All", "ON",
            "Gunakan batas tertinggi yang tetap stabil"
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < 30) {
            Toast.makeText(this, "Minecraft Graphics menu membutuhkan Android 11+", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        val bg = Color.rgb(5, 9, 18)
        val surface = Color.rgb(15, 25, 42)
        val cyan = Color.rgb(56, 189, 248)
        val muted = Color.rgb(151, 170, 196)
        val white = Color.WHITE

        fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(typeface, Typeface.BOLD)
            }

        fun cardBackground(selected: Boolean) = GradientDrawable().apply {
            setColor(0xFF13243B.toInt())
            cornerRadius = dp(14).toFloat()
            setStroke(dp(if (selected) 2 else 1), if (selected) 0xFF0070FF.toInt() else 0xFF29415F.toInt())
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(28))
            setBackgroundColor(bg)
        }
        root.addView(label("MINECRAFT", 25f, white, true))
        root.addView(label("GRAPHICS SETTINGS  •  ANDROID 11+", 11f, cyan, true))
        root.addView(label(
            "Pilih preset untuk Minecraft Bedrock di Android. Setiap preset berisi rekomendasi yang bisa kamu atur melalui menu Video di dalam Minecraft.",
            13f, muted
        ).apply { setPadding(0, dp(10), 0, dp(14)) })

        val launchButton = TextView(this).apply {
            text = "OPEN MINECRAFT"
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(white)
            gravity = android.view.Gravity.CENTER
            setPadding(dp(12), dp(14), dp(12), dp(14))
            background = GradientDrawable().apply {
                setColor(0xFF075CC5.toInt())
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), cyan)
            }
            setOnClickListener {
                val packages = listOf("com.mojang.minecraftpe")
                val launch = packages.firstNotNullOfOrNull { packageName ->
                    packageManager.getLaunchIntentForPackage(packageName)
                }
                if (launch != null) startActivity(launch)
                else Toast.makeText(this@GraphicsProfilesActivity, "Minecraft tidak ditemukan. Install Minecraft lalu coba lagi.", Toast.LENGTH_LONG).show()
            }
        }
        root.addView(launchButton)
        root.addView(label("CHOOSE GRAPHICS PRESET", 13f, white, true).apply {
            setPadding(0, dp(22), 0, dp(10))
        })

        val selectedName = prefs.getString("profile", "BALANCED") ?: "BALANCED"
        profiles.forEach { profile ->
            val selected = profile.name == selectedName
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(15), dp(14), dp(15), dp(14))
                background = cardBackground(selected)
                setOnClickListener {
                    prefs.edit().putString("profile", profile.name).apply()
                    recreate()
                }
            }
            card.addView(label(
                (if (selected) "✓  " else "") + profile.name,
                14f, cyan, true
            ))
            card.addView(label(profile.summary, 12f, muted).apply {
                setPadding(0, dp(5), 0, dp(10))
            })
            val details = listOf(
                "Render Distance" to profile.renderDistance,
                "Graphics" to profile.graphics,
                "Smooth Lighting" to profile.lighting,
                "Particles" to profile.particles,
                "Clouds" to profile.clouds,
                "Frame Rate" to profile.frameRate
            )
            details.forEach { (title, value) ->
                card.addView(label("$title: $value", 11f, white).apply {
                    setPadding(0, dp(3), 0, dp(3))
                })
            }
            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.bottomMargin = dp(10)
            root.addView(card, lp)
        }

        root.addView(label("GRAFIK BEBAN GRAFIS RELATIF", 13f, white, true).apply {
            setPadding(0, dp(18), 0, dp(5))
        })
        root.addView(label(
            "Perbandingan ilustratif antar-preset, bukan hasil benchmark atau pengukuran FPS.",
            10f, muted
        ).apply { setPadding(0, 0, 0, dp(10)) })

        val chartRows = listOf(
            Triple("LOW LAG", 28, "RENDAH"),
            Triple("BALANCED", 58, "SEDANG"),
            Triple("HIGH VISUAL", 90, "TINGGI")
        )
        chartRows.forEach { (name, level, description) ->
            val chartRow = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = cardBackground(prefs.getString("profile", "BALANCED") == name)
            }
            val heading = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
            }
            heading.addView(label(name, 11f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
            heading.addView(label(description, 9f, cyan, true))
            chartRow.addView(heading)
            val track = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                background = GradientDrawable().apply {
                    setColor(0xFF26384F.toInt())
                    cornerRadius = dp(5).toFloat()
                }
                clipToPadding = true
                clipChildren = true
            }
            val fill = TextView(this).apply {
                background = GradientDrawable().apply {
                    setColor(0xFF168BFF.toInt())
                    cornerRadius = dp(5).toFloat()
                }
            }
            track.addView(fill, LinearLayout.LayoutParams(0, dp(8), level / 100f))
            track.addView(TextView(this), LinearLayout.LayoutParams(0, dp(8), (100 - level) / 100f))
            chartRow.addView(track, LinearLayout.LayoutParams(-1, dp(8)).apply {
                topMargin = dp(8)
            })
            root.addView(chartRow, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(7)
            })
        }

        val note = label(
            "IMPORTANT: 1-ST PP menyimpan pilihan preset dan memberi panduan saja. Android tidak mengizinkan aplikasi ini mengubah file privat atau pengaturan internal Minecraft secara otomatis. Terapkan nilai yang tersedia secara manual di Minecraft > Settings > Video. Nama opsi dapat berbeda menurut versi game.",
            11f, muted
        ).apply { setPadding(dp(2), dp(10), dp(2), 0) }
        root.addView(note)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(bg)
            addView(root)
        }
        setContentView(scroll)
    }
}
