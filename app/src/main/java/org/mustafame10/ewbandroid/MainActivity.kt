package org.mustafame10.ewbandroid

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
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
            setPadding(dp(6), dp(3), dp(4), dp(3))
            setBackgroundColor(Color.rgb(45, 57, 70))
        }
        val title = TextView(this).apply {
            text = "EWB"
            textSize = 17f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(8), 0)
        }
        toolbar.addView(title, LinearLayout.LayoutParams(dp(58), dp(44)))

        // Keep action buttons at their natural touch size; swipe this strip on narrow screens.
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        actions.addView(toolButton("Open") { openCircuit() })
        actions.addView(toolButton("Save") { saveCircuit() })
        actions.addView(toolButton("Run") {
            status.text = "Simulation engine is not integrated; no calculated results are available"
        })
        actions.addView(toolButton("Stop") { status.text = "Simulation stopped" })
        actions.addView(toolButton("−") { canvas.zoomOut() })
        actions.addView(toolButton("100%") { canvas.resetZoom() })
        actions.addView(toolButton("+") { canvas.zoomIn() })
        val actionScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = false
            overScrollMode = ScrollView.OVER_SCROLL_IF_CONTENT_SCROLLS
            addView(actions, HorizontalScrollView.LayoutParams(
                HorizontalScrollView.LayoutParams.WRAP_CONTENT,
                HorizontalScrollView.LayoutParams.MATCH_PARENT
            ))
        }
        toolbar.addView(actionScroll, LinearLayout.LayoutParams(0, dp(48), 1f))
        root.addView(toolbar)

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val palette = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(5, 5, 5, 5)
            setBackgroundColor(Color.rgb(232, 235, 238))
        }
        palette.addView(TextView(this).apply {
            text = "COMPONENTS"
            textSize = 11f
            setTextColor(Color.rgb(45, 57, 70))
            setPadding(5, 5, 5, 8)
        })
        listOf(
            "Resistor", "Capacitor", "Inductor", "DC Source", "AC Source",
            "Ground", "Diode", "LED", "Switch", "Wire", "Multimeter", "Oscilloscope"
        ).forEach { name ->
            palette.addView(
                toolButton(name) {
                    canvas.pendingTool = name
                    status.text = if (name == "Wire") {
                        "Wire mode: tap one terminal, then another"
                    } else {
                        "Selected $name — tap workspace to place"
                    }
                },
                LinearLayout.LayoutParams(dp(112), dp(38)).apply {
                    bottomMargin = dp(2)
                }
            )
        }

        // The component list must scroll independently of the circuit workspace.
        val paletteScroll = ScrollView(this).apply {
            isFillViewport = false
            isVerticalScrollBarEnabled = true
            setVerticalScrollBarEnabled(true)
            overScrollMode = ScrollView.OVER_SCROLL_IF_CONTENT_SCROLLS
            addView(
                palette,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
        body.addView(
            paletteScroll,
            LinearLayout.LayoutParams(dp(128), LinearLayout.LayoutParams.MATCH_PARENT)
        )

        canvas = CircuitCanvasView(this)
        canvas.onStatus = { status.text = it }
        body.addView(
            canvas,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        )
        root.addView(
            body,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        status = TextView(this).apply {
            text = "Ready | Scroll the component panel to see all tools"
            textSize = 11f
            setTextColor(Color.WHITE)
            setPadding(9, 7, 9, 7)
            setBackgroundColor(Color.rgb(45, 57, 70))
        }
        root.addView(status)
        setContentView(root)
    }

    private fun openCircuit() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, REQUEST_OPEN)
    }

    private fun saveCircuit() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "circuit.ewb.json")
        }
        startActivityForResult(intent, REQUEST_SAVE)
    }

    @Deprecated("Use the document picker result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            when (requestCode) {
                REQUEST_SAVE -> {
                    contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(canvas.exportCircuit().toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open the selected file")
                    status.text = "Circuit saved"
                }
                REQUEST_OPEN -> {
                    val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read the selected file")
                    canvas.importCircuit(json)
                }
            }
        } catch (e: Exception) {
            status.text = "File error: ${e.message ?: "unknown error"}"
        }
    }

    private fun toolButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 12f
        isAllCaps = false
        minHeight = 0
        minimumHeight = 0
        minWidth = dp(52)
        minimumWidth = dp(52)
        setPadding(dp(7), 0, dp(7), 0)
        setOnClickListener { action() }
    }

    companion object {
        private const val REQUEST_OPEN = 4101
        private const val REQUEST_SAVE = 4102
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
