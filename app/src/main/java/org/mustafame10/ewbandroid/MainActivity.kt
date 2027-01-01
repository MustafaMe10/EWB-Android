package org.mustafame10.ewbandroid

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var canvas: CircuitCanvasView
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(38, 48, 60)
        window.navigationBarColor = Color.rgb(38, 48, 60)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(218, 222, 226))
        }

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(6, 4, 6, 4)
            setBackgroundColor(Color.rgb(45, 57, 70))
        }
        val title = TextView(this).apply {
            text = "EWB  |  File     Edit     View     Circuit     Analysis     Window     Help"
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(8, 8, 12, 8)
        }
        toolbar.addView(title, LinearLayout.LayoutParams(0, dp(44), 1f))
        toolbar.addView(toolButton("Run") { status.text = "Simulation engine not connected yet" })
        toolbar.addView(toolButton("Stop") { status.text = "Simulation stopped" })
        toolbar.addView(toolButton("Undo") { status.text = "Undo will be available with the editor model" })
        root.addView(toolbar)

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val palette = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(6, 6, 6, 6)
            setBackgroundColor(Color.rgb(232, 235, 238))
        }
        val paletteTitle = TextView(this).apply {
            text = "COMPONENTS"
            textSize = 12f
            setTextColor(Color.rgb(45, 57, 70))
            setPadding(5, 5, 5, 10)
        }
        palette.addView(paletteTitle)
        listOf("Resistor", "Capacitor", "Inductor", "DC Source", "AC Source", "Ground", "Diode", "LED", "Switch", "Wire", "Multimeter", "Oscilloscope").forEach { name ->
            palette.addView(toolButton(name) {
                canvas.pendingTool = name
                status.text = "Selected $name — tap the workspace to place it"
            }, LinearLayout.LayoutParams(dp(116), dp(39)).apply { bottomMargin = dp(3) })
        }
        body.addView(palette)

        canvas = CircuitCanvasView(this)
        body.addView(canvas, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        root.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        status = TextView(this).apply {
            text = "Ready  |  Landscape workbench  |  No simulation results until a verified engine is integrated"
            textSize = 11f
            setTextColor(Color.WHITE)
            setPadding(10, 7, 10, 7)
            setBackgroundColor(Color.rgb(45, 57, 70))
        }
        root.addView(status)
        setContentView(root)
    }

    private fun toolButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 11f
            isAllCaps = false
            setPadding(5, 0, 5, 0)
            setOnClickListener { action() }
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
