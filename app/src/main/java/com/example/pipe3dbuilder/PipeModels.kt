package com.example.pipe3dbuilder

import kotlin.math.cos
import kotlin.math.sin

enum class ElementType(val title: String) {
    PIPE("Труба прямая"),
    ELBOW("Отвод (любой угол)"),
    TEE("Тройник / Врезка"),
    VALVE("Арматура / Задвижка"),
    FLANGE("Фланец / Стык")
}

data class Point3D(val x: Float, val y: Float, val z: Float)

data class PipeSegment(
    val id: Int,
    val fromNodeId: Int,
    val toNodeId: Int,
    val start: Point3D,
    val end: Point3D,
    val diameterMm: Float,
    val azimuthDeg: Float,
    val pitchDeg: Float,
    val slopeMmPerM: Float,
    val elementType: ElementType,
    val branchName: String = "Основная",
    val note: String = ""
) {
    val lengthMm: Float
        get() {
            val dx = end.x - start.x
            val dy = end.y - start.y
            val dz = end.z - start.z
            return kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
        }
}

object PipeGeometry {
    fun calculateEndPoint(
        start: Point3D,
        lengthMm: Float,
        azimuthDeg: Float,
        pitchDeg: Float,
        slopeMmPerM: Float
    ): Point3D {
        val azRad = Math.toRadians(azimuthDeg.toDouble())
        val pitchRad = Math.toRadians(pitchDeg.toDouble())
        val horizLen = lengthMm * cos(pitchRad).toFloat()
        val dx = horizLen * cos(azRad).toFloat()
        val dy = horizLen * sin(azRad).toFloat()
        val slopeDz = (horizLen / 1000f) * slopeMmPerM
        val dz = (lengthMm * sin(pitchRad).toFloat()) + slopeDz
        return Point3D(start.x + dx, start.y + dy, start.z + dz)
    }
}
