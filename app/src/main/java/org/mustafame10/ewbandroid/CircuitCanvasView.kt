package org.mustafame10.ewbandroid

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.round


class CircuitCanvasView(context: Context) : View(context) {
    var pendingTool: String? = null
        set(value) { field = value; wireStart = null; invalidate() }
    var onStatus: ((String) -> Unit)? = null
    private var document = CircuitDocument()
    private var wireStart: TerminalRef? = null
    private var selected: CircuitPart? = null
    private var moving: CircuitPart? = null
    private var lastX = 0f; private var lastY = 0f
    private var downX = 0f; private var downY = 0f
    private var moved = false
    private var scale = 1f; private var offsetX = 0f; private var offsetY = 0f
    private val gridPaint = Paint().apply { color = Color.rgb(220, 225, 230); strokeWidth = 1f }
    private val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(35,48,60); strokeWidth = 2.2f; style = Paint.Style.STROKE }
    private val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(35,105,175); strokeWidth = 2.5f; style = Paint.Style.STROKE }
    private val selectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(40,125,210); strokeWidth = 1.5f; style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(35,48,60); textSize = 13f; textAlign = Paint.Align.CENTER }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean { zoomAt(d.scaleFactor, d.focusX, d.focusY); return true }
    })

    init { setBackgroundColor(Color.WHITE) }
    fun exportCircuit(): String = document.toJson()

    fun importCircuit(json: String) {
        document = CircuitDocument.fromJson(json)
        selected = null
        moving = null
        wireStart = null
        pendingTool = null
        invalidate()
        onStatus?.invoke("Circuit loaded: ${document.parts.size} components, ${document.wires.size} wires")
    }

    fun zoomIn() = zoomAt(1.25f, width / 2f, height / 2f)
    fun zoomOut() = zoomAt(0.8f, width / 2f, height / 2f)
    fun resetZoom() { scale = 1f; offsetX = 0f; offsetY = 0f; invalidate(); onStatus?.invoke("Zoom 100%") }
    private fun zoomAt(f: Float, x: Float, y: Float) {
        val old = scale
        scale = (scale * f).coerceIn(0.35f, 3.5f)
        val ratio = scale / old
        offsetX = x - (x - offsetX) * ratio; offsetY = y - (y - offsetY) * ratio
        invalidate(); onStatus?.invoke("Zoom " + (scale * 100).toInt() + "%")
    }
    private fun world(x: Float, y: Float) = Pair((x-offsetX)/scale, (y-offsetY)/scale)

    override fun onDraw(c: Canvas) {
        super.onDraw(c); c.save(); c.translate(offsetX, offsetY); c.scale(scale, scale)
        val step=24f; val l=-offsetX/scale; val t=-offsetY/scale
        val r=l+width/scale; val b=t+height/scale
        var x=round(l/step)*step
        while(x<r){c.drawLine(x,t,x,b,gridPaint);x+=step}
        var y=round(t/step)*step
        while(y<b){c.drawLine(l,y,r,y,gridPaint);y+=step}
        document.wires.forEach { wire ->
            val a = document.terminalPosition(wire.from)
            val b = document.terminalPosition(wire.to)
            if (a != null && b != null) {
                c.drawLine(a.first, a.second, b.first, b.second, wirePaint)
                c.drawCircle(a.first, a.second, 3f, wirePaint)
                c.drawCircle(b.first, b.second, 3f, wirePaint)
            }
        }
        wireStart?.let { ref -> document.terminalPosition(ref)?.let { c.drawCircle(it.first, it.second, 8f, selectPaint) } }
        if(document.parts.isEmpty()){textPaint.textSize=16f;c.drawText("Electronics Workbench",(l+r)/2,(t+b)/2-12,textPaint);textPaint.textSize=12f;c.drawText("Place components and connect their terminals",(l+r)/2,(t+b)/2+14,textPaint)}
        document.parts.forEach { drawPart(c,it) }; c.restore()
    }

    private fun drawPart(c: Canvas,p: CircuitPart) {
        val x=p.x;val y=p.y;symbolPaint.color=Color.rgb(35,48,60);fillPaint.color=Color.WHITE
        when(p.kind){
            "Resistor"->{c.drawLine(x-48,y,x-24,y,symbolPaint);c.drawRect(x-24,y-10,x+24,y+10,fillPaint);c.drawRect(x-24,y-10,x+24,y+10,symbolPaint);c.drawLine(x+24,y,x+48,y,symbolPaint)}
            "Capacitor"->{c.drawLine(x-48,y,x-8,y,symbolPaint);c.drawLine(x-8,y-18,x-8,y+18,symbolPaint);c.drawLine(x+8,y-18,x+8,y+18,symbolPaint);c.drawLine(x+8,y,x+48,y,symbolPaint)}
            "Inductor"->{c.drawLine(x-48,y,x-30,y,symbolPaint);val path=Path().apply{moveTo(x-30,y);for(i in 0..3)cubicTo(x-27+i*15,y-22,x-18+i*15,y-22,x-15+i*15,y)};c.drawPath(path,symbolPaint);c.drawLine(x+30,y,x+48,y,symbolPaint)}
            "DC Source","AC Source"->{c.drawLine(x-48,y,x-24,y,symbolPaint);c.drawCircle(x,y,24f,symbolPaint);c.drawText(if(p.kind=="DC Source")"+" else "~",x,y+6,textPaint);c.drawLine(x+24,y,x+48,y,symbolPaint)}
            "Ground"->{c.drawLine(x,y-22,x,y,symbolPaint);c.drawLine(x-20,y,x+20,y,symbolPaint);c.drawLine(x-13,y+7,x+13,y+7,symbolPaint);c.drawLine(x-6,y+14,x+6,y+14,symbolPaint)}
            "Diode","LED"->{c.drawLine(x-48,y,x-18,y,symbolPaint);val path=Path().apply{moveTo(x-18,y-17);lineTo(x+15,y);lineTo(x-18,y+17);close()};c.drawPath(path,symbolPaint);c.drawLine(x+18,y-19,x+18,y+19,symbolPaint);c.drawLine(x+18,y,x+48,y,symbolPaint)}
            "Switch"->{c.drawLine(x-48,y,x-18,y,symbolPaint);c.drawCircle(x-18,y,3f,symbolPaint);c.drawCircle(x+18,y,3f,symbolPaint);c.drawLine(x-18,y,x+15,y-17,symbolPaint);c.drawLine(x+18,y,x+48,y,symbolPaint)}
            else->{c.drawLine(x-48,y,x-20,y,symbolPaint);c.drawRect(x-20,y-16,x+20,y+16,fillPaint);c.drawRect(x-20,y-16,x+20,y+16,symbolPaint);c.drawLine(x+20,y,x+48,y,symbolPaint)}
        }
        textPaint.textSize=12f;c.drawText(p.kind,x,y+43,textPaint)
        if(p.kind=="Ground"){c.drawCircle(x,y-22,4f,symbolPaint)}else{c.drawCircle(x-48,y,4f,symbolPaint);c.drawCircle(x+48,y,4f,symbolPaint)}
        if(selected?.id==p.id)c.drawRect(x-58,y-30,x+58,y+50,selectPaint)
    }

    private fun terminal(x: Float, y: Float): TerminalRef? = document.terminalsNear(x, y)

    override fun onTouchEvent(e:MotionEvent):Boolean {
        scaleDetector.onTouchEvent(e)
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN->{downX=e.x;downY=e.y;lastX=e.x;lastY=e.y;moved=false;val q=world(e.x,e.y);val hit=document.parts.lastOrNull{abs(it.x-q.first)<55&&abs(it.y-q.second)<45};if(pendingTool==null){moving=hit;selected=hit};return true}
            MotionEvent.ACTION_POINTER_DOWN->{moving=null;return true}
            MotionEvent.ACTION_MOVE->{if(e.pointerCount>1){moving=null;return true};val dx=e.x-lastX;val dy=e.y-lastY;if(abs(e.x-downX)+abs(e.y-downY)>8)moved=true;if(moving!=null&&pendingTool==null){moving!!.x+=dx/scale;moving!!.y+=dy/scale}else if(pendingTool==null){offsetX+=dx;offsetY+=dy};lastX=e.x;lastY=e.y;invalidate();return true}
            MotionEvent.ACTION_UP->{if(!moved){val q=world(e.x,e.y);when(pendingTool){
                 "Wire"->{val node=terminal(q.first,q.second);if(node==null)onStatus?.invoke("Tap directly on a terminal") else if(wireStart==null){wireStart=node;onStatus?.invoke("Start selected; tap another terminal")}else{val start=wireStart!!;if(document.connect(start,node))onStatus?.invoke("Electrical connection added") else onStatus?.invoke("Invalid or duplicate connection");wireStart=null;pendingTool=null}}
                null->{if(moving==null)selected=null}
                else->{val px=round(q.first/24f)*24f;val py=round(q.second/24f)*24f;val p=document.addPart(pendingTool!!,px,py);selected=p;pendingTool=null;onStatus?.invoke("Component placed")}
            }};moving=null;invalidate();performClick();return true}
            MotionEvent.ACTION_CANCEL->{moving=null;return true}
        };return true
    }
    override fun performClick():Boolean{super.performClick();return true}
}
