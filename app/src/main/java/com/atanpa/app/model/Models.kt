package com.atanpa.app.model

import android.graphics.Path
import androidx.compose.ui.geometry.Offset

enum class ToolMode { BRUSH, ERASER, LINE, RECT, OVAL, TEXT }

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
) : DrawItem {
    val path: Path = Path().apply {
        val first = points.firstOrNull() ?: return@apply
        moveTo(first.x, first.y)
        if (points.size == 1) {
            lineTo(first.x + 0.1f, first.y + 0.1f)
        } else {
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }
    }
}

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
