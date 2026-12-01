package com.example.pipe3dbuilder

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                PipeApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PipeApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    val segments = remember {
        mutableStateListOf(
            PipeSegment(1, 1500f, 100, Direction.EAST, ElementType.PIPE, "Вводной участок"),
            PipeSegment(2, 300f, 100, Direction.UP, ElementType.ELBOW_90, "Подъем на отметку +1.2"),
            PipeSegment(3, 1200f, 100, Direction.UP, ElementType.PIPE),
            PipeSegment(4, 250f, 100, Direction.NORTH, ElementType.VALVE, "Отсечная задвижка"),
            PipeSegment(5, 2000f, 80, Direction.NORTH, ElementType.PIPE, "Магистраль DN80")
        )
    }
    var nextId by remember { mutableIntStateOf(6) }
    var detectedNumbers by remember { mutableStateOf<List<String>>(emptyList()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pipe3D: Чертежи и Трассы", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1565C0),
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    label = { Text("Участки") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.ViewInAr, contentDescription = null) },
                    label = { Text("3D Модель") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.PhotoCamera, contentDescription = null) },
                    label = { Text("Фото OCR") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                    label = { Text("Пособие") }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> SegmentsScreen(
                    segments = segments,
                    onAdd = { len, dn, dir, type, note ->
                        segments.add(PipeSegment(nextId++, len, dn, dir, type, note))
                    },
                    onDelete = { seg -> segments.remove(seg) }
                )
                1 -> Viewer3DScreen(segments = segments)
                2 -> OcrScreen(
                    detectedNumbers = detectedNumbers,
                    onNumbersDetected = { detectedNumbers = it },
                    onUseNumber = { num ->
                        val len = num.toFloatOrNull() ?: 1000f
                        segments.add(PipeSegment(nextId++, len, 100, Direction.EAST, ElementType.PIPE, "С фото чертежа"))
                        selectedTab = 0
                    }
                )
                3 -> TutorialScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentsScreen(
    segments: List<PipeSegment>,
    onAdd: (Float, Int, Direction, ElementType, String) -> Unit,
    onDelete: (PipeSegment) -> Unit
) {
    var lengthInput by remember { mutableStateOf("1000") }
    var dnInput by remember { mutableStateOf("100") }
    var noteInput by remember { mutableStateOf("") }
    var selectedDir by remember { mutableStateOf(Direction.EAST) }
    var selectedType by remember { mutableStateOf(ElementType.PIPE) }

    var filterDn by remember { mutableStateOf("Все") }
    var filterType by remember { mutableStateOf<ElementType?>(null) }

    var dirExpanded by remember { mutableStateOf(false) }
    var typeExpanded by remember { mutableStateOf(false) }

    val availableDns = listOf("Все") + segments.map { it.diameterDn.toString() }.distinct()
    val filteredSegments = segments.filter { seg ->
        (filterDn == "Все" || seg.diameterDn.toString() == filterDn) &&
                (filterType == null || seg.elementType == filterType)
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Добавить участок трубопровода", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lengthInput,
                        onValueChange = { lengthInput = it },
                        label = { Text("Длина (мм)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dnInput,
                        onValueChange = { dnInput = it },
                        label = { Text("Диаметр DN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                ExposedDropdownMenuBox(expanded = dirExpanded, onExpandedChange = { dirExpanded = !dirExpanded }) {
                    OutlinedTextField(
                        value = selectedDir.title,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Направление трассы") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dirExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = dirExpanded, onDismissRequest = { dirExpanded = false }) {
                        Direction.entries.forEach { dir ->
                            DropdownMenuItem(
                                text = { Text(dir.title) },
                                onClick = { selectedDir = dir; dirExpanded = false }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = !typeExpanded }) {
                    OutlinedTextField(
                        value = selectedType.title,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Тип элемента") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                        ElementType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.title) },
                                onClick = { selectedType = type; typeExpanded = false }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
