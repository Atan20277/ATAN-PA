package com.atanpa.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.atanpa.app.canvas.RenderEngine
import com.atanpa.app.export.PngExporter
import com.atanpa.app.model.ToolMode
import com.atanpa.app.viewmodel.DrawingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val PALETTE = listOf(
    0xFF000000.toInt(),
    0xFF424242.toInt(),
    0xFF757575.toInt(),
    0xFF9E9E9E.toInt(),
    0xFFFFFFFF.toInt(),
    0xFFE53935.toInt(),
    0xFFFB8C00.toInt(),
    0xFFFDD835.toInt(),
    0xFF43A047.toInt(),
    0xFF1E88E5.toInt(),
    0xFF3949AB.toInt(),
    0xFF8E24AA.toInt(),
    0xFFD81B60.toInt(),
    0xFF6D4C41.toInt(),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawingApp(vm: DrawingViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showLayers by remember { mutableStateOf(false) }

    fun doSave() {
        val bitmap = vm.buildBitmap()
        if (bitmap == null) {
            scope.launch { snackbarHostState.showSnackbar("Canvas is not ready yet") }
            return
        }
        scope.launch {
            val uri = withContext(Dispatchers.IO) { PngExporter.save(context, bitmap) }
            snackbarHostState.showSnackbar(
                if (uri != null) "Saved to Pictures/ATAN PA"
                else "Could not save the image"
            )
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            doSave()
        } else {
            scope.launch { snackbarHostState.showSnackbar("Storage permission is required") }
        }
    }

    fun requestSave() {
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            saveLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            doSave()
        }
    }

    val textPosition = vm.pendingTextPosition
    if (textPosition != null) {
        var textValue by remember(textPosition) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { vm.cancelText() },
            title = { Text("Add text") },
            text = {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    label = { Text("Text") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.confirmText(textValue) }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { vm.cancelText() }) { Text("Cancel") }
            },
        )
    }

    if (showLayers) {
        ModalBottomSheet(onDismissRequest = { showLayers = false }) {
            LayersContent(vm = vm, onClose = { showLayers = false })
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ATAN PA") },
                actions = {
                    TextButton(onClick = { vm.undo() }, enabled = vm.canUndo) {
                        Text("Undo")
                    }
                    TextButton(onClick = { vm.redo() }, enabled = vm.canRedo) {
                        Text("Redo")
                    }
                    TextButton(onClick = { requestSave() }) {
                        Text("Save")
                    }
                },
            )
        },
        bottomBar = {
            EditorBar(vm = vm, onLayers = { showLayers = true })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        DrawingCanvas(
            vm = vm,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        )
    }
}

@Composable
private fun DrawingCanvas(vm: DrawingViewModel, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .background(Color.White)
            .onSizeChanged { vm.canvasSize = it }
            .pointerInput(vm.tool, vm.color, vm.brushWidth, vm.activeLayerId) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var last = down.position
                    vm.onGestureStart(down.position)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            vm.onGestureEnd(last)
                            break
                        }
                        if (change.pressed) {
                            last = change.position
                            vm.onGestureMove(change.position)
                            change.consume()
                        } else {
                            vm.onGestureEnd(change.position)
                            change.consume()
                            break
                        }
                    }
                }
            },
    ) {
        RenderEngine.render(
            canvas = drawContext.canvas.nativeCanvas,
            width = size.width,
            height = size.height,
            layers = vm.layers,
            items = vm.items,
            preview = vm.inProgress,
            background = 0xFFFFFFFF.toInt(),
        )
    }
}

@Composable
private fun EditorBar(vm: DrawingViewModel, onLayers: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ToolChip("Brush", vm.tool == ToolMode.BRUSH) { vm.selectTool(ToolMode.BRUSH) }
            ToolChip("Eraser", vm.tool == ToolMode.ERASER) { vm.selectTool(ToolMode.ERASER) }
            ToolChip("Line", vm.tool == ToolMode.LINE) { vm.selectTool(ToolMode.LINE) }
            ToolChip("Rect", vm.tool == ToolMode.RECT) { vm.selectTool(ToolMode.RECT) }
            ToolChip("Oval", vm.tool == ToolMode.OVAL) { vm.selectTool(ToolMode.OVAL) }
            ToolChip("Text", vm.tool == ToolMode.TEXT) { vm.selectTool(ToolMode.TEXT) }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PALETTE.forEach { swatch ->
                val selected = vm.tool != ToolMode.ERASER && vm.color == swatch
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(swatch))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else Color(0xFFBDBDBD),
                            shape = CircleShape,
                        )
                        .clickable {
                            vm.color = swatch
                            vm.selectTool(ToolMode.BRUSH)
                        },
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Size ${vm.brushWidth.toInt()}",
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = vm.brushWidth,
                onValueChange = { vm.brushWidth = it },
                valueRange = 1f..48f,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            TextButton(onClick = onLayers) { Text("Layers") }
        }
    }
}

@Composable
private fun ToolChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LayersContent(vm: DrawingViewModel, onClose: () -> Unit) {
    val activeLayer = vm.layers.firstOrNull { it.id == vm.activeLayerId }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Layers",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { vm.addLayer() }) { Text("+ Add") }
            TextButton(onClick = { vm.clearActiveLayer() }) { Text("Clear") }
        }

        vm.layers.asReversed().forEach { layer ->
            val isActive = layer.id == vm.activeLayerId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isActive) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent
                    )
                    .clickable { vm.setActiveLayer(layer.id) }
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { vm.toggleLayerVisibility(layer.id) }) {
                    Text(if (layer.visible) "ON" else "OFF")
                }
                Text(
                    text = layer.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = { vm.moveLayer(layer.id, up = true) }) { Text("Up") }
                TextButton(onClick = { vm.moveLayer(layer.id, up = false) }) { Text("Dn") }
                if (vm.layers.size > 1) {
                    TextButton(onClick = { vm.deleteLayer(layer.id) }) { Text("Del") }
                }
            }
        }

        if (activeLayer != null) {
            Text(
                text = "Opacity ${(activeLayer.opacity * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = activeLayer.opacity,
                onValueChange = { vm.setLayerOpacity(activeLayer.id, it) },
                valueRange = 0.1f..1f,
            )
        }

        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.End),
        ) { Text("Done") }
    }
}
