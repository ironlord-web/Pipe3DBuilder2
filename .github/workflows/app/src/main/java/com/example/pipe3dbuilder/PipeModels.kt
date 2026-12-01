package com.example.pipe3dbuilder

enum class Direction(val title: String, val dx: Float, val dy: Float, val dz: Float) {
    NORTH("Вперед (+Z / Север)", 0f, 0f, 1f),
    SOUTH("Назад (-Z / Юг)", 0f, 0f, -1f),
    EAST("Вправо (+X / Восток)", 1f, 0f, 0f),
    WEST("Влево (-X / Запад)", -1f, 0f, 0f),
    UP("Вверх (+Y)", 0f, 1f, 0f),
    DOWN("Вниз (-Y)", 0f, -1f, 0f),
    DIAG_NE_45("Отвод 45° Вперед-Вправо", 0.707f, 0f, 0.707f),
    DIAG_UP_45("Отвод 45° Вверх-Вперед", 0f, 0.707f, 0.707f)
}

enum class ElementType(val title: String) {
    PIPE("Прямая труба"),
    ELBOW_90("Отвод 90°"),
    ELBOW_45("Отвод 45°"),
    FLANGE("Фланцевое соединение"),
    VALVE("Задвижка / Клапан")
}

data class PipeSegment(
    val id: Int,
    val lengthMm: Float,
    val diameterDn: Int,
    val direction: Direction,
    val elementType: ElementType,
    val note: String = ""
)

data class Point3D(val x: Float, val y: Float, val z: Float)
