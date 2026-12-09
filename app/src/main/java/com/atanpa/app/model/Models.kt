package com.atanpa.app.model

import androidx.compose.ui.geometry.Offset

enum class ToolMode { BRUSH, ERASER, LINE, RECT, OVAL, TEXT, PICKER }

enum class BrushPreset {
    PEN,
    PENCIL,
    MARKER,
    SOFT,
    NEON,
    WATERCOLOR,
    OIL,
    CHARCOAL,
    PASTEL,
    INK,
}

enum class CanvasPreset(val width: Int, val height: Int) {
    PORTRAIT(1080, 1920),
    SQUARE(1080, 1080),
    LANDSCAPE(1920, 1080),
}

enum class GrainType { NONE, PAPER, CANVAS, NOISE, SPRAY }

enum class SymmetryMode(val copies: Int) {
    NONE(1),
    VERTICAL(2),
    HORIZONTAL(2),
    QUAD(4),
    RADIAL6(6),
    RADIAL8(8),
    RADIAL12(12),
}

enum class LayerBlend { NORMAL, MULTIPLY, SCREEN, OVERLAY, DARKEN, LIGHTEN, ADD }

enum class VisionMode { NORMAL, PROTANOPIA, DEUTERANOPIA, TRITANOPIA }

data class BrushStyle(
    val color: Int,
    val width: Float,
)

data class Layer(
    val id: Long,
    val name: String,
    val visible: Boolean = true,
    val opacity: Float = 1f,
    val blend: LayerBlend = LayerBlend.NORMAL,
)

sealed interface DrawItem {
    val layerId: Long
}

data class StrokeItem(
    override val layerId: Long,
    val points: List<Offset>,
    val style: BrushStyle,
    val eraser: Boolean,
    val preset: BrushPreset = BrushPreset.PEN,
    val pressures: List<Float> = emptyList(),
    val speeds: List<Float> = emptyList(),
    val brush: BrushSpec? = null,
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
    val symmetry: SymmetryMode = SymmetryMode.NONE,
)

data class ProjectSummary(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val updatedAt: Long,
    val previewPath: String?,
)
