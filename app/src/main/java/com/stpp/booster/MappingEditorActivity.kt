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
import android.view.ViewConfiguration
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.max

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
    private val markerSizes = intArrayOf(46, 58, 72)
    private var markerSizeIndex = 1
    private var markerOpacityIndex = 0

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
            text = "Drag markers to arrange your layout. Long-press a marker to hide it; changes auto-save."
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
        markerSizeIndex = prefs.getInt("marker_size_index", 1).coerceIn(0, markerSizes.lastIndex)
        markerOpacityIndex = prefs.getInt("marker_opacity_index", 0).coerceIn(0, 2)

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

        val presets = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        presets.addView(actionButton("FPS PRESET") { applyPreset(true) }, LinearLayout.LayoutParams(0, dp(42), 1f))
        presets.addView(View(this), LinearLayout.LayoutParams(dp(8), 1))
        presets.addView(actionButton("MOBA PRESET") { applyPreset(false) }, LinearLayout.LayoutParams(0, dp(42), 1f))
        root.addView(presets)

        val visibilityControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        visibilityControls.addView(actionButton("SHOW ALL") { setAllMarkersVisible(true) }, LinearLayout.LayoutParams(0, dp(40), 1f))
        visibilityControls.addView(View(this), LinearLayout.LayoutParams(dp(8), 1))
        visibilityControls.addView(actionButton("HIDE ALL") { setAllMarkersVisible(false) }, LinearLayout.LayoutParams(0, dp(40), 1f))
        root.addView(visibilityControls)

        val markerOptions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        markerOptions.addView(actionButton("SIZE: " + listOf("SMALL", "NORMAL", "LARGE")[markerSizeIndex]) { cycleMarkerSize() }, LinearLayout.LayoutParams(0, dp(42), 1f))
        markerOptions.addView(View(this), LinearLayout.LayoutParams(dp(8), 1))
        markerOptions.addView(actionButton("OPACITY: " + listOf("85%", "65%", "100%")[markerOpacityIndex]) { cycleMarkerOpacity() }, LinearLayout.LayoutParams(0, dp(42), 1f))
        root.addView(markerOptions)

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
                setColor(withMarkerOpacity(0xFF087BFF.toInt()))
                cornerRadius = dp(28).toFloat()
                setStroke(dp(2), 0xFF72C9FF.toInt())
            }

        }
        val baseSize = markerSizes[markerSizeIndex]
        val size = dp(if (label == "MOVE") (baseSize * 1.12f).toInt() else baseSize)
        stage.addView(marker, FrameLayout.LayoutParams(size, size))
        var downRawX = 0f
        var downRawY = 0f
        var startLeft = 0
        var startTop = 0
        marker.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    val lp = view.layoutParams as FrameLayout.LayoutParams
                    startLeft = lp.leftMargin
                    startTop = lp.topMargin
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val lp = view.layoutParams as FrameLayout.LayoutParams
                    lp.leftMargin = (startLeft + event.rawX - downRawX).toInt()
                        .coerceIn(0, max(0, stage.width - view.width))
                    lp.topMargin = (startTop + event.rawY - downRawY).toInt()
                        .coerceIn(0, max(0, stage.height - view.height))
                    view.layoutParams = lp
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val heldLongEnough = event.eventTime - event.downTime >= ViewConfiguration.getLongPressTimeout()
                    val movedFar = kotlin.math.abs(event.rawX - downRawX) > dp(12) ||
                        kotlin.math.abs(event.rawY - downRawY) > dp(12)
                    if (heldLongEnough && !movedFar) confirmHideMarker(view, label)
                    persistLayout(false)
                    true
                }
                MotionEvent.ACTION_CANCEL -> { persistLayout(false); true }
                else -> false
            }
        }
        markers.add(marker)
    }

    private fun confirmHideMarker(view: View, label: String) {
        AlertDialog.Builder(this)
            .setTitle("Hide marker?")
            .setMessage("Hide $label from this layout? This change will be saved automatically.")
            .setPositiveButton("HIDE") { _, _ ->
                view.visibility = View.GONE
                persistLayout(false)
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun withMarkerOpacity(color: Int): Int {
        val alpha = intArrayOf(0xD9, 0xA6, 0xFF)[markerOpacityIndex]
        return (color and 0x00FFFFFF) or (alpha shl 24)
    }

    private fun cycleMarkerSize() {
        markerSizeIndex = (markerSizeIndex + 1) % markerSizes.size
        prefs.edit().putInt("marker_size_index", markerSizeIndex).apply()
        val labels = listOf("SMALL", "NORMAL", "LARGE")
        markers.forEach { view ->
            val base = markerSizes[markerSizeIndex]
            val size = dp(if (view.text == "MOVE") (base * 1.12f).toInt() else base)
            view.layoutParams = (view.layoutParams as FrameLayout.LayoutParams).apply {
                width = size
                height = size
                leftMargin = leftMargin.coerceIn(0, max(0, stage.width - size))
                topMargin = topMargin.coerceIn(0, max(0, stage.height - size))
            }
        }
        (stage.parent as? LinearLayout)?.let { root ->
            val options = root.getChildAt(root.childCount - 1) as? LinearLayout
            (options?.getChildAt(0) as? Button)?.text = "SIZE: " + labels[markerSizeIndex]
        }
    }

    private fun cycleMarkerOpacity() {
        markerOpacityIndex = (markerOpacityIndex + 1) % 3
        prefs.edit().putInt("marker_opacity_index", markerOpacityIndex).apply()
        val values = listOf("85%", "65%", "100%")
        markers.forEach { marker ->
            marker.background = GradientDrawable().apply {
                setColor(withMarkerOpacity(0xFF087BFF.toInt()))
                cornerRadius = dp(28).toFloat()
                setStroke(dp(2), 0xFF72C9FF.toInt())
            }
        }
        (stage.parent as? LinearLayout)?.let { root ->
            val options = root.getChildAt(root.childCount - 1) as? LinearLayout
            (options?.getChildAt(1) as? Button)?.text = "OPACITY: " + values[markerOpacityIndex]
        }
    }

    private fun setAllMarkersVisible(visible: Boolean) {
        markers.forEach { it.visibility = if (visible) View.VISIBLE else View.GONE }
        persistLayout(false)
        Toast.makeText(
            this,
            if (visible) "All markers shown and saved."
            else "All markers hidden and saved.",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun applyPreset(fps: Boolean) {
        // Positions are percentages of the preview area, not injected game controls.
        val positions = if (fps) {
            listOf(0.06f to 0.68f, 0.84f to 0.68f, 0.84f to 0.38f, 0.84f to 0.08f)
        } else {
            listOf(0.05f to 0.70f, 0.88f to 0.72f, 0.88f to 0.40f, 0.70f to 0.10f)
        }
        markers.forEachIndexed { index, view ->
            val lp = view.layoutParams as FrameLayout.LayoutParams
            val (xRatio, yRatio) = positions[index]
            lp.leftMargin = (xRatio * max(0, stage.width - view.width)).toInt()
            lp.topMargin = (yRatio * max(0, stage.height - view.height)).toInt()
            view.layoutParams = lp
            view.visibility = View.VISIBLE
        }
        persistLayout(false)
        Toast.makeText(
            this,
            (if (fps) "FPS" else "MOBA") + " visual preset applied and saved.",
            Toast.LENGTH_SHORT
        ).show()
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
        persistLayout(false)
        Toast.makeText(this, "Default marker positions restored and saved.", Toast.LENGTH_SHORT).show()
    }

    private fun persistLayout(showConfirmation: Boolean) {
        if (!::stage.isInitialized || stage.width <= 0 || stage.height <= 0) return
        val editor = prefs.edit()
        markers.forEachIndexed { index, view ->
            val lp = view.layoutParams as FrameLayout.LayoutParams
            val maxX = max(1, stage.width - view.width)
            val maxY = max(1, stage.height - view.height)
            editor.putFloat("x_ratio_$" + "index", (lp.leftMargin.toFloat() / maxX).coerceIn(0f, 1f))
            editor.putFloat("y_ratio_$" + "index", (lp.topMargin.toFloat() / maxY).coerceIn(0f, 1f))
            editor.putBoolean("visible_$" + "index", view.visibility == View.VISIBLE)
        }
        editor.apply()
        if (showConfirmation) Toast.makeText(this, "Mapping layout saved on this device", Toast.LENGTH_SHORT).show()
    }

    private fun saveLayout() {
        persistLayout(true)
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
