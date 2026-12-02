package com.example.pipe3dbuilder

import android.graphics.BitmapFactory
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Viewer3DScreen(segments: List<PipeSegment>) {
    var rotZ by remember { mutableFloatStateOf(-35f) }
    var rotX by remember { mutableFloatStateOf(25f) }
    var zoom by remember { mutableFloatStateOf(0.25f) }
    var showLabels by remember { mutableStateOf(true) }

    val textPaint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 28f
            isAntiAlias = true
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().background(Color(0xFFE2E8F0)).padding(6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = showLabels, onCheckedChange = { showLabels = it })
                Text("Размеры и узлы", fontSize = 13.sp)
            }
            OutlinedButton(onClick = { rotZ = -35f; rotX = 25f; zoom = 0.25f }) { Text("Сброс 3D", fontSize = 12.sp) }
        }
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xFF0B1120)).pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    rotZ = (rotZ + pan.x * 0.4f) % 360f
                    rotX = (rotX + pan.y * 0.4f).coerceIn(-89f, 89f)
                    zoom = (zoom * gestureZoom).coerceIn(0.01f, 3.0f)
                }
            }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val rz = Math.toRadians(rotZ.toDouble()).toFloat()
                val rx = Math.toRadians(rotX.toDouble()).toFloat()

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
                drawContext.canvas.nativeCanvas.drawText("+X", project(Point3D(420f, 0f, 0f)).x, project(Point3D(420f, 0f, 0f)).y, textPaint)
                drawContext.canvas.nativeCanvas.drawText("+Y", project(Point3D(0f, 420f, 0f)).x, project(Point3D(0f, 420f, 0f)).y, textPaint)
                drawContext.canvas.nativeCanvas.drawText("+Z", project(Point3D(0f, 0f, 420f)).x, project(Point3D(0f, 0f, 420f)).y, textPaint)

                for (seg in segments) {
                    val p1 = project(seg.start)
                    val p2 = project(seg.end)
                    val mainColor = when (seg.elementType) {
                        ElementType.PIPE -> Color(0xFF0284C7)
                        ElementType.ELBOW -> Color(0xFFD97706)
                        ElementType.TEE -> Color(0xFF9333EA)
                        ElementType.VALVE -> Color(0xFFDC2626)
                        ElementType.FLANGE -> Color(0xFF16A34A)
                    }
                    val highlight = Color.White.copy(alpha = 0.45f)
                    val r = (seg.diameterMm * zoom * 0.5f).coerceIn(5f, 60f)

                    drawLine(mainColor, p1, p2, strokeWidth = r * 2f, cap = StrokeCap.Round)
                    drawLine(highlight, p1, p2, strokeWidth = r * 0.5f, cap = StrokeCap.Round)
                    drawCircle(Color.Yellow, radius = (r * 0.4f).coerceAtLeast(5f), center = p2)

                    if (showLabels) {
                        val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                        drawContext.canvas.nativeCanvas.drawText("Ø${seg.diameterMm.toInt()} L=${seg.lengthMm.toInt()}", mid.x + 8f, mid.y - 8f, textPaint)
                    }
                }
            }
            Text("Оси: +Z Вверх, +X/+Y Горизонт | Элементов: ${segments.size}", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp))
        }
    }
}

@Composable
fun OcrScreen(onApplySegments: (List<PipeSegment>) -> Unit) {
    val context = LocalContext.current
    var status by remember { mutableStateOf("Выберите фото изометрического чертежа с координатами X/Y/Z и размерами") }
    var parsedData by remember { mutableStateOf<OcrResultData?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            status = "Анализ чертежа и построение 3D-геометрии..."
            val bitmap = BitmapFactory.decodeStream(context.contentResolver.openInputStream(uri))
            if (bitmap != null) {
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    .process(InputImage.fromBitmap(bitmap, 0))
                    .addOnSuccessListener { vision ->
                        val res = DrawingOcrParser.parseDrawingText(vision.text)
                        parsedData = res
                        status = if (res.autoSegments.isNotEmpty()) {
                            "Готово! Автоматически собрано участков: ${res.autoSegments.size}. (${res.rawSummary})"
                        } else {
                            "Распознано: ${res.rawSummary}. Добавьте недостающие точки вручную или нажмите применить."
                        }
                    }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Автоматическое построение 3D по фото чертежа", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(status, fontSize = 14.sp, color = Color.DarkGray)
        Button(onClick = { launcher.launch("image/*") }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Default.AutoFixHigh, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Загрузить чертеж и построить 3D")
        }
        parsedData?.let { data ->
            if (data.autoSegments.isNotEmpty()) {
                Button(onClick = { onApplySegments(data.autoSegments) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text("Открыть построенную 3D-модель (${data.autoSegments.size} уч.) ->")
                }
            }
        }
    }
}

@Composable
fun TutorialScreen() {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Учебное пособие по изометрии трубопроводов", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        GuideCard("1. Система координат на ваших чертежах", "• Ось +Z направлена строго вверх (высотные отметки).\n• Оси +X и +Y образуют горизонтальную плоскость.\n• Угол XY задается от 0° до 370° относительно оси +X.")
        GuideCard("2. Уклоны (4mm/m) и штриховые треугольники", "• Запись «4mm/m» означает уклон 4 мм на каждый метр длины.\n• Введите число 4 в поле «Уклон мм/м» — программа сама пересчитает перепад высоты по оси Z.")
        GuideCard("3. Тройники и врезки (DN 300X15)", "• Чтобы сделать ответвление от существующей трубы, посмотрите номер узла на чертеже и укажите его в поле «От узла №».")
    }
}

@Composable
fun GuideCard(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A))
            Spacer(modifier = Modifier.height(6.dp))
            Text(body, fontSize = 14.sp)
        }
    }
}
