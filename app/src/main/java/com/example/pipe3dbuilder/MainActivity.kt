package com.example.pipe3dbuilder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
            PipeSegment(1, 0, 1, Point3D(0f, 0f, 0f), Point3D(837f, 0f, 0f), 18f, 0f, 0f, 4f, ElementType.PIPE, "Магистраль", "L=837, 4мм/м"),
            PipeSegment(2, 1, 2, Point3D(837f, 0f, 0f), Point3D(837f, 613f, 0f), 18f, 90f, 0f, 0f, ElementType.ELBOW, "Магистраль", "Поворот 90°"),
            PipeSegment(3, 1, 3, Point3D(837f, 0f, 0f), Point3D(837f, 0f, -500f), 25f, 0f, -90f, 0f, ElementType.TEE, "Врезка 1", "Опуск с тройника")
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pipe3D ISO (18-10000мм | 0-370°)", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F172A), titleContentColor = Color.White)
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.EditRoad, null) }, label = { Text("Трасса") })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.ViewInAr, null) }, label = { Text("3D Модель") })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.DocumentScanner, null) }, label = { Text("Фото->3D") })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Default.MenuBook, null) }, label = { Text("Пособие") })
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> SegmentsScreen(segments)
                1 -> Viewer3DScreen(segments)
                2 -> OcrScreen(onApplySegments = { newList ->
                    segments.clear()
                    segments.addAll(newList)
                    selectedTab = 1
                })
                3 -> TutorialScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentsScreen(segments: MutableList<PipeSegment>) {
    var lenStr by remember { mutableStateOf("500") }
    var dnStr by remember { mutableStateOf("18") }
    var azStr by remember { mutableStateOf("0") }
    var pitchStr by remember { mutableStateOf("0") }
    var slopeStr by remember { mutableStateOf("0") }
    var branchStr by remember { mutableStateOf("Основная") }
    var fromNodeId by remember { mutableIntStateOf(segments.lastOrNull()?.toNodeId ?: 0) }
    var selectedType by remember { mutableStateOf(ElementType.PIPE) }
    var typeExpanded by remember { mutableStateOf(false) }

    var filterBranch by remember { mutableStateOf("Все") }
    var minDnFilter by remember { mutableStateOf("18") }

    val branches = listOf("Все") + segments.map { it.branchName }.distinct()
    val minDn = minDnFilter.toFloatOrNull() ?: 18f
    val filtered = segments.filter { (filterBranch == "Все" || it.branchName == filterBranch) && it.diameterMm >= minDn }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9))) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = lenStr, onValueChange = { lenStr = it }, label = { Text("Длина (мм)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = dnStr, onValueChange = { dnStr = it }, label = { Text("Ø (18..10000)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = fromNodeId.toString(), onValueChange = { fromNodeId = it.toIntOrNull() ?: 0 }, label = { Text("От узла №") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.9f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = azStr, onValueChange = { azStr = it }, label = { Text("Угол XY (0-370°)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = pitchStr, onValueChange = { pitchStr = it }, label = { Text("Наклон Z (°)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = slopeStr, onValueChange = { slopeStr = it }, label = { Text("Уклон мм/м") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = branchStr, onValueChange = { branchStr = it }, label = { Text("Ветка") }, modifier = Modifier.weight(1f), singleLine = true)
                    ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = !typeExpanded }, modifier = Modifier.weight(1.2f)) {
                        OutlinedTextField(value = selectedType.title, onValueChange = {}, readOnly = true, label = { Text("Тип") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) }, modifier = Modifier.menuAnchor())
                        ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                            ElementType.entries.forEach { t -> DropdownMenuItem(text = { Text(t.title) }, onClick = { selectedType = t; typeExpanded = false }) }
                        }
                    }
                    Button(onClick = {
                        val l = (lenStr.toFloatOrNull() ?: 500f).coerceAtLeast(1f)
                        val dn = (dnStr.toFloatOrNull() ?: 18f).coerceIn(18f, 10000f)
                        val az = (azStr.toFloatOrNull() ?: 0f).coerceIn(0f, 370f)
                        val pitch = (pitchStr.toFloatOrNull() ?: 0f).coerceIn(-370f, 370f)
                        val slope = slopeStr.toFloatOrNull() ?: 0f
                        val startPt = if (fromNodeId == 0) Point3D(0f, 0f, 0f) else segments.find { it.toNodeId == fromNodeId }?.end ?: segments.lastOrNull()?.end ?: Point3D(0f, 0f, 0f)
                        val endPt = PipeGeometry.calculateEndPoint(startPt, l, az, pitch, slope)
                        val newId = (segments.maxOfOrNull { it.id } ?: 0) + 1
                        val newToNode = (segments.maxOfOrNull { it.toNodeId } ?: 0) + 1
                        segments.add(PipeSegment(newId, fromNodeId, newToNode, startPt, endPt, dn, az, pitch, slope, selectedType, branchStr.ifBlank { "Основная" }))
                        fromNodeId = newToNode
                    }, modifier = Modifier.height(54.dp)) { Icon(Icons.Default.Add, null) }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            branches.forEach { b -> FilterChip(selected = filterBranch == b, onClick = { filterBranch = b }, label = { Text(b, fontSize = 11.sp) }) }
            OutlinedTextField(value = minDnFilter, onValueChange = { minDnFilter = it }, label = { Text("Ø от") }, modifier = Modifier.width(80.dp), singleLine = true)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(filtered) { seg ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
                    Row(modifier = Modifier.padding(8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Узел ${seg.fromNodeId}->${seg.toNodeId} | ${seg.elementType.title} Ø${seg.diameterMm.toInt()}мм", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("L=${seg.lengthMm.toInt()}мм | Угол ${seg.azimuthDeg.toInt()}° | Наклон ${seg.pitchDeg.toInt()}° | Уклон ${seg.slopeMmPerM}мм/м", fontSize = 12.sp)
                                                IconButton(onClick = { segments.remove(seg) }) { Icon(Icons.Default.Delete, null, tint = Color.Red) }
                    }
                }
            }
        }
    }
}
    }

