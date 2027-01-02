package org.mustafame10.ewbandroid

import org.json.JSONArray
import org.json.JSONObject

data class CircuitPart(
    val id: Long,
    val kind: String,
    var x: Float,
    var y: Float,
    var value: String
)

data class TerminalRef(val partId: Long, val index: Int)
data class CircuitWire(val from: TerminalRef, val to: TerminalRef)

/**
 * Circuit data is independent from screen coordinates used to draw the UI.
 * Wires reference component terminals, so moving a component never breaks a connection.
 */
class CircuitDocument {
    val parts = mutableListOf<CircuitPart>()
    val wires = mutableListOf<CircuitWire>()
    private var nextId = 1L

    fun addPart(kind: String, x: Float, y: Float): CircuitPart {
        val part = CircuitPart(nextId++, kind, x, y, defaultValue(kind))
        parts.add(part)
        return part
    }

    fun connect(from: TerminalRef, to: TerminalRef): Boolean {
        if (from == to || !isValidTerminal(from) || !isValidTerminal(to)) return false
        if (wires.any { (it.from == from && it.to == to) || (it.from == to && it.to == from) }) return false
        wires.add(CircuitWire(from, to))
        return true
    }

    fun terminalPosition(ref: TerminalRef): Pair<Float, Float>? {
        val part = parts.firstOrNull { it.id == ref.partId } ?: return null
        return when (part.kind) {
            "Ground" -> if (ref.index == 0) Pair(part.x, part.y - 22f) else null
            else -> when (ref.index) {
                0 -> Pair(part.x - 48f, part.y)
                1 -> Pair(part.x + 48f, part.y)
                else -> null
            }
        }
    }

    fun terminalsNear(x: Float, y: Float, radius: Float = 22f): TerminalRef? {
        var best: TerminalRef? = null
        var bestDistance = radius
        for (part in parts) {
            val count = if (part.kind == "Ground") 1 else 2
            for (index in 0 until count) {
                val point = terminalPosition(TerminalRef(part.id, index)) ?: continue
                val distance = kotlin.math.hypot(point.first - x, point.second - y)
                if (distance < bestDistance) {
                    bestDistance = distance
                    best = TerminalRef(part.id, index)
                }
            }
        }
        return best
    }

    fun isValidTerminal(ref: TerminalRef): Boolean {
        val part = parts.firstOrNull { it.id == ref.partId } ?: return false
        return ref.index in 0 until if (part.kind == "Ground") 1 else 2
    }

    fun toJson(): String {
        val root = JSONObject()
        root.put("format", "ewb-android-circuit")
        root.put("version", 1)
        val partArray = JSONArray()
        parts.forEach {
            partArray.put(JSONObject().put("id", it.id).put("kind", it.kind)
                .put("x", it.x.toDouble()).put("y", it.y.toDouble()).put("value", it.value))
        }
        val wireArray = JSONArray()
        wires.forEach {
            wireArray.put(JSONObject()
                .put("fromPart", it.from.partId).put("fromTerminal", it.from.index)
                .put("toPart", it.to.partId).put("toTerminal", it.to.index))
        }
        root.put("parts", partArray)
        root.put("wires", wireArray)
        return root.toString(2)
    }

    companion object {
        fun fromJson(json: String): CircuitDocument {
            val root = JSONObject(json)
            require(root.optString("format") == "ewb-android-circuit") { "Not an EWB Android circuit file" }
            require(root.optInt("version") == 1) { "Unsupported circuit file version" }
            val document = CircuitDocument()
            val partArray = root.getJSONArray("parts")
            for (i in 0 until partArray.length()) {
                val item = partArray.getJSONObject(i)
                val part = CircuitPart(item.getLong("id"), item.getString("kind"),
                    item.getDouble("x").toFloat(), item.getDouble("y").toFloat(),
                    item.optString("value", defaultValue(item.getString("kind"))))
                document.parts.add(part)
                document.nextId = maxOf(document.nextId, part.id + 1)
            }
            val wireArray = root.getJSONArray("wires")
            for (i in 0 until wireArray.length()) {
                val item = wireArray.getJSONObject(i)
                val from = TerminalRef(item.getLong("fromPart"), item.getInt("fromTerminal"))
                val to = TerminalRef(item.getLong("toPart"), item.getInt("toTerminal"))
                require(document.isValidTerminal(from) && document.isValidTerminal(to)) { "Circuit contains an invalid wire terminal" }
                document.wires.add(CircuitWire(from, to))
            }
            return document
        }

        private fun defaultValue(kind: String): String = when (kind) {
            "Resistor" -> "1 kΩ"
            "Capacitor" -> "1 µF"
            "Inductor" -> "1 mH"
            "DC Source" -> "5 V"
            "AC Source" -> "5 V, 60 Hz"
            "Diode" -> "1N4148"
            "LED" -> "Red LED"
            "Switch" -> "Open"
            else -> ""
        }
    }
}
