package com.stpp.booster

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Saves personal sensitivity reference values; it never changes game-private settings. */
class SensitivityActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("stpp_sensitivity", MODE_PRIVATE) }
    private val cyan = 0xFF55BFFF.toInt()
    private val muted = 0xFF9AAFC8.toInt()
    private val white = Color.WHITE
    private val names = listOf("CAMERA", "RED DOT", "2X SCOPE", "4X SCOPE", "SNIPER")
    private val bars = mutableListOf<SeekBar>()
    private val values = mutableListOf<TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 9, 18)
        window.navigationBarColor = Color.rgb(5, 9, 18)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(20))
            setBackgroundColor(Color.rgb(5, 9, 18))
        }
        root.addView(label("SENSITIVITY", 25f, white, true))
        root.addView(label("PERSONAL PRESET • 1-ST PP", 10f, cyan, true))
        root.addView(label("Atur nilai referensi sesuai kenyamanan. Nilai ini disimpan di 1-ST PP dan tidak mengubah sensitivitas di dalam game secara otomatis.", 12f, muted).apply { setPadding(0, dp(12), 0, dp(14)) })

        val presetRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
        }
        val presets = listOf(
            "BALANCED" to listOf(80, 75, 70, 65, 50),
            "FAST DRAG" to listOf(95, 90, 85, 80, 60),
            "CONTROL" to listOf(70, 65, 60, 55, 40)
        )
        presets.forEachIndexed { index, preset ->
            val button = TextView(this).apply {
                text = preset.first
                textSize = 9f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(white)
                gravity = android.view.Gravity.CENTER
                setPadding(dp(3), 0, dp(3), 0)
                background = GradientDrawable().apply {
                    setColor(0xFF1A3554.toInt())
                    cornerRadius = dp(9).toFloat()
                }
                setOnClickListener {
                    preset.second.forEachIndexed { valueIndex, value ->
                        bars.getOrNull(valueIndex)?.progress = value
                        prefs.edit().putInt("value_$valueIndex", value).apply()
                        values.getOrNull(valueIndex)?.text = value.toString()
                    }
                    Toast.makeText(this@SensitivityActivity, "${preset.first} reference saved", Toast.LENGTH_SHORT).show()
                }
            }
            val lp = LinearLayout.LayoutParams(0, dp(40), 1f)
            if (index < presets.lastIndex) lp.marginEnd = dp(6)
            presetRow.addView(button, lp)
        }
        root.addView(presetRow, LinearLayout.LayoutParams(-1, dp(40)).apply { bottomMargin = dp(12) })

        names.forEachIndexed { index, name ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(13), dp(10), dp(13), dp(8))
                background = GradientDrawable().apply {
                    setColor(0xFF13243B.toInt())
                    cornerRadius = dp(13).toFloat()
                    setStroke(dp(1), 0xFF29415F.toInt())
                }
            }
            val row = LinearLayout(this).apply { gravity = android.view.Gravity.CENTER_VERTICAL }
            row.addView(label(name, 12f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
            val value = label(prefs.getInt("value_$index", 50).toString(), 13f, cyan, true)
            values.add(value)
            row.addView(value)
            card.addView(row)
            val seek = SeekBar(this).apply {
                max = 100
                progress = prefs.getInt("value_$index", 50).coerceIn(0, 100)
                progressTintList = android.content.res.ColorStateList.valueOf(cyan)
                thumbTintList = android.content.res.ColorStateList.valueOf(cyan)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        value.text = progress.toString()
                        if (fromUser) prefs.edit().putInt("value_$index", progress).apply()
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                })
            }
            bars.add(seek)
            card.addView(seek)
            val lp = LinearLayout.LayoutParams(-1, -2)
            lp.bottomMargin = dp(9)
            root.addView(card, lp)
        }
        val reset = TextView(this).apply {
            text = "RESET TO DEFAULT"
            gravity = android.view.Gravity.CENTER
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            setPadding(0, dp(14), 0, dp(14))
            background = GradientDrawable().apply {
                setColor(0xFF087BFF.toInt())
                cornerRadius = dp(12).toFloat()
            }
            setOnClickListener {
                bars.forEachIndexed { index, bar ->
                    bar.progress = 50
                    prefs.edit().putInt("value_$index", 50).apply()
                }
                Toast.makeText(this@SensitivityActivity, "Default values restored", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(reset, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(label("Gunakan nilai ini sebagai catatan saat mengatur menu sensitivitas game.", 10f, muted).apply { setPadding(0, dp(12), 0, 0) })
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(5, 9, 18))
            addView(root, android.view.ViewGroup.LayoutParams(-1, -2))
        })
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
