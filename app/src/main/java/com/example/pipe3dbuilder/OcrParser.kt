package com.example.pipe3dbuilder

import kotlin.math.atan2
import kotlin.math.hypot

data class OcrResultData(
    val autoSegments: List<PipeSegment>,
    val foundNodes: List<Point3D>,
    val foundSlopes: List<Float>,
    val foundDiameters: List<Float>,
    val rawSummary: String
)

object DrawingOcrParser {
    fun parseDrawingText(rawText: String): OcrResultData {
        val clean = rawText.replace("\n", " ")

        val nodeRegex = Regex("X\\s*[+-]?\\s*(\\d{3,6})\\s*Y\\s*[+-]?\\s*(\\d{3,6})\\s*Z\\s*[+-]?\\s*(\\d{2,6})", RegexOption.IGNORE_CASE)
        val nodes = nodeRegex.findAll(clean).mapNotNull { m ->
            val x = m.groupValues[1].toFloatOrNull()
            val y = m.groupValues[2].toFloatOrNull()
            val z = m.groupValues[3].toFloatOrNull()
            if (x != null && y != null && z != null) Point3D(x, y, z) else null
        }.distinct().toList()

        val slopeRegex = Regex("(\\d+(?:[.,]\\d+)?)\\s*mm/m", RegexOption.IGNORE_CASE)
        val slopes = slopeRegex.findAll(clean).mapNotNull {
            it.groupValues[1].replace(",", ".").toFloatOrNull()
        }.distinct().toList()

        val dnRegex = Regex("DN\\s*(\\d{2,5})", RegexOption.IGNORE_CASE)
        val diameters = dnRegex.findAll(clean).mapNotNull {
            it.groupValues[1].toFloatOrNull()?.coerceIn(18f, 10000f)
        }.distinct().toList()

        val defaultDn = diameters.firstOrNull() ?: 18f
        val defaultSlope = slopes.firstOrNull() ?: 0f

        val builtSegments = mutableListOf<PipeSegment>()
        if (nodes.size >= 2) {
            val base = nodes.first()
            for (i in 0 until nodes.size - 1) {
                val p1 = Point3D(nodes[i].x - base.x, nodes[i].y - base.y, nodes[i].z - base.z)
                val p2 = Point3D(nodes[i + 1].x - base.x, nodes[i + 1].y - base.y, nodes[i + 1].z - base.z)
                val dx = p2.x - p1.x
                val dy = p2.y - p1.y
                val dz = p2.z - p1.z
                var az = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                if (az < 0f) az += 360f
                val horiz = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                val pitch = Math.toDegrees(atan2(dz.toDouble(), horiz.toDouble())).toFloat()

                builtSegments.add(
                    PipeSegment(
                        id = i + 1,
                        fromNodeId = i + 1,
                        toNodeId = i + 2,
                        start = p1,
                        end = p2,
                        diameterMm = defaultDn,
                        azimuthDeg = az,
                        pitchDeg = pitch,
                        slopeMmPerM = defaultSlope,
                        elementType = ElementType.PIPE,
                        branchName = "Авто-фото",
                        note = "Узел ${i + 1} -> ${i + 2}"
                    )
                )
            }
        }

        val summary = "Узлов XYZ: ${nodes.size} | Диаметров: ${diameters.size} | Уклонов: ${slopes.size}"
        return OcrResultData(builtSegments, nodes, slopes, diameters, summary)
    }
}
