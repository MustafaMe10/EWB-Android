package org.mustafame10.ewbandroid

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

private data class PlacedPart(val kind: String, var x: Float, var y: Float)

class CircuitCanvasView(context: Context) : View(context) {
    var pendingTool: String? = null
    private val parts = mutableListOf<PlacedPart>()
    private val gridPaint = Paint().apply { color = Color.rgb(232, 235, 238); strokeWidth = 1f }
    private val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(35, 48, 60); strokeWidth = 2.2f; style = Paint.Style.STROKE
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(35, 48, 60); textSize = 13f; textAlign = Paint.Align.CENTER
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; style = Paint.Style.FILL
    }
    private var moving: PlacedPart? = null
    private var lastX = 0f
    private var lastY = 0f

    init { setBackgroundColor(Color.WHITE) }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val step = 24f
        var x = 0f
        while (x < width) { canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint); x += step }
        var y = 0f
        while (y < height) { canvas.drawLine(0f, y, width.toFloat(), y, gridPaint); y += step }
        if (parts.isEmpty()) {
            textPaint.textSize = 16f
            canvas.drawText("Electronics Workbench", width / 2f, height / 2f - 12f, textPaint)
            textPaint.textSize = 12f
            canvas.drawText("Choose a component on the left, then tap here to place it", width / 2f, height / 2f + 14f, textPaint)
        }
        parts.forEach { drawPart(canvas, it) }
    }

    private fun drawPart(canvas: Canvas, part: PlacedPart) {
        val x = part.x
        val y = part.y
        symbolPaint.color = Color.rgb(35, 48, 60)
        fillPaint.color = Color.WHITE
        when (part.kind) {
            "Resistor" -> {
                canvas.drawLine(x - 48, y, x - 24, y, symbolPaint)
                canvas.drawRect(x - 24, y - 10, x + 24, y + 10, fillPaint)
                canvas.drawRect(x - 24, y - 10, x + 24, y + 10, symbolPaint)
                canvas.drawLine(x + 24, y, x + 48, y, symbolPaint)
            }
            "Capacitor" -> {
                canvas.drawLine(x - 48, y, x - 8, y, symbolPaint)
                canvas.drawLine(x - 8, y - 18, x - 8, y + 18, symbolPaint)
                canvas.drawLine(x + 8, y - 18, x + 8, y + 18, symbolPaint)
                canvas.drawLine(x + 8, y, x + 48, y, symbolPaint)
            }
            "Inductor" -> {
                canvas.drawLine(x - 48, y, x - 30, y, symbolPaint)
                val p = Path().apply {
                    moveTo(x - 30, y)
                    for (i in 0..3) cubicTo(x - 27 + i * 15, y - 22, x - 18 + i * 15, y - 22, x - 15 + i * 15, y)
                }
                canvas.drawPath(p, symbolPaint)
                canvas.drawLine(x + 30, y, x + 48, y, symbolPaint)
            }
            "DC Source", "AC Source" -> {
                canvas.drawLine(x - 48, y, x - 24, y, symbolPaint)
                canvas.drawCircle(x, y, 24f, symbolPaint)
                canvas.drawLine(x + 24, y, x + 48, y, symbolPaint)
                canvas.drawText(if (part.kind == "DC Source") "+" else "~", x, y + 6, textPaint)
            }
            "Ground" -> {
                canvas.drawLine(x, y - 22, x, y, symbolPaint)
                canvas.drawLine(x - 20, y, x + 20, y, symbolPaint)
                canvas.drawLine(x - 13, y + 7, x + 13, y + 7, symbolPaint)
                canvas.drawLine(x - 6, y + 14, x + 6, y + 14, symbolPaint)
            }
            else -> {
                canvas.drawLine(x - 42, y, x - 20, y, symbolPaint)
                canvas.drawRect(x - 20, y - 16, x + 20, y + 16, fillPaint)
                canvas.drawRect(x - 20, y - 16, x + 20, y + 16, symbolPaint)
                canvas.drawLine(x + 20, y, x + 42, y, symbolPaint)
            }
        }
        textPaint.textSize = 12f
        canvas.drawText(part.kind, x, y + 43, textPaint)
        canvas.drawCircle(x - 48, y, 3f, symbolPaint)
        canvas.drawCircle(x + 48, y, 3f, symbolPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x; lastY = event.y
                moving = parts.lastOrNull { abs(it.x - event.x) < 55 && abs(it.y - event.y) < 48 }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                moving?.let {
                    it.x += event.x - lastX
                    it.y += event.y - lastY
                    invalidate()
                }
                lastX = event.x; lastY = event.y
                return true
            }
            MotionEvent.ACTION_UP -> {
                val tool = pendingTool
                if (moving == null && tool != null) {
                    parts.add(PlacedPart(tool, event.x, event.y))
                    pendingTool = null
                }
                moving = null
                invalidate()
                performClick()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
