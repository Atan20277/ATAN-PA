package com.atanpa.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.atanpa.app.R
import com.atanpa.app.canvas.RenderEngine
import com.atanpa.app.export.Exporter
import com.atanpa.app.model.BrushPreset
import com.atanpa.app.model.DrawItem
import com.atanpa.app.model.Layer
import com.atanpa.app.model.ToolMode
import com.atanpa.app.ui.components.GlassChip
import com.atanpa.app.ui.components.GlassIconButton
import com.atanpa.app.ui.theme.GlassColors
import com.atanpa.app.viewmodel.AppViewModel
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

private enum class ExportBackground { WHITE, TRANSPARENT, CUSTOM }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    val initial = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(vm.color, it) }
    }
    var hue by remember { mutableStateOf(initial[0]) }
    var saturation by remember { mutableStateOf(initial[1]) }
    var brightness by remember { mutableStateOf(initial[2]) }

    fun applyColor() {
        vm.color = android.graphics.Color.HSVToColor(
            floatArrayOf(hue, saturation, brightness)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141827),
        contentColor = GlassColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.color),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(vm.color))
                        .border(2.dp, GlassColors.GlassStroke, CircleShape)
                )
            }

            Text(
                text = "${stringResource(R.string.hue)}  ${hue.toInt()}°",
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = hue,
                onValueChange = { hue = it; applyColor() },
                valueRange = 0f..360f,
            )

            Text(
                text = "${stringResource(R.string.saturation)}  ${(saturation * 100).toInt()}%",
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = saturation,
                onValueChange = { saturation = it; applyColor() },
                valueRange = 0f..1f,
            )

            Text(
                text = "${stringResource(R.string.brightness)}  ${(brightness * 100).toInt()}%",
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = brightness,
                onValueChange = { brightness = it; applyColor() },
                valueRange = 0f..1f,
            )

            PALETTE.chunked(7).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { swatch ->
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(
                                    width = if (vm.color == swatch) 3.dp else 1.dp,
                                    color = if (vm.color == swatch) GlassColors.Accent2
                                    else GlassColors.GlassStroke,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    vm.color = swatch
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(swatch, hsv)
                                    hue = hsv[0]
                                    saturation = hsv[1]
                                    brightness = hsv[2]
                                }
                        )
                    }
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) { Text(stringResource(R.string.done)) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SizeSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141827),
        contentColor = GlassColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.brush_size),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "${vm.brushWidth.toInt()} px",
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = vm.brushWidth,
                onValueChange = { vm.brushWidth = it },
                valueRange = 1f..64f,
            )

            Text(
                text = stringResource(R.string.presets),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BrushPreset.values().forEach { option ->
                    GlassChip(
                        text = presetLabel(option),
                        selected = vm.preset == option,
                        onClick = {
                            vm.preset = option
                            vm.tool = ToolMode.BRUSH
                        },
                    )
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) { Text(stringResource(R.string.done)) }
        }
    }
}

@Composable
private fun presetLabel(preset: BrushPreset): String = when (preset) {
    BrushPreset.PEN -> stringResource(R.string.preset_pen)
    BrushPreset.PENCIL -> stringResource(R.string.preset_pencil)
    BrushPreset.MARKER -> stringResource(R.string.preset_marker)
    BrushPreset.SOFT -> stringResource(R.string.preset_soft)
    BrushPreset.NEON -> stringResource(R.string.preset_neon)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayersSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    val activeLayer = vm.layers.firstOrNull { it.id == vm.activeLayerId }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141827),
        contentColor = GlassColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.layers),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { vm.addLayer() }) {
                    Text(stringResource(R.string.add_layer))
                }
                TextButton(onClick = { vm.clearActiveLayer() }) {
                    Text(stringResource(R.string.clear_layer))
                }
            }

            vm.layers.asReversed().forEach { layer ->
                LayerRow(vm = vm, layer = layer)
            }

            if (activeLayer != null) {
                Text(
                    text = "${stringResource(R.string.opacity)} ${(activeLayer.opacity * 100).toInt()}%",
                    color = GlassColors.TextMuted,
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = activeLayer.opacity,
                    onValueChange = { vm.setLayerOpacity(activeLayer.id, it) },
                    valueRange = 0.1f..1f,
                )
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) { Text(stringResource(R.string.done)) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun LayerRow(vm: AppViewModel, layer: Layer) {
    val active = layer.id == vm.activeLayerId
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) Color(0x3322D3EE) else Color(0x10FFFFFF))
            .border(
                width = 1.dp,
                color = if (active) Color(0x5522D3EE) else GlassColors.GlassStroke,
                shape = shape,
            )
            .clickable { vm.setActiveLayer(layer.id) }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LayerThumbnail(
            layer = layer,
            items = vm.items,
            docWidth = vm.docWidth,
            docHeight = vm.docHeight,
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = layer.name,
                color = GlassColors.TextPrimary,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (layer.visible) stringResource(R.string.visible)
                else stringResource(R.string.hidden),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        GlassIconButton(
            icon = if (layer.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
            contentDescription = null,
            onClick = { vm.toggleLayerVisibility(layer.id) },
            size = 34.dp,
        )
        GlassIconButton(
            icon = Icons.Rounded.ArrowUpward,
            contentDescription = null,
            onClick = { vm.moveLayer(layer.id, up = true) },
            size = 34.dp,
        )
        GlassIconButton(
            icon = Icons.Rounded.ArrowDownward,
            contentDescription = null,
            onClick = { vm.moveLayer(layer.id, up = false) },
            size = 34.dp,
        )
        if (vm.layers.size > 1) {
            GlassIconButton(
                icon = Icons.Rounded.Delete,
                contentDescription = stringResource(R.string.delete_layer),
                onClick = { vm.deleteLayer(layer.id) },
                size = 34.dp,
            )
        }
    }
}

@Composable
private fun LayerThumbnail(layer: Layer, items: List<DrawItem>, docWidth: Int, docHeight: Int) {
    val bitmap = remember(layer, items, docWidth, docHeight) {
        try {
            val maxSide = 96
            val ratio = maxSide / maxOf(docWidth, docHeight).toFloat()
            val w = maxOf(1, (docWidth * ratio).toInt())
            val h = maxOf(1, (docHeight * ratio).toInt())
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.scale(w / docWidth.toFloat(), h / docHeight.toFloat())
            RenderEngine.render(
                canvas = canvas,
                width = docWidth.toFloat(),
                height = docHeight.toFloat(),
                layers = listOf(layer.copy(visible = true, opacity = 1f)),
                items = items,
                preview = null,
                background = 0xFFFFFFFF.toInt(),
            )
            bmp
        } catch (t: Throwable) {
            null
        }
    }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(shape)
            .background(Color(0xFF1B2030))
            .border(1.dp, GlassColors.GlassStroke, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.layer_thumbnail),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    vm: AppViewModel,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var background by remember { mutableStateOf(ExportBackground.WHITE) }
    var scaleFactor by remember { mutableStateOf(1f) }

    val savedMessage = stringResource(R.string.saved_message)
    val saveFailed = stringResource(R.string.save_failed)
    val shareFailed = stringResource(R.string.share_failed)
    val permissionMessage = stringResource(R.string.storage_permission)

    fun backgroundForMode(): Int? = when (background) {
        ExportBackground.WHITE -> 0xFFFFFFFF.toInt()
        ExportBackground.TRANSPARENT -> null
        ExportBackground.CUSTOM -> vm.backgroundColor
    }

    fun doExport(share: Boolean) {
        val bitmap = vm.buildBitmap(backgroundForMode(), scaleFactor)
        if (bitmap == null) {
            onMessage(if (share) shareFailed else saveFailed)
            return
        }
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                if (share) {
                    Exporter.sharePng(context, bitmap, vm.projectName)
                } else {
                    Exporter.savePng(context, bitmap, vm.projectName) != null
                }
            }
            bitmap.recycle()
            if (ok) {
                if (!share) onMessage(savedMessage)
                onDismiss()
            } else {
                onMessage(if (share) shareFailed else saveFailed)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) doExport(share = false) else onMessage(permissionMessage)
    }

    fun requestSave() {
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            doExport(share = false)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141827),
        contentColor = GlassColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.export_title),
                style = MaterialTheme.typography.titleLarge,
            )

            Text(
                text = stringResource(R.string.background),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassChip(
                    stringResource(R.string.bg_white),
                    background == ExportBackground.WHITE,
                ) { background = ExportBackground.WHITE }
                GlassChip(
                    stringResource(R.string.bg_transparent),
                    background == ExportBackground.TRANSPARENT,
                ) { background = ExportBackground.TRANSPARENT }
                GlassChip(
                    stringResource(R.string.bg_custom),
                    background == ExportBackground.CUSTOM,
                ) { background = ExportBackground.CUSTOM }
            }

            Text(
                text = stringResource(R.string.resolution),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassChip("1x", scaleFactor == 1f) { scaleFactor = 1f }
                GlassChip("2x", scaleFactor == 2f) { scaleFactor = 2f }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { requestSave() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = GlassColors.Accent),
                ) {
                    Text(stringResource(R.string.save_to_gallery))
                }
                OutlinedButton(
                    onClick = { doExport(share = true) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.share))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
