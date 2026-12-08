package com.atanpa.app.model

import androidx.compose.ui.geometry.Offset

enum class ToolMode { BRUSH, ERASER, LINE, RECT, OVAL, TEXT, PICKER }

enum class BrushPreset { PEN, PENCIL, MARKER, SOFT, NEON }

enum class CanvasPreset(val width: Int, val height: Int) {
    PORTRAIT(1080, 1920),
    SQUARE(1080, 1080),
    LANDSCAPE(1920, 1080),
}

data class BrushStyle(
    val color: Int,
    val width: Float,
)

data class Layer(
    val id: Long,
    val name: String,
    val visible: Boolean = true,
    val opacity: Float = 1f,
)

sealed interface DrawItem {
    val layerId: Long
}

class StrokeItem(
    override val layerId: Long,
    val points: List<Offset>,
    val style: BrushStyle,
    val eraser: Boolean,
    val preset: BrushPreset = BrushPreset.PEN,
    val pressures: List<Float> = emptyList(),
) : DrawItem

data class ShapeItem(
    override val layerId: Long,
    val mode: ToolMode,
    val start: Offset,
    val end: Offset,
    val style: BrushStyle,
) : DrawItem

data class TextItem(
    override val layerId: Long,
    val position: Offset,
    val text: String,
    val color: Int,
    val textSize: Float,
) : DrawItem

data class Project(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val background: Int,
    val layers: List<Layer>,
    val items: List<DrawItem>,
    val updatedAt: Long,
)

data class ProjectSummary(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val updatedAt: Long,
    val previewPath: String?,
)
