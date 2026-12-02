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
            PipeSegment(1, 1500f, 100, Direction.EAST, ElementType.PIPE, "Вводной участок"),
            PipeSegment(2, 300f, 100, Direction.UP, ElementType.ELBOW_90, "Подъем на +1.2"),
            PipeSegment(3, 1200f, 100, Direction.UP, ElementType.PIPE),
            PipeSegment(4, 250f, 100, Direction.NORTH, ElementType.VALVE, "Задвижка"),
            PipeSegment(5, 2000f, 80, Direction.NORTH, ElementType.PIPE, "Магистраль DN80")
        )
    }
    var nextId by remember { mutableIntStateOf(6) }
    var detectedNumbers by remember { mutableStateOf<List<String>>(emptyList()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pipe3D: Чертежи и Трассы", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF1565C0), titleContentColor = Color.White)
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.List, null) }, label = { Text("Участки") })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.ViewInAr, null) }, label = { Text("3D Модель") })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.PhotoCamera, null) }, label = { Text("Фото OCR") })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Default.MenuBook, null) }, label = { Text("Пособие") })
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> SegmentsScreen(segments, { len, dn, dir, type, note -> segments.add(PipeSegment(nextId++, len, dn, dir, type, note)) }, { segments.remove(it) })
                1 -> Viewer3DScreen(segments)
                2 -> OcrScreen(detectedNumbers, { detectedNumbers = it }, { num ->
                    segments.add(PipeSegment(nextId++, num.toFloatOrNull() ?: 1000f, 100, Direction.EAST, ElementType.PIPE, "С фото"))
                    selectedTab = 0
                })
                3 -> TutorialScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentsScreen(segments: List<PipeSegment>, onAdd: (Float, Int, Direction, ElementType, String) -> Unit, onDelete: (PipeSegment) -> Unit) {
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
    val filteredSegments = segments.filter { (filterDn == "Все" || it.diameterDn.toString() == filterDn) && (filterType == null || it.elementType == filterType) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9))) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Добавить участок", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lengthInput, onValueChange = { lengthInput = it }, label = { Text("Длина (мм)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = dnInput, onValueChange = { dnInput = it }, label = { Text("DN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                ExposedDropdownMenuBox(expanded = dirExpanded, onExpandedChange = { dirExpanded = !dirExpanded }) {
                    OutlinedTextField(value = selectedDir.title, onValueChange = {}, readOnly = true, label = { Text("Направление") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dirExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = dirExpanded, onDismissRequest = { dirExpanded = false }) {
                        Direction.entries.forEach { dir -> DropdownMenuItem(text = { Text(dir.title) }, onClick = { selectedDir = dir; dirExpanded = false }) }
                    }
                }
                ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = !typeExpanded }) {
                    OutlinedTextField(value = selectedType.title, onValueChange = {}, readOnly = true, label = { Text("Элемент") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                        ElementType.entries.forEach { type -> DropdownMenuItem(text = { Text(type.title) }, onClick = { selectedType = type; typeExpanded = false }) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = noteInput, onValueChange = { noteInput = it }, label = { Text("Примечание") }, modifier = Modifier.weight(1f), singleLine = true)
                    Button(onClick = { onAdd(lengthInput.toFloatOrNull() ?: 500f, dnInput.toIntOrNull() ?: 100, selectedDir, selectedType, noteInput); noteInput = "" }, modifier = Modifier.height(56.dp)) {
                        Icon(Icons.Default.Add, null)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            availableDns.forEach { dn -> FilterChip(selected = filterDn == dn, onClick = { filterDn = dn }, label = { Text(if (dn == "Все") "Все DN" else "DN$dn") }) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = filterType == null, onClick = { filterType = null }, label = { Text("Все") })
            FilterChip(selected = filterType == ElementType.ELBOW_90, onClick = { filterType = if (filterType == ElementType.ELBOW_90) null else ElementType.ELBOW_90 }, label = { Text("Отводы") })
            FilterChip(selected = filterType == ElementType.VALVE, onClick = { filterType = if (filterType == ElementType.VALVE) null else ElementType.VALVE }, label = { Text("Арматура") })
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filteredSegments) { seg ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
                    Row(modifier = Modifier.padding(10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("#${seg.id} • ${seg.elementType.title} (DN${seg.diameterDn})", fontWeight = FontWeight.Bold)
                            Text("Длина: ${seg.lengthMm.toInt()} мм | ${seg.direction.title}", fontSize = 13.sp)
                            if (seg.note.isNotEmpty()) Text("Заметка: ${seg.note}", fontSize = 12.sp, color = Color(0xFF1565C0))
                        }
                        IconButton(onClick = { onDelete(seg) }) { Icon(Icons.Default.Delete, null, tint = Color.Red) }
                    }
                }
            }
        }
    }
}
