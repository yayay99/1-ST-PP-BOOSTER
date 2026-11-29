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
 * This stores layouts only; it does not inject taps or control another game's input.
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
            text = "Drag the markers to arrange a visual layout for your game."
            textSize = 12f
            setTextColor(0xFF9AAFC8.toInt())
            setPadding(0, dp(7), 0, dp(12))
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
                    .setTitle("Remove marker?")
                    .setMessage("Remove $label from this layout?")
                    .setPositiveButton("REMOVE") { _, _ -> visibility = View.GONE }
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
                    lp.leftMargin = max(0, min(stage.width - view.width, (view.x + event.x - view.width / 2).toInt()))
                    lp.topMargin = max(0, min(stage.height - view.height, (view.y + event.y - view.height / 2).toInt()))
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
            val x = prefs.getFloat("x_$index", (stage.width * (0.12f + index * 0.20f)))
            val y = prefs.getFloat("y_$index", (stage.height * 0.65f))
            lp.leftMargin = x.toInt().coerceIn(0, max(0, stage.width - view.width))
            lp.topMargin = y.toInt().coerceIn(0, max(0, stage.height - view.height))
            view.layoutParams = lp
        }
    }

    private fun resetMarkers() {
        markers.forEach { it.visibility = View.VISIBLE }
        markers.forEachIndexed { index, view ->
            val lp = view.layoutParams as FrameLayout.LayoutParams
            lp.leftMargin = (stage.width * (0.12f + index * 0.20f)).toInt().coerceAtMost(max(0, stage.width - view.width))
            lp.topMargin = (stage.height * 0.65f).toInt().coerceAtMost(max(0, stage.height - view.height))
            view.layoutParams = lp
        }
    }

    private fun saveLayout() {
        val editor = prefs.edit()
        markers.forEachIndexed { index, view ->
            editor.putFloat("x_$index", view.x)
            editor.putFloat("y_$index", view.y)
            editor.putBoolean("visible_$index", view.visibility == View.VISIBLE)
        }
        editor.apply()
        Toast.makeText(this, "Visual mapping layout saved on this device", Toast.LENGTH_SHORT).show()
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
