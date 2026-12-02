package com.example.pipe3dbuilder

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
    var rotX by remember { mutableFloatStateOf(25f) }
    var rotY by remember { mutableFloatStateOf(-35f) }
    var zoom by remember { mutableFloatStateOf(0.18f) }
    var showWelds by remember { mutableStateOf(true) }
    var showAxes by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFFE2E8F0)).padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = showWelds, onCheckedChange = { showWelds = it })
                Text("Стыки", fontSize = 13.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Checkbox(checked = showAxes, onCheckedChange = { showAxes = it })
                Text("Оси XYZ", fontSize = 13.sp)
            }
            OutlinedButton(onClick = { rotX = 25f; rotY = -35f; zoom = 0.18f }) {
                Text("Сброс вида", fontSize = 12.sp)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        rotY += pan.x * 0.4f
                        rotX = (rotX - pan.y * 0.4f).coerceIn(-89f, 89f)
                        zoom = (zoom * gestureZoom).coerceIn(0.03f, 1.5f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val centerY = size.height / 2f
                val radX = Math.toRadians(rotX.toDouble()).toFloat()
                val radY = Math.toRadians(rotY.toDouble()).toFloat()

                fun project(p: Point3D): Offset {
                    val x1 = p.x * cos(radY) - p.z * sin(radY)
                    val z1 = p.x * sin(radY) + p.z * cos(radY)
                    val y2 = p.y * cos(radX) - z1 * sin(radX)
                    return Offset(centerX + x1 * zoom, centerY - y2 * zoom)
                }

                if (showAxes) {
                    val origin = project(Point3D(0f, 0f, 0f))
                    drawLine(Color.Red, origin, project(Point3D(500f, 0f, 0f)), strokeWidth = 3f)
                    drawLine(Color.Green, origin, project(Point3D(0f, 500f, 0f)), strokeWidth = 3f)
                    drawLine(Color.Cyan, origin, project(Point3D(0f, 0f, 500f)), strokeWidth = 3f)
                }

                var currentPos = Point3D(0f, 0f, 0f)
                for (seg in segments) {
                    val nextPos = Point3D(
                        currentPos.x + seg.direction.dx * seg.lengthMm,
                        currentPos.y + seg.direction.dy * seg.lengthMm,
                        currentPos.z + seg.direction.dz * seg.lengthMm
                    )
                    val pStart = project(currentPos)
                    val pEnd = project(nextPos)
                    val pipeColor = when (seg.elementType) {
                        ElementType.PIPE -> Color(0xFF38BDF8)
                        ElementType.ELBOW_90, ElementType.ELBOW_45 -> Color(0xFFF59E0B)
                        ElementType.VALVE -> Color(0xFFEF4444)
                        ElementType.FLANGE -> Color(0xFFA855F7)
                    }
                    val strokeThickness = (seg.diameterDn * zoom * 0.45f).coerceIn(6f, 45f)
                    drawLine(pipeColor, pStart, pEnd, strokeWidth = strokeThickness, cap = StrokeCap.Round)
                    if (showWelds) {
                        drawCircle(Color.White, radius = (strokeThickness / 2f) + 3f, center = pEnd)
                    }
                    currentPos = nextPos
                }
            }
            Text(
                text = "Вращайте 1 пальцем • Масштабируйте 2 пальцами • Участков: ${segments.size}",
                color = Color.LightGray,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
            )
        }
    }
}

@Composable
fun OcrScreen(
    detectedNumbers: List<String>,
    onNumbersDetected: (List<String>) -> Unit,
    onUseNumber: (String) -> Unit
) {
    val context = LocalContext.current
    var statusText by remember { mutableStateOf("Загрузите фото чертежа, чтобы распознать размеры") }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            statusText = "Распознавание текста на чертеже..."
            val stream = context.contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(stream)
            if (bitmap != null) {
                val image = InputImage.fromBitmap(bitmap, 0)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        val found = Regex("\\b\\d{2,5}\\b").findAll(visionText.text).map { it.value }.distinct().toList()
                        onNumbersDetected(found)
                        statusText = if (found.isEmpty()) "Числа не найдены." else "Найдено размеров: ${found.size}:"
                    }
                    .addOnFailureListener { statusText = "Ошибка: ${it.localizedMessage}" }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Распознавание размеров (Офлайн)", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(statusText, fontSize = 14.sp, color = Color.DarkGray)
        Button(onClick = { launcher.launch("image/*") }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Icon(Icons.Default.Image, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Выбрать фото чертежа из галереи")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(detectedNumbers) { num ->
                OutlinedButton(onClick = { onUseNumber(num) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Добавить участок длиной $num мм ->")
                }
            }
        }
    }
}

@Composable
fun TutorialScreen() {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Учебное пособие и подсказки", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        GuideCard("1. Чтение изометрии", "• Примите стрелку Севера за «Вперед (+Z)».\n• Вводите участки от стыка до стыка по порядку.")
        GuideCard("2. Диаметры (ГОСТ / EN)", "• DN 50 — 57 мм\n• DN 80 — 89 мм\n• DN 100 — 108 мм\n• DN 150 — 159 мм\n• DN 200 — 219 мм")
        GuideCard("3. Цвета в 3D", "• Синий — трубы\n• Оранжевый — отводы\n• Красный — задвижки\n• Белые точки — сварные стыки")
    }
}

@Composable
fun GuideCard(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF1565C0))
            Spacer(modifier = Modifier.height(6.dp))
            Text(body, fontSize = 14.sp)
        }
    }
}
