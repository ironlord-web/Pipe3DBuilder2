package com.example.pipe3dbuilder

import android.graphics.Rect
import com.google.mlkit.vision.text.Text
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

data class DetectedToken(val text: String, val numericValue: Float, val box: Rect)
data class OcrResultData(val autoSegments: List<PipeSegment>, val tokens: List<DetectedToken>, val summary: String)

object DrawingOcrParser {
    fun parseVisionText(visionText: Text): OcrResultData {
        val tokens = mutableListOf<DetectedToken>()
        val xItems = mutableListOf<Pair<Float, Rect>>()
        val yItems = mutableListOf<Pair<Float, Rect>>()
        val zItems = mutableListOf<Pair<Float, Rect>>()

        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val rect = line.boundingBox ?: continue
                val txt = line.text.trim()
                Regex("\\b\\d{2,6}(?:[.,]\\d+)?\\b").findAll(txt).forEach { m ->
                    m.value.replace(",", ".").toFloatOrNull()?.let { tokens.add(DetectedToken(m.value, it, rect)) }
                }
                Regex("X\\s*[+-]?\\s*(\\d{3,6})", RegexOption.IGNORE_CASE).find(txt)?.groupValues?.get(1)?.toFloatOrNull()?.let { xItems.add(it to rect) }
                Regex("Y\\s*[+-]?\\s*(\\d{3,6})", RegexOption.IGNORE_CASE).find(txt)?.groupValues?.get(1)?.toFloatOrNull()?.let { yItems.add(it to rect) }
                Regex("Z\\s*[+-]?\\s*(\\d{2,6})", RegexOption.IGNORE_CASE).find(txt)?.groupValues?.get(1)?.toFloatOrNull()?.let { zItems.add(it to rect) }
            }
        }

        val columnNodes = mutableListOf<Point3D>()
        for ((xVal, xRect) in xItems) {
            val matchY = yItems.find { abs(it.second.left - xRect.left) < 80 && (it.second.top - xRect.top) in 5..120 } ?: continue
            val matchZ = zItems.find { abs(it.second.left - matchY.second.left) < 80 && (it.second.top - matchY.second.top) in 5..120 } ?: continue
            val pt = Point3D(xVal, matchY.first, matchZ.first)
            if (columnNodes.none { it == pt }) columnNodes.add(pt)
        }

        val builtSegments = mutableListOf<PipeSegment>()
        if (columnNodes.size >= 2) {
            val base = columnNodes.first()
            for (i in 0 until columnNodes.size - 1) {
                val p1 = Point3D(columnNodes[i].x - base.x, columnNodes[i].y - base.y, columnNodes[i].z - base.z)
                val p2 = Point3D(columnNodes[i + 1].x - base.x, columnNodes[i + 1].y - base.y, columnNodes[i + 1].z - base.z)
                val dx = p2.x - p1.x; val dy = p2.y - p1.y; val dz = p2.z - p1.z
                var az = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                if (az < 0f) az += 360f
                val pitch = Math.toDegrees(atan2(dz.toDouble(), hypot(dx.toDouble(), dy.toDouble()))).toFloat()
                builtSegments.add(PipeSegment(i + 1, i + 1, i + 2, p1, p2, 18f, az, pitch, 0f, ElementType.PIPE, "Авто-узлы"))
            }
        }
        return OcrResultData(builtSegments, tokens, "Чисел: ${tokens.size} | Столбцов XYZ: ${columnNodes.size}")
    }
}
