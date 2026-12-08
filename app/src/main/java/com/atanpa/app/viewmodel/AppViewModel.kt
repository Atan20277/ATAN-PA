package com.atanpa.app.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.AndroidViewModel
import com.atanpa.app.canvas.RenderEngine
import com.atanpa.app.data.ProjectStore
import com.atanpa.app.model.BrushPreset
import com.atanpa.app.model.BrushStyle
import com.atanpa.app.model.CanvasPreset
import com.atanpa.app.model.DrawItem
import com.atanpa.app.model.Layer
import com.atanpa.app.model.Project
import com.atanpa.app.model.ProjectSummary
import com.atanpa.app.model.ShapeItem
import com.atanpa.app.model.StrokeItem
import com.atanpa.app.model.TextItem
import com.atanpa.app.model.ToolMode
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class AppScreen { GALLERY, EDITOR }

private data class EditorSnapshot(
    val layers: List<Layer>,
    val items: List<DrawItem>,
    val activeLayerId: Long,
    val background: Int,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = ProjectStore(app)

    var screen by mutableStateOf(AppScreen.GALLERY)
        private set
    var projects by mutableStateOf<List<ProjectSummary>>(emptyList())
        private set

    var projectId by mutableStateOf<String?>(null)
        private set
    var projectName by mutableStateOf("")
        private set
    var docWidth by mutableStateOf(1080)
        private set
    var docHeight by mutableStateOf(1920)
        private set
    var backgroundColor by mutableStateOf(0xFFFFFFFF.toInt())
        private set

    var layers by mutableStateOf(listOf(Layer(1L, "Layer 1")))
        private set
    var activeLayerId by mutableStateOf(1L)
        private set
    var items by mutableStateOf<List<DrawItem>>(emptyList())
        private set

    private var nextLayerId = 1L
    private var lastPoint: Offset? = null

    var tool by mutableStateOf(ToolMode.BRUSH)
    var preset by mutableStateOf(BrushPreset.PEN)
    var color by mutableStateOf(0xFF212121.toInt())
    var brushWidth by mutableStateOf(10f)

    var inProgress by mutableStateOf<DrawItem?>(null)
        private set
    var pendingTextPosition by mutableStateOf<Offset?>(null)
        private set

    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    var viewportSize by mutableStateOf(IntSize.Zero)
        private set
    var scale by mutableStateOf(0.5f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set
    private var viewportReady = false

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

    init {
        refreshProjects()
    }

    fun refreshProjects() {
        projects = store.list()
    }

    // ---------------------------------------------------------------- gallery

    fun newProject(name: String, canvasPreset: CanvasPreset, background: Int) {
        val id = store.newId()
        val baseLayer = Layer(1L, "Layer 1")
        val project = Project(
            id = id,
            name = name.trim().ifEmpty { "Artwork" },
            width = canvasPreset.width,
            height = canvasPreset.height,
            background = background,
            layers = listOf(baseLayer),
            items = emptyList(),
            updatedAt = System.currentTimeMillis(),
        )
        store.save(project, makePreview = true)
        applyProject(project)
        screen = AppScreen.EDITOR
        refreshProjects()
    }

    fun openProject(id: String) {
        val project = store.load(id) ?: return
        applyProject(project)
        screen = AppScreen.EDITOR
    }

    fun deleteProject(id: String) {
        store.delete(id)
        if (projectId == id) projectId = null
        refreshProjects()
    }

    fun duplicateProject(id: String) {
        store.duplicate(id)
        refreshProjects()
    }

    private fun applyProject(project: Project) {
        projectId = project.id
        projectName = project.name
        docWidth = project.width
        docHeight = project.height
        backgroundColor = project.background
        layers = project.layers.ifEmpty { listOf(Layer(1L, "Layer 1")) }
        items = project.items
        activeLayerId = layers.last().id
        nextLayerId = (layers.maxOfOrNull { it.id } ?: 0L) + 1L

        undoStack.clear()
        redoStack.clear()
        updateHistory()
        inProgress = null
        pendingTextPosition = null
        lastPoint = null
        tool = ToolMode.BRUSH
        viewportReady = false
    }

    fun backToGallery() {
        saveCurrent(makePreview = true)
        screen = AppScreen.GALLERY
        refreshProjects()
    }

    fun saveCurrent(makePreview: Boolean) {
        val id = projectId ?: return
        val project = currentProject(id)
        store.save(project, makePreview)
        if (makePreview) refreshProjects()
    }

    private fun currentProject(id: String): Project = Project(
        id = id,
        name = projectName,
        width = docWidth,
        height = docHeight,
        background = backgroundColor,
        layers = layers,
        items = items,
        updatedAt = System.currentTimeMillis(),
    )

    // --------------------------------------------------------------- viewport

    fun onViewportChanged(size: IntSize) {
        if (size.width <= 0 || size.height <= 0) return
        viewportSize = size
        if (!viewportReady) fitToScreen()
    }

    fun fitToScreen() {
        val view = viewportSize
        if (view.width <= 0 || view.height <= 0) return
        val fitted = min(
            view.width / docWidth.toFloat(),
            view.height / docHeight.toFloat(),
        ) * 0.9f
        scale = fitted.coerceIn(0.02f, 12f)
        offset = Offset(
            (view.width - docWidth * scale) / 2f,
            (view.height - docHeight * scale) / 2f,
        )
        viewportReady = true
    }

    fun panBy(delta: Offset) {
        offset += delta
    }

    fun zoomBy(factor: Float, focus: Offset) {
        val target = (scale * factor).coerceIn(0.02f, 12f)
        val real = target / scale
        offset = focus - (focus - offset) * real
        scale = target
    }

    fun zoomIn() {
        zoomBy(1.25f, Offset(viewportSize.width / 2f, viewportSize.height / 2f))
    }

    fun zoomOut() {
        zoomBy(1f / 1.25f, Offset(viewportSize.width / 2f, viewportSize.height / 2f))
    }

    fun toDoc(point: Offset): Offset = (point - offset) / scale

    // ---------------------------------------------------------------- history

    private fun snapshot() = EditorSnapshot(layers, items, activeLayerId, backgroundColor)

    private fun pushUndo() {
        undoStack.addLast(snapshot())
        while (undoStack.size > 60) undoStack.removeFirst()
        redoStack.clear()
        updateHistory()
    }

    private fun updateHistory() {
        canUndo = undoStack.isNotEmpty()
        canRedo = redoStack.isNotEmpty()
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(snapshot())
        restore(previous)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(snapshot())
        restore(next)
    }

    private fun restore(snapshot: EditorSnapshot) {
        layers = snapshot.layers
        items = snapshot.items
        activeLayerId = snapshot.activeLayerId
        backgroundColor = snapshot.background
        inProgress = null
        lastPoint = null
        updateHistory()
    }

    // ---------------------------------------------------------------- drawing

    private fun colorForTool(): Int =
        if (tool == ToolMode.ERASER) 0xFF000000.toInt() else color

    fun beginStroke(point: Offset, pressure: Float) {
        lastPoint = point
        val layer = layers.firstOrNull { it.id == activeLayerId } ?: return
        when (tool) {
            ToolMode.BRUSH, ToolMode.ERASER -> {
                inProgress = StrokeItem(
                    layerId = layer.id,
                    points = listOf(point),
                    style = BrushStyle(colorForTool(), brushWidth),
                    eraser = tool == ToolMode.ERASER,
                    preset = preset,
                    pressures = listOf(pressure.coerceIn(0.08f, 1f)),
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
            else -> Unit
        }
    }

    fun moveStroke(point: Offset, pressure: Float) {
        val start = lastPoint ?: return
        when (val current = inProgress) {
            is StrokeItem -> {
                val distance = hypot(
                    (point.x - start.x).toDouble(),
                    (point.y - start.y).toDouble(),
                )
                if (distance < 1.5) return
                lastPoint = point
                inProgress = StrokeItem(
                    layerId = current.layerId,
                    points = current.points + point,
                    style = current.style,
                    eraser = current.eraser,
                    preset = current.preset,
                    pressures = current.pressures + pressure.coerceIn(0.08f, 1f),
                )
            }
            is ShapeItem -> {
                inProgress = current.copy(end = point)
            }
            else -> Unit
        }
    }

    fun endStroke(point: Offset, pressure: Float) {
        when (val current = inProgress) {
            is StrokeItem -> {
                val first = current.points.firstOrNull() ?: point
                if (current.points.size <= 1) {
                    commit(
                        StrokeItem(
                            layerId = current.layerId,
                            points = listOf(first, Offset(first.x + 0.5f, first.y + 0.5f)),
                            style = current.style,
                            eraser = current.eraser,
                            preset = current.preset,
                            pressures = listOf(
                                current.pressures.firstOrNull() ?: pressure,
                                current.pressures.firstOrNull() ?: pressure,
                            ),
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

    fun cancelStroke() {
        inProgress = null
        lastPoint = null
    }

    private fun commit(item: DrawItem) {
        pushUndo()
        items = items + item
    }

    fun openTextAt(point: Offset) {
        pendingTextPosition = point
    }

    fun confirmText(text: String) {
        val position = pendingTextPosition ?: return
        pendingTextPosition = null
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val layer = layers.firstOrNull { it.id == activeLayerId } ?: return
        commit(
            TextItem(
                layerId = layer.id,
                position = position,
                text = trimmed,
                color = color,
                textSize = brushWidth * 4f + 16f,
            )
        )
    }

    fun cancelText() {
        pendingTextPosition = null
    }

    fun pickColorAt(point: Offset) {
        val bitmap = buildBitmap(backgroundColor, 1f) ?: return
        val x = point.x.toInt().coerceIn(0, bitmap.width - 1)
        val y = point.y.toInt().coerceIn(0, bitmap.height - 1)
        color = bitmap.getPixel(x, y)
        bitmap.recycle()
    }

    // ----------------------------------------------------------------- layers

    fun addLayer() {
        pushUndo()
        nextLayerId += 1
        val layer = Layer(nextLayerId, "Layer ${layers.size + 1}")
        layers = layers + layer
        activeLayerId = layer.id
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

    // ----------------------------------------------------------------- export

    fun buildBitmap(background: Int?, scaleFactor: Float): Bitmap? {
        if (docWidth <= 0 || docHeight <= 0) return null
        return try {
            val w = max(1, (docWidth * scaleFactor).toInt())
            val h = max(1, (docHeight * scaleFactor).toInt())
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.scale(w / docWidth.toFloat(), h / docHeight.toFloat())
            RenderEngine.render(
                canvas = canvas,
                width = docWidth.toFloat(),
                height = docHeight.toFloat(),
                layers = layers,
                items = items,
                preview = null,
                background = background,
            )
            bitmap
        } catch (t: Throwable) {
            null
        }
    }
}
