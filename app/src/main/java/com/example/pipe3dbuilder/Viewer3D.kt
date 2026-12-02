package com.example.pipe3dbuilder

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Viewer3DScreen(segments: List<PipeSegment>) {
    var rotZ by remember { mutableFloatStateOf(-35f) }
    var rotX by remember { mutableFloatStateOf(25f) }
    var zoom by remember { mutableFloatStateOf(0.25f) }
    var showLabels by remember { mutableStateOf(true) }

    val textPaint = remember { Paint().apply { color = android.graphics.Color.WHITE; textSize = 26f; isAntiAlias = true } }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().background(Color(0xFFE2E8F0)).padding(6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = showLabels, onCheckedChange = { showLabels = it })
                Text("Размеры и узлы", fontSize = 13.sp)
            }
            OutlinedButton(onClick = { rotZ = -35f; rotX = 25f; zoom = 0.25f }) { Text("Сброс 3D", fontSize = 12.sp) }
        }
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0B1120)).pointerInput(Unit) {
            detectTransformGestures { _, pan, gestureZoom, _ ->
                rotZ = (rotZ + pan.x * 0.4f) % 360f
                rotX = (rotX + pan.y * 0.4f).coerceIn(-89f, 89f)
                zoom = (zoom * gestureZoom).coerceIn(0.01f, 3.0f)
            }
        }) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f; val cy = size.height / 2f
                val rz = Math.toRadians(rotZ.toDouble()).toFloat(); val rx = Math.toRadians(rotX.toDouble()).toFloat()
                fun project(p: Point3D): Offset {
                    val x1 = p.x * cos(rz) - p.y * sin(rz)
                    val y1 = p.x * sin(rz) + p.y * cos(rz)
                    val y2 = y1 * sin(rx) + p.z * cos(rx)
                    return Offset(cx + x1 * zoom, cy - y2 * zoom)
                }
                val o = project(Point3D(0f, 0f, 0f))
                drawLine(Color.Red, o, project(Point3D(400f, 0f, 0f)), 4f)
                drawLine(Color.Green, o, project(Point3D(0f, 400f, 0f)), 4f)
                drawLine(Color.Cyan, o, project(Point3D(0f, 0f, 400f)), 4f)

                for (seg in segments) {
                    val p1 = project(seg.start); val p2 = project(seg.end)
                    val col = when (seg.elementType) {
                        ElementType.PIPE -> Color(0xFF0284C7); ElementType.ELBOW -> Color(0xFFD97706)
                        ElementType.TEE -> Color(0xFF9333EA); ElementType.VALVE -> Color(0xFFDC2626); ElementType.FLANGE -> Color(0xFF16A34A)
                    }
                    val r = (seg.diameterMm * zoom * 0.5f).coerceIn(5f, 60f)
                    drawLine(col, p1, p2, strokeWidth = r * 2f, cap = StrokeCap.Round)
                    drawCircle(Color.Yellow, radius = (r * 0.4f).coerceAtLeast(5f), center = p2)
                    if (showLabels) {
                        val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                        drawContext.canvas.nativeCanvas.drawText("Ø${seg.diameterMm.toInt()} L=${seg.lengthMm.toInt()}", mid.x + 8f, mid.y - 8f, textPaint)
                    }
                }
            }
        }
    }
}
