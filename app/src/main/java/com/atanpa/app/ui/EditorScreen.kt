package com.atanpa.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LineWeight
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.atanpa.app.R
import com.atanpa.app.canvas.RenderEngine
import com.atanpa.app.model.LayerBlend
import com.atanpa.app.model.SymmetryMode
import com.atanpa.app.model.ToolMode
import com.atanpa.app.model.VisionMode
import com.atanpa.app.ui.components.GlassBackground
import com.atanpa.app.ui.components.GlassIconButton
import com.atanpa.app.ui.components.GlassPanel
import com.atanpa.app.ui.theme.GlassColors
import com.atanpa.app.viewmodel.AppViewModel
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun EditorScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var showColor by remember { mutableStateOf(false) }
    var showSize by remember { mutableStateOf(false) }
    var showLayers by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var showBrushes by remember { mutableStateOf(false) }
    var showCanvas by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                vm.saveCurrent(makePreview = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler { vm.backToGallery() }

    LaunchedEffect(vm.projectId) {
        vm.onViewportChanged(vm.viewportSize)
    }

    val pendingText = vm.pendingTextPosition
    if (pendingText != null) {
        var value by remember(pendingText) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { vm.cancelText() },
            title = { Text(stringResource(R.string.text_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(stringResource(R.string.text_hint)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.confirmText(value) }) {
                    Text(stringResource(R.string.add))
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.cancelText() }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    Box(Modifier.fillMaxSize()) {
        GlassBackground()
        EditorCanvas(vm = vm, modifier = Modifier.fillMaxSize())

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = Icons.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                onClick = { vm.backToGallery() },
            )
            Spacer(Modifier.width(8.dp))
            GlassPanel(Modifier.weight(1f)) {
                Text(
                    text = vm.projectName.ifBlank { stringResource(R.string.untitled) },
                    color = GlassColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = Icons.Rounded.Undo,
                contentDescription = stringResource(R.string.undo),
                onClick = { vm.undo() },
                enabled = vm.canUndo,
            )
            Spacer(Modifier.width(6.dp))
            GlassIconButton(
                icon = Icons.Rounded.Redo,
                contentDescription = stringResource(R.string.redo),
                onClick = { vm.redo() },
                enabled = vm.canRedo,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.zoom_in),
                onClick = { vm.zoomIn() },
            )
            GlassIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = stringResource(R.string.zoom_out),
                onClick = { vm.zoomOut() },
            )
            GlassIconButton(
                icon = Icons.Rounded.FitScreen,
                contentDescription = stringResource(R.string.fit_screen),
                onClick = { vm.fitToScreen() },
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            GlassPanel(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconButton(
                        icon = Icons.Rounded.Brush,
                        contentDescription = stringResource(R.string.brush),
                        onClick = { vm.tool = ToolMode.BRUSH },
                        selected = vm.tool == ToolMode.BRUSH,
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.CleaningServices,
                        contentDescription = stringResource(R.string.eraser),
                        onClick = { vm.tool = ToolMode.ERASER },
                        selected = vm.tool == ToolMode.ERASER,
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.HorizontalRule,
                        contentDescription = stringResource(R.string.line),
                        onClick = { vm.tool = ToolMode.LINE },
                        selected = vm.tool == ToolMode.LINE,
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.CropSquare,
                        contentDescription = stringResource(R.string.rect),
                        onClick = { vm.tool = ToolMode.RECT },
                        selected = vm.tool == ToolMode.RECT,
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Circle,
                        contentDescription = stringResource(R.string.oval),
                        onClick = { vm.tool = ToolMode.OVAL },
                        selected = vm.tool == ToolMode.OVAL,
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.TextFields,
                        contentDescription = stringResource(R.string.text),
                        onClick = { vm.tool = ToolMode.TEXT },
                        selected = vm.tool == ToolMode.TEXT,
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Colorize,
                        contentDescription = stringResource(R.string.picker),
                        onClick = { vm.tool = ToolMode.PICKER },
                        selected = vm.tool == ToolMode.PICKER,
                    )

                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .width(1.dp)
                            .height(28.dp)
                            .background(GlassColors.GlassStroke)
                    )

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(vm.color))
                            .border(2.dp, GlassColors.GlassStroke, CircleShape)
                            .clickable { showColor = true },
                    )

                    GlassIconButton(
                        icon = Icons.Rounded.LineWeight,
                        contentDescription = stringResource(R.string.size),
                        onClick = { showSize = true },
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.brush_studio),
                        onClick = { showBrushes = true },
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.GridOn,
                        contentDescription = stringResource(R.string.canvas_settings),
                        onClick = { showCanvas = true },
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Layers,
                        contentDescription = stringResource(R.string.layers),
                        onClick = { showLayers = true },
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.IosShare,
                        contentDescription = stringResource(R.string.export),
                        onClick = { showExport = true },
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 110.dp),
        )
    }

    if (showColor) ColorSheet(vm = vm, onDismiss = { showColor = false })
    if (showSize) SizeSheet(vm = vm, onDismiss = { showSize = false })
    if (showBrushes) {
        BrushStudioSheet(
            vm = vm,
            onDismiss = { showBrushes = false },
            onMessage = { message ->
                scope.launch { snackbar.showSnackbar(message) }
            },
        )
    }
    if (showCanvas) CanvasSheet(vm = vm, onDismiss = { showCanvas = false })
    if (showLayers) LayersSheet(vm = vm, onDismiss = { showLayers = false })
    if (showExport) {
        ExportSheet(
            vm = vm,
            onDismiss = { showExport = false },
            onMessage = { message ->
                scope.launch { snackbar.showSnackbar(message) }
            },
        )
    }
}

@Composable
private fun EditorCanvas(vm: AppViewModel, modifier: Modifier = Modifier) {
    val visionFilter = remember(vm.vision) {
        if (vm.vision == VisionMode.NORMAL) {
            null
        } else {
            ColorFilter.colorMatrix(visionMatrix(vm.vision))
        }
    }
    Canvas(
        modifier = modifier
            .onSizeChanged { vm.onViewportChanged(it) }
            .pointerInput(vm.tool) {
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false)

                    if (vm.tool == ToolMode.PICKER) {
                        vm.pickColorAt(vm.toDoc(first.position))
                        first.consume()
                        return@awaitEachGesture
                    }
                    if (vm.tool == ToolMode.TEXT) {
                        vm.openTextAt(vm.toDoc(first.position))
                        first.consume()
                        return@awaitEachGesture
                    }

                    var transforming = false
                    var lastCentroid: Offset? = null
                    var lastDistance = 0f
                    var lastPosition = first.position
                    vm.beginStroke(vm.toDoc(first.position), first.pressure)
                    first.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size >= 2) {
                            if (!transforming) {
                                vm.cancelStroke()
                                transforming = true
                                lastCentroid = null
                            }
                            val a = pressed[0].position
                            val b = pressed[1].position
                            val centroid = (a + b) / 2f
                            val distance = (a - b).getDistance()
                            val previous = lastCentroid
                            if (previous != null && lastDistance > 0f) {
                                vm.panBy(centroid - previous)
                                vm.zoomBy(distance / lastDistance, centroid)
                            }
                            lastCentroid = centroid
                            lastDistance = distance
                            pressed.forEach { it.consume() }
                            continue
                        }
                        if (transforming) {
                            pressed.forEach { it.consume() }
                            break
                        }
                        val change = event.changes.firstOrNull { it.id == first.id }
                        if (change == null) {
                            vm.endStroke(vm.toDoc(lastPosition), 1f)
                            break
                        }
                        if (!change.pressed) {
                            vm.endStroke(vm.toDoc(change.position), change.pressure)
                            change.consume()
                            break
                        }
                        lastPosition = change.position
                        vm.moveStroke(vm.toDoc(change.position), change.pressure)
                        change.consume()
                    }
                }
            },
    ) {
        withTransform({
            translate(vm.offset.x, vm.offset.y)
            scale(vm.scale, vm.scale, Offset.Zero)
        }) {
            drawRect(
                color = Color(vm.backgroundColor),
                topLeft = Offset.Zero,
                size = Size(vm.docWidth.toFloat(), vm.docHeight.toFloat()),
            )
            val composite = vm.compositeImage
            val inProgress = vm.inProgress
            val activeLayer = vm.layers.firstOrNull { it.id == vm.activeLayerId }
            val previewOverCache = activeLayer != null &&
                activeLayer.blend == LayerBlend.NORMAL &&
                activeLayer.opacity >= 0.999f &&
                vm.tool != ToolMode.ERASER
            if (composite != null && (inProgress.isEmpty() || previewOverCache)) {
                drawImage(
                    image = composite,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(composite.width, composite.height),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(vm.docWidth, vm.docHeight),
                    colorFilter = visionFilter,
                    filterQuality = FilterQuality.Medium,
                )
                if (inProgress.isNotEmpty()) {
                    drawIntoCanvas { canvas ->
                        RenderEngine.render(
                            canvas = canvas.nativeCanvas,
                            width = vm.docWidth.toFloat(),
                            height = vm.docHeight.toFloat(),
                            layers = vm.layers,
                            items = emptyList(),
                            preview = inProgress,
                            background = null,
                        )
                    }
                }
            } else {
                drawIntoCanvas { canvas ->
                    RenderEngine.render(
                        canvas = canvas.nativeCanvas,
                        width = vm.docWidth.toFloat(),
                        height = vm.docHeight.toFloat(),
                        layers = vm.layers,
                        items = vm.items,
                        preview = inProgress,
                        background = null,
                    )
                }
            }
            drawSymmetryGuides(vm)
            drawRect(
                color = Color(0x33FFFFFF),
                topLeft = Offset.Zero,
                size = Size(vm.docWidth.toFloat(), vm.docHeight.toFloat()),
                style = Stroke(width = 1f / vm.scale.coerceAtLeast(0.02f)),
            )
        }
    }
}

private fun DrawScope.drawSymmetryGuides(vm: AppViewModel) {
    val mode = vm.symmetry
    if (mode == SymmetryMode.NONE) return
    val w = vm.docWidth.toFloat()
    val h = vm.docHeight.toFloat()
    val cx = w / 2f
    val cy = h / 2f
    val color = Color(0x55FFFFFF)
    val lineWidth = 1.2f / vm.scale.coerceAtLeast(0.02f)
    when (mode) {
        SymmetryMode.NONE -> Unit
        SymmetryMode.VERTICAL -> drawLine(
            color, Offset(cx, 0f), Offset(cx, h), lineWidth
        )
        SymmetryMode.HORIZONTAL -> drawLine(
            color, Offset(0f, cy), Offset(w, cy), lineWidth
        )
        SymmetryMode.QUAD -> {
            drawLine(color, Offset(cx, 0f), Offset(cx, h), lineWidth)
            drawLine(color, Offset(0f, cy), Offset(w, cy), lineWidth)
        }
        SymmetryMode.RADIAL6,
        SymmetryMode.RADIAL8,
        SymmetryMode.RADIAL12 -> {
            val copies = mode.copies
            val length = hypot(w, h) / 2f
            for (index in 0 until copies) {
                val angle = Math.toRadians(360.0 * index / copies)
                drawLine(
                    color,
                    Offset(cx, cy),
                    Offset(
                        cx + cos(angle).toFloat() * length,
                        cy + sin(angle).toFloat() * length,
                    ),
                    lineWidth,
                )
            }
        }
    }
}

private fun visionMatrix(mode: VisionMode): ColorMatrix = when (mode) {
    VisionMode.NORMAL -> ColorMatrix()
    VisionMode.PROTANOPIA -> ColorMatrix(
        floatArrayOf(
            0.567f, 0.433f, 0f, 0f, 0f,
            0.558f, 0.442f, 0f, 0f, 0f,
            0f, 0.242f, 0.758f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    VisionMode.DEUTERANOPIA -> ColorMatrix(
        floatArrayOf(
            0.625f, 0.375f, 0f, 0f, 0f,
            0.7f, 0.3f, 0f, 0f, 0f,
            0f, 0.3f, 0.7f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    VisionMode.TRITANOPIA -> ColorMatrix(
        floatArrayOf(
            0.95f, 0.05f, 0f, 0f, 0f,
            0f, 0.433f, 0.567f, 0f, 0f,
            0f, 0.475f, 0.525f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
}
