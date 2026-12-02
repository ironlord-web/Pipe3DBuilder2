package com.example.pipe3dbuilder

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
fun OcrScreen(onApplySegments: (List<PipeSegment>) -> Unit) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var ocrData by remember { mutableStateOf<OcrResultData?>(null) }
    var status by remember { mutableStateOf("Загрузите фото чертежа для подсветки цифр и автосборки") }
    var selectedAzimuth by remember { mutableFloatStateOf(0f) }
    var selectedPitch by remember { mutableFloatStateOf(0f) }
    var interactiveList by remember { mutableStateOf<List<PipeSegment>>(emptyList()) }
    var imgScale by remember { mutableFloatStateOf(1f) }
    var imgOffset by remember { mutableStateOf(Offset.Zero) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val bmp = BitmapFactory.decodeStream(context.contentResolver.openInputStream(uri))
            bitmap = bmp
            imgScale = 1f; imgOffset = Offset.Zero
            if (bmp != null) {
                status = "Поиск координат XYZ и размеров..."
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    .process(InputImage.fromBitmap(bmp, 0))
                    .addOnSuccessListener { vision ->
                        val res = DrawingOcrParser.parseVisionText(vision)
                        ocrData = res
                        status = "${res.summary}. Нажмите на число ниже, чтобы добавить отрезок:"
                    }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { launcher.launch("image/*") }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.PhotoLibrary, null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Открыть чертёж")
            }
            if (interactiveList.isNotEmpty() || (ocrData?.autoSegments?.isNotEmpty() == true)) {
                Button(
                    onClick = { onApplySegments(interactiveList.ifEmpty { ocrData!!.autoSegments }) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                ) { Text("В 3D (${interactiveList.size.coerceAtLeast(ocrData?.autoSegments?.size ?: 0)})") }
            }
        }
        Text(status, fontSize = 12.sp, color = Color.DarkGray)

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("0° (+X)" to 0f, "90° (+Y)" to 90f, "180° (-X)" to 180f, "270° (-Y)" to 270f).forEach { (label, deg) ->
                FilterChip(selected = selectedAzimuth == deg && selectedPitch == 0f, onClick = { selectedAzimuth = deg; selectedPitch = 0f }, label = { Text(label, fontSize = 11.sp) })
            }
            FilterChip(selected = selectedPitch == 90f, onClick = { selectedPitch = 90f }, label = { Text("Вверх +Z", fontSize = 11.sp) })
        }

        ocrData?.let { data ->
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(data.tokens.filter { it.numericValue in 18f..10000f }) { token ->
                    SuggestionChip(
                        onClick = {
                            val start = interactiveList.lastOrNull()?.end ?: Point3D(0f, 0f, 0f)
                            val end = PipeGeometry.calculateEndPoint(start, token.numericValue, selectedAzimuth, selectedPitch, 0f)
                            val nextId = interactiveList.size + 1
                            interactiveList = interactiveList + PipeSegment(nextId, nextId - 1, nextId, start, end, 18f, selectedAzimuth, selectedPitch, 0f, ElementType.PIPE, "С чертежа")
                            status = "Добавлен отрезок L=${token.text} мм (всего: ${interactiveList.size})"
                        },
                        label = { Text("+ ${token.text} мм") }
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF1E293B)).pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
                imgScale = (imgScale * zoom).coerceIn(1f, 5f)
                imgOffset += pan
            }
        }) {
            bitmap?.let { bmp ->
                Box(modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = imgScale, scaleY = imgScale, translationX = imgOffset.x, translationY = imgOffset.y)) {
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val scaleX = size.width / bmp.width.toFloat()
                        val scaleY = size.height / bmp.height.toFloat()
                        val scale = minOf(scaleX, scaleY)
                        val offsetX = (size.width - bmp.width * scale) / 2f
                        val offsetY = (size.height - bmp.height * scale) / 2f
                        ocrData?.tokens?.forEach { t ->
                            drawRect(
                                color = Color(0xFF22C55E),
                                topLeft = Offset(offsetX + t.box.left * scale, offsetY + t.box.top * scale),
                                size = Size(t.box.width() * scale, t.box.height() * scale),
                                style = Stroke(width = 2f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TutorialScreen() {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Учебное пособие по чтению изометрии", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        GuideCard("1. Сборка по фото чертежа", "• Откройте чертёж: зелёными рамками подсветятся все найденные размеры.\n• Приблизьте нужный участок двумя пальцами, выберите направление (0°, 90°, 180°, 270° или +Z) и нажмите на чип с нужной длиной.")
        GuideCard("2. Координаты в столбик (X+, Y+, Z+)", "• На ваших чертежах координаты узлов стоят в столбик. Парсер автоматически связывает их, а второстепенные отступы и гипотенузы уклонов можно легко отфильтровать визуально.")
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
