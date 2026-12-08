package com.atanpa.app.viewmodel

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.ViewModel
import com.atanpa.app.canvas.RenderEngine
import com.atanpa.app.model.BrushStyle
import com.atanpa.app.model.DrawItem
import com.atanpa.app.model.Layer
import com.atanpa.app.model.ShapeItem
import com.atanpa.app.model.StrokeItem
import com.atanpa.app.model.TextItem
import com.atanpa.app.model.ToolMode
import kotlin.math.hypot

private data class EditorSnapshot(
    val layers: List<Layer>,
    val items: List<DrawItem>,
    val activeLayerId: Long,
)

class DrawingViewModel : ViewModel() {

    private var nextLayerId = 1L
    private var lastPoint: Offset? = null

    var layers by mutableStateOf(listOf(Layer(1L, "Layer 1")))
        private set
    var activeLayerId by mutableStateOf(1L)
        private set
    var items by mutableStateOf<List<DrawItem>>(emptyList())
        private set

    var tool by mutableStateOf(ToolMode.BRUSH)
    var color by mutableStateOf(0xFF212121.toInt())
    var brushWidth by mutableStateOf(8f)
    var canvasSize by mutableStateOf(IntSize.Zero)

    var inProgress by mutableStateOf<DrawItem?>(null)
        private set
    var pendingTextPosition by mutableStateOf<Offset?>(null)
        private set

    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

    private fun currentSnapshot(): EditorSnapshot =
        EditorSnapshot(layers = layers, items = items, activeLayerId = activeLayerId)

    private fun pushUndo() {
        undoStack.addLast(currentSnapshot())
        while (undoStack.size > 60) undoStack.removeFirst()
        redoStack.clear()
        updateHistoryState()
    }

    private fun updateHistoryState() {
        canUndo = undoStack.isNotEmpty()
        canRedo = redoStack.isNotEmpty()
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(currentSnapshot())
        restore(previous)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(currentSnapshot())
        restore(next)
    }

    private fun restore(snapshot: EditorSnapshot) {
        layers = snapshot.layers
        items = snapshot.items
        activeLayerId = snapshot.activeLayerId
        inProgress = null
        lastPoint = null
        updateHistoryState()
    }

    fun selectTool(mode: ToolMode) {
        tool = mode
        inProgress = null
        pendingTextPosition = null
    }

    private fun colorForTool(): Int =
        if (tool == ToolMode.ERASER) 0xFF000000.toInt() else color

    fun onGestureStart(point: Offset) {
        lastPoint = point
        val layer = layers.firstOrNull { it.id == activeLayerId } ?: return
        when (tool) {
            ToolMode.BRUSH, ToolMode.ERASER -> {
                inProgress = StrokeItem(
                    layerId = layer.id,
                    points = listOf(point),
                    style = BrushStyle(color = colorForTool(), width = brushWidth),
                    eraser = tool == ToolMode.ERASER,
                )
            }
            ToolMode.LINE, ToolMode.RECT, ToolMode.OVAL -> {
                inProgress = ShapeItem(
                    layerId = layer.id,
                    mode = tool,
                    start = point,
                    end = point,
                    style = BrushStyle(color, brushWidth),
                )
            }
            ToolMode.TEXT -> Unit
        }
    }

    fun onGestureMove(point: Offset) {
        val start = lastPoint ?: return
        when (val current = inProgress) {
            is StrokeItem -> {
                val dx = (point.x - start.x).toDouble()
                val dy = (point.y - start.y).toDouble()
                if (hypot(dx, dy) < 1.5) return
                lastPoint = point
                inProgress = StrokeItem(
                    layerId = current.layerId,
                    points = current.points + point,
                    style = current.style,
                    eraser = current.eraser,
                )
            }
            is ShapeItem -> {
                inProgress = current.copy(end = point)
            }
            else -> Unit
        }
    }

    fun onGestureEnd(point: Offset) {
        if (tool == ToolMode.TEXT) {
            pendingTextPosition = point
            inProgress = null
            lastPoint = null
            return
        }
        when (val current = inProgress) {
            is StrokeItem -> {
                val p = current.points.firstOrNull() ?: point
                if (current.points.size <= 1) {
                    commit(
                        StrokeItem(
                            layerId = current.layerId,
                            points = listOf(p, Offset(p.x + 0.5f, p.y + 0.5f)),
                            style = current.style,
                            eraser = current.eraser,
                        )
                    )
                } else {
                    commit(current)
                }
            }
            is ShapeItem -> {
                if (current.start != point) commit(current.copy(end = point))
            }
            else -> Unit
        }
        inProgress = null
        lastPoint = null
    }

    private fun commit(item: DrawItem) {
        pushUndo()
        items = items + item
    }

    fun confirmText(text: String) {
        val position = pendingTextPosition
        pendingTextPosition = null
        val trimmed = text.trim()
        if (position == null || trimmed.isEmpty()) return
        val layer = layers.firstOrNull { it.id == activeLayerId } ?: return
        commit(
            TextItem(
                layerId = layer.id,
                position = position,
                text = trimmed,
                color = colorForTool(),
                textSize = brushWidth * 4f + 16f,
            )
        )
    }

    fun cancelText() {
        pendingTextPosition = null
    }

    fun addLayer() {
        pushUndo()
        nextLayerId += 1
        val newLayer = Layer(id = nextLayerId, name = "Layer ${layers.size + 1}")
        layers = layers + newLayer
        activeLayerId = newLayer.id
    }

    fun deleteLayer(id: Long) {
        if (layers.size <= 1) return
        if (layers.none { it.id == id }) return
        pushUndo()
        layers = layers.filterNot { it.id == id }
        items = items.filterNot { it.layerId == id }
        if (activeLayerId == id) activeLayerId = layers.last().id
    }

    fun toggleLayerVisibility(id: Long) {
        layers = layers.map { if (it.id == id) it.copy(visible = !it.visible) else it }
    }

    fun setActiveLayer(id: Long) {
        if (layers.any { it.id == id }) activeLayerId = id
    }

    fun setLayerOpacity(id: Long, opacity: Float) {
        layers = layers.map {
            if (it.id == id) it.copy(opacity = opacity.coerceIn(0.1f, 1f)) else it
        }
    }

    fun moveLayer(id: Long, up: Boolean) {
        val index = layers.indexOfFirst { it.id == id }
        if (index < 0) return
        val target = if (up) index + 1 else index - 1
        if (target !in layers.indices) return
        val updated = layers.toMutableList()
        val layer = updated.removeAt(index)
        updated.add(target, layer)
        layers = updated
    }

    fun clearActiveLayer() {
        if (items.none { it.layerId == activeLayerId }) return
        pushUndo()
        items = items.filterNot { it.layerId == activeLayerId }
    }

    fun buildBitmap(): Bitmap? {
        val size = canvasSize
        if (size.width <= 0 || size.height <= 0) return null
        return try {
            val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            RenderEngine.render(
                canvas = canvas,
                width = size.width.toFloat(),
                height = size.height.toFloat(),
                layers = layers,
                items = items,
                preview = null,
                background = 0xFFFFFFFF.toInt(),
            )
            bitmap
        } catch (t: Throwable) {
            null
        }
    }
}
