package com.stpp.booster

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.max
import kotlin.math.min

/**
 * Visual layout editor for user-positioned touch markers.
 * Layouts are saved as screen-relative positions. This is a visual guide only:
 * it does not inject taps or control another game's input.
 */
class MappingEditorActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("stpp_mapping", MODE_PRIVATE) }
    private lateinit var stage: FrameLayout
    private val markers = mutableListOf<TextView>()
    private val markerLabels = listOf("MOVE", "FIRE", "AIM", "JUMP")
    private val blue = Color.rgb(0, 126, 255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(5, 9, 18)
        window.navigationBarColor = Color.rgb(5, 9, 18)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(16))
            setBackgroundColor(Color.rgb(5, 9, 18))
        }
        root.addView(TextView(this).apply {
            text = "1-ST PP  /  MAPPING EDITOR"
            textSize = 18f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Drag markers to arrange your layout. Long-press a marker to hide it."
            textSize = 12f
            setTextColor(0xFF9AAFC8.toInt())
            setPadding(0, dp(7), 0, dp(5))
        })
        root.addView(TextView(this).apply {
            text = "VISUAL GUIDE ONLY • Does not send touches to the game"
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF55BFFF.toInt())
            setPadding(0, 0, 0, dp(10))
        })
        stage = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(0xFF101B2D.toInt())
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), 0xFF087BFF.toInt())
            }
        }
        root.addView(stage, LinearLayout.LayoutParams(-1, 0, 1f))
        markerLabels.forEachIndexed { index, label -> addMarker(label, index) }

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        }
        buttons.addView(actionButton("RESET") { resetMarkers() }, LinearLayout.LayoutParams(0, dp(46), 1f))
        buttons.addView(View(this), LinearLayout.LayoutParams(dp(8), 1))
        buttons.addView(actionButton("SAVE LAYOUT") { saveLayout() }, LinearLayout.LayoutParams(0, dp(46), 1f))
        root.addView(buttons)
        setContentView(root)
        stage.post { restoreLayout() }
    }

    private fun addMarker(label: String, index: Int) {
        val marker = TextView(this).apply {
            text = label
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(0xDD087BFF.toInt())
                cornerRadius = dp(28).toFloat()
                setStroke(dp(2), 0xFF72C9FF.toInt())
            }
            setOnLongClickListener {
                AlertDialog.Builder(this@MappingEditorActivity)
                    .setTitle("Hide marker?")
                    .setMessage("Hide $label from this layout? Save the layout to keep this change.")
                    .setPositiveButton("HIDE") { _, _ -> visibility = View.GONE }
                    .setNegativeButton("CANCEL", null).show()
                true
            }
        }
        val size = dp(if (label == "MOVE") 66 else 58)
        stage.addView(marker, FrameLayout.LayoutParams(size, size))
        marker.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> true
                MotionEvent.ACTION_MOVE -> {
                    val lp = view.layoutParams as FrameLayout.LayoutParams
                    val nextX = view.x + event.x - view.width / 2f
                    val nextY = view.y + event.y - view.height / 2f
                    lp.leftMargin = nextX.toInt().coerceIn(0, max(0, stage.width - view.width))
                    lp.topMargin = nextY.toInt().coerceIn(0, max(0, stage.height - view.height))
                    view.layoutParams = lp
                    true
                }
                MotionEvent.ACTION_UP -> true
                else -> false
            }
        }
        markers.add(marker)
    }

    private fun restoreLayout() {
        markers.forEachIndexed { index, view ->
            val lp = view.layoutParams as FrameLayout.LayoutParams
            val defaultX = 0.08f + index * 0.20f
            val xRatio = prefs.getFloat("x_ratio_$index", defaultX).coerceIn(0f, 1f)
            val yRatio = prefs.getFloat("y_ratio_$index", 0.65f).coerceIn(0f, 1f)
            lp.leftMargin = (xRatio * max(0, stage.width - view.width)).toInt()
            lp.topMargin = (yRatio * max(0, stage.height - view.height)).toInt()
            view.layoutParams = lp
            view.visibility = if (prefs.getBoolean("visible_$index", true)) View.VISIBLE else View.GONE
        }
    }

    private fun resetMarkers() {
        markers.forEachIndexed { index, view ->
            val lp = view.layoutParams as FrameLayout.LayoutParams
            val xRatio = (0.08f + index * 0.20f).coerceIn(0f, 1f)
            lp.leftMargin = (xRatio * max(0, stage.width - view.width)).toInt()
            lp.topMargin = (0.65f * max(0, stage.height - view.height)).toInt()
            view.layoutParams = lp
            view.visibility = View.VISIBLE
        }
        Toast.makeText(this, "Default marker positions restored. Tap SAVE LAYOUT to keep them.", Toast.LENGTH_SHORT).show()
    }

    private fun saveLayout() {
        val editor = prefs.edit()
        markers.forEachIndexed { index, view ->
            val maxX = max(1, stage.width - view.width)
            val maxY = max(1, stage.height - view.height)
            editor.putFloat("x_ratio_$index", (view.x / maxX).coerceIn(0f, 1f))
            editor.putFloat("y_ratio_$index", (view.y / maxY).coerceIn(0f, 1f))
            editor.putBoolean("visible_$index", view.visibility == View.VISIBLE)
        }
        editor.apply()
        Toast.makeText(this, "Mapping layout saved for this device", Toast.LENGTH_SHORT).show()
    }

    private fun actionButton(label: String, click: () -> Unit) = Button(this).apply {
        text = label
        textSize = 11f
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply {
            setColor(blue)
            cornerRadius = dp(12).toFloat()
        }
        setOnClickListener { click() }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
