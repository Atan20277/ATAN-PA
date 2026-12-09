package com.atanpa.app.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.AndroidViewModel
import com.atanpa.app.canvas.RenderEngine
import com.atanpa.app.data.BrushLibrary
import com.atanpa.app.data.BrushStore
import com.atanpa.app.data.ProjectStore
import com.atanpa.app.model.BrushPreset
import com.atanpa.app.model.BrushSpec
import com.atanpa.app.model.BrushStyle
import com.atanpa.app.model.CanvasPreset
import com.atanpa.app.model.DrawItem
import com.atanpa.app.model.Layer
import com.atanpa.app.model.LayerBlend
import com.atanpa.app.model.Project
import com.atanpa.app.model.ProjectSummary
import com.atanpa.app.model.ShapeItem
import com.atanpa.app.model.StrokeItem
import com.atanpa.app.model.SymmetryMode
import com.atanpa.app.model.TextItem
import com.atanpa.app.model.ToolMode
import com.atanpa.app.model.VisionMode
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class AppScreen { GALLERY, EDITOR }

private data class EditorSnapshot(
    val layers: List<Layer>,
    val items: List<DrawItem>,
    val activeLayerId: Long,
    val background: Int,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = ProjectStore(app)
    private val brushStore = BrushStore(app)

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
    private var smoothedPoint: Offset? = null
    private var inProgressBase: DrawItem? = null

    // ------------------------------------------------------------------ tools

    var tool by mutableStateOf(ToolMode.BRUSH)
    var color by mutableStateOf(0xFF212121.toInt())

    var brush by mutableStateOf(BrushLibrary.factory.first())
        private set
    var brushes by mutableStateOf<List<BrushSpec>>(BrushLibrary.factory)
        private set

    var brushWidth: Float
        get() = brush.size
        set(value) {
            useBrush(brush.copy(size = value.coerceIn(1f, 200f)))
        }

    val preset: BrushPreset
        get() = brush.preset

    var symmetry by mutableStateOf(SymmetryMode.NONE)
        private set
    var kaleidoscope by mutableStateOf(false)
        private set
    var vision by mutableStateOf(VisionMode.NORMAL)
        private set

    var inProgress by mutableStateOf<List<DrawItem>>(emptyList())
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

    // ---------------------------------------------------------- composite cache

    var compositeImage by mutableStateOf<ImageBitmap?>(null)
        private set
    var renderTick by mutableStateOf(0)
        private set
    private var compositeBitmap: Bitmap? = null

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

    init {
        refreshProjects()
        loadBrushes()
    }

    fun refreshProjects() {
        projects = store.list()
    }

    // ---------------------------------------------------------------- brushes

    fun loadBrushes() {
        brushes = BrushLibrary.factory + brushStore.list()
    }

    fun useBrush(spec: BrushSpec) {
        brush = spec.sanitized()
    }

    fun selectBrush(spec: BrushSpec) {
        useBrush(spec)
        tool = ToolMode.BRUSH
    }

    fun applyPreset(preset: BrushPreset) {
        selectBrush(BrushLibrary.byPreset(preset))
    }

    fun saveBrush(spec: BrushSpec): BrushSpec {
        val saved = spec.copy(
            id = brushStore.newId(),
            name = spec.name.trim().ifEmpty { "Custom Brush" },
        ).sanitized()
        brushStore.save(saved)
        loadBrushes()
        brush = saved
        return saved
    }

    fun importBrush(spec: BrushSpec): BrushSpec {
        val imported = spec.copy(id = brushStore.newId()).sanitized()
        brushStore.save(imported)
        loadBrushes()
        brush = imported
        return imported
    }

    fun exportBrushText(spec: BrushSpec): String = BrushStore.encode(spec.sanitized())

    fun deleteBrush(spec: BrushSpec) {
        brushStore.delete(spec.id)
        loadBrushes()
        if (brush.id == spec.id) brush = BrushLibrary.factory.first()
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
        symmetry = project.symmetry
        kaleidoscope = false
        vision = VisionMode.NORMAL

        undoStack.clear()
        redoStack.clear()
        updateHistory()
        inProgress = emptyList()
        inProgressBase = null
        pendingTextPosition = null
        lastPoint = null
        smoothedPoint = null
        tool = ToolMode.BRUSH
        viewportReady = false
        refreshComposite()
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
        symmetry = symmetry,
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
        inProgress = emptyList()
        inProgressBase = null
        lastPoint = null
        smoothedPoint = null
        updateHistory()
        refreshComposite()
    }

    // ---------------------------------------------------------------- drawing

    private fun colorForTool(): Int =
        if (tool == ToolMode.ERASER) 0xFF000000.toInt() else color

    fun beginStroke(point: Offset, pressure: Float) {
        lastPoint = point
        smoothedPoint = point
        val layer = layers.firstOrNull { it.id == activeLayerId } ?: return
        val normalizedPressure = pressure.coerceIn(0.05f, 1f)
        when (tool) {
            ToolMode.BRUSH, ToolMode.ERASER -> {
                inProgressBase = StrokeItem(
                    layerId = layer.id,
                    points = listOf(point),
                    style = BrushStyle(colorForTool(), brush.size),
                    eraser = tool == ToolMode.ERASER,
                    preset = brush.preset,
                    pressures = listOf(normalizedPressure),
                    speeds = listOf(0f),
                    brush = brush,
                )
            }
            ToolMode.LINE, ToolMode.RECT, ToolMode.OVAL -> {
                inProgressBase = ShapeItem(
                    layerId = layer.id,
                    mode = tool,
                    start = point,
                    end = point,
                    style = BrushStyle(color, brush.size),
                )
            }
            else -> {
                inProgressBase = null
            }
        }
        inProgress = inProgressBase?.let { expandSymmetry(it) } ?: emptyList()
    }

    fun moveStroke(rawPoint: Offset, pressure: Float) {
        val start = lastPoint ?: return
        when (val current = inProgressBase) {
            is StrokeItem -> {
                val smoothing = brush.smoothing.coerceIn(0f, 0.85f)
                val factor = (1f - smoothing).coerceIn(0.15f, 1f)
                val previous = smoothedPoint ?: rawPoint
                val point = previous + (rawPoint - previous) * factor
                smoothedPoint = point

                val distance = hypot(
                    (point.x - start.x).toDouble(),
                    (point.y - start.y).toDouble(),
                ).toFloat()
                if (distance < 1.2f) return
                if (current.points.size >= 6000) return
                lastPoint = point

                val speed = (distance / 40f).coerceIn(0f, 1f)
                val updated = StrokeItem(
                    layerId = current.layerId,
                    points = current.points + point,
                    style = current.style,
                    eraser = current.eraser,
                    preset = current.preset,
                    pressures = current.pressures + pressure.coerceIn(0.05f, 1f),
                    speeds = current.speeds + speed,
                    brush = current.brush,
                )
                inProgressBase = updated
                inProgress = expandSymmetry(updated)
            }
            is ShapeItem -> {
                val updated = current.copy(end = rawPoint)
                inProgressBase = updated
                inProgress = expandSymmetry(updated)
            }
            else -> Unit
        }
    }

    fun endStroke(point: Offset, pressure: Float) {
        val finished = when (val current = inProgressBase) {
            is StrokeItem -> {
                if (current.points.size <= 1) {
                    val first = current.points.firstOrNull() ?: point
                    current.copy(
                        points = listOf(first, Offset(first.x + 0.6f, first.y + 0.6f)),
                        pressures = listOf(
                            current.pressures.firstOrNull() ?: pressure,
                            current.pressures.firstOrNull() ?: pressure,
                        ),
                        speeds = listOf(0f, 0f),
                    )
                } else {
                    current
                }
            }
            is ShapeItem -> {
                if (current.start == point) null else current.copy(end = point)
            }
            else -> null
        }

        if (finished != null) {
            commitAll(expandSymmetry(finished))
        }
        inProgress = emptyList()
        inProgressBase = null
        lastPoint = null
        smoothedPoint = null
    }

    fun cancelStroke() {
        inProgress = emptyList()
        inProgressBase = null
        lastPoint = null
        smoothedPoint = null
    }

    private fun commitAll(newItems: List<DrawItem>) {
        if (newItems.isEmpty()) return
        pushUndo()
        items = items + newItems
        refreshComposite()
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
        commitAll(
            expandSymmetry(
                TextItem(
                    layerId = layer.id,
                    position = position,
                    text = trimmed,
                    color = color,
                    textSize = brush.size * 4f + 16f,
                )
            )
        )
    }

    fun cancelText() {
        pendingTextPosition = null
    }

    fun pickColorAt(point: Offset) {
        val cached = compositeBitmap
        if (cached != null && !cached.isRecycled) {
            val x = point.x.toInt().coerceIn(0, cached.width - 1)
            val y = point.y.toInt().coerceIn(0, cached.height - 1)
            color = cached.getPixel(x, y)
            return
        }
        val bitmap = buildBitmap(backgroundColor, 1f) ?: return
        val x = point.x.toInt().coerceIn(0, bitmap.width - 1)
        val y = point.y.toInt().coerceIn(0, bitmap.height - 1)
        color = bitmap.getPixel(x, y)
        bitmap.recycle()
    }

    // ---------------------------------------------------------------- symmetry

    fun applySymmetry(mode: SymmetryMode) {
        symmetry = mode
    }

    fun updateKaleidoscope(enabled: Boolean) {
        kaleidoscope = enabled
    }

    fun updateVision(mode: VisionMode) {
        vision = mode
    }

    private fun expandSymmetry(item: DrawItem): List<DrawItem> {
        if (symmetry == SymmetryMode.NONE) return listOf(item)
        val w = docWidth.toFloat()
        val h = docHeight.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val transforms = ArrayList<(Offset) -> Offset>()

        fun mirrorX(p: Offset) = Offset(w - p.x, p.y)
        fun mirrorY(p: Offset) = Offset(p.x, h - p.y)

        when (symmetry) {
            SymmetryMode.NONE -> transforms.add { p -> p }
            SymmetryMode.VERTICAL -> {
                transforms.add { p -> p }
                transforms.add { p -> mirrorX(p) }
            }
            SymmetryMode.HORIZONTAL -> {
                transforms.add { p -> p }
                transforms.add { p -> mirrorY(p) }
            }
            SymmetryMode.QUAD -> {
                transforms.add { p -> p }
                transforms.add { p -> mirrorX(p) }
                transforms.add { p -> mirrorY(p) }
                transforms.add { p -> mirrorY(mirrorX(p)) }
            }
            SymmetryMode.RADIAL6,
            SymmetryMode.RADIAL8,
            SymmetryMode.RADIAL12 -> {
                val copies = symmetry.copies
                for (index in 0 until copies) {
                    val angle = Math.toRadians(360.0 * index / copies)
                    transforms.add { p -> rotateAround(p, cx, cy, angle) }
                    if (kaleidoscope) {
                        transforms.add { p ->
                            rotateAround(mirrorX(p), cx, cy, angle)
                        }
                    }
                }
            }
        }

        return transforms.map { transform ->
            when (item) {
                is StrokeItem -> item.copy(points = item.points.map(transform))
                is ShapeItem -> item.copy(
                    start = transform(item.start),
                    end = transform(item.end),
                )
                is TextItem -> item.copy(position = transform(item.position))
            }
        }
    }

    private fun rotateAround(
        point: Offset,
        cx: Float,
        cy: Float,
        radians: Double,
    ): Offset {
        val dx = point.x - cx
        val dy = point.y - cy
        val c = cos(radians).toFloat()
        val s = sin(radians).toFloat()
        return Offset(
            cx + dx * c - dy * s,
            cy + dx * s + dy * c,
        )
    }

    // ----------------------------------------------------------------- layers

    fun setBackground(color: Int) {
        if (backgroundColor == color) return
        pushUndo()
        backgroundColor = color
        refreshComposite()
    }

    fun addLayer() {
        pushUndo()
        nextLayerId += 1
        val layer = Layer(nextLayerId, "Layer ${layers.size + 1}")
        layers = layers + layer
        activeLayerId = layer.id
        refreshComposite()
    }

    fun deleteLayer(id: Long) {
        if (layers.size <= 1) return
        if (layers.none { it.id == id }) return
        pushUndo()
        layers = layers.filterNot { it.id == id }
        items = items.filterNot { it.layerId == id }
        if (activeLayerId == id) activeLayerId = layers.last().id
        refreshComposite()
    }

    fun toggleLayerVisibility(id: Long) {
        layers = layers.map { if (it.id == id) it.copy(visible = !it.visible) else it }
        refreshComposite()
    }

    fun setActiveLayer(id: Long) {
        if (layers.any { it.id == id }) activeLayerId = id
    }

    fun setLayerOpacity(id: Long, opacity: Float) {
        layers = layers.map {
            if (it.id == id) it.copy(opacity = opacity.coerceIn(0.05f, 1f)) else it
        }
        refreshComposite()
    }

    fun setLayerBlend(id: Long, blend: LayerBlend) {
        layers = layers.map { if (it.id == id) it.copy(blend = blend) else it }
        refreshComposite()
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
        refreshComposite()
    }

    fun clearActiveLayer() {
        if (items.none { it.layerId == activeLayerId }) return
        pushUndo()
        items = items.filterNot { it.layerId == activeLayerId }
        refreshComposite()
    }

    // ---------------------------------------------------------- composite cache

    private fun refreshComposite() {
        val w = docWidth
        val h = docHeight
        if (w <= 0 || h <= 0) return
        val existing = compositeBitmap
        val target = if (existing == null || existing.width != w || existing.height != h) {
            existing?.recycle()
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
                compositeBitmap = it
            }
        } else {
            existing
        }
        try {
            val canvas = Canvas(target)
            canvas.drawColor(backgroundColor)
            RenderEngine.render(
                canvas = canvas,
                width = w.toFloat(),
                height = h.toFloat(),
                layers = layers,
                items = items,
                preview = emptyList(),
                background = null,
            )
            compositeImage = target.asImageBitmap()
            renderTick += 1
        } catch (t: Throwable) {
            // Keep the previous frame if rendering fails.
        }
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
