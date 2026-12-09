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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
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
import com.atanpa.app.data.AbrReader
import com.atanpa.app.data.BrushStore
import com.atanpa.app.export.Exporter
import com.atanpa.app.model.BrushPreset
import com.atanpa.app.model.BrushSpec
import com.atanpa.app.model.BrushStyle
import com.atanpa.app.model.DrawItem
import com.atanpa.app.model.GrainType
import com.atanpa.app.model.Layer
import com.atanpa.app.model.LayerBlend
import com.atanpa.app.model.StrokeItem
import com.atanpa.app.model.SymmetryMode
import com.atanpa.app.model.ToolMode
import com.atanpa.app.model.VisionMode
import com.atanpa.app.ui.components.GlassChip
import com.atanpa.app.ui.components.GlassIconButton
import com.atanpa.app.ui.theme.GlassColors
import com.atanpa.app.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sin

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

private enum class HarmonyMode { ANALOGOUS, COMPLEMENTARY, TRIADIC, SPLIT, TETRADIC }

private const val SHEET_COLOR = 0xFF141827.toInt()

// ----------------------------------------------------------------- color sheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    val initial = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(vm.color, it) }
    }
    var hue by remember { mutableStateOf(initial[0]) }
    var saturation by remember { mutableStateOf(initial[1]) }
    var brightness by remember { mutableStateOf(initial[2]) }
    var harmony by remember { mutableStateOf(HarmonyMode.ANALOGOUS) }

    fun applyHsv(h: Float, s: Float, v: Float) {
        hue = ((h % 360f) + 360f) % 360f
        saturation = s.coerceIn(0f, 1f)
        brightness = v.coerceIn(0f, 1f)
        vm.color = android.graphics.Color.HSVToColor(
            floatArrayOf(hue, saturation, brightness)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(SHEET_COLOR),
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
                onValueChange = { applyHsv(it, saturation, brightness) },
                valueRange = 0f..360f,
            )

            Text(
                text = "${stringResource(R.string.saturation)}  ${(saturation * 100).toInt()}%",
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = saturation,
                onValueChange = { applyHsv(hue, it, brightness) },
                valueRange = 0f..1f,
            )

            Text(
                text = "${stringResource(R.string.brightness)}  ${(brightness * 100).toInt()}%",
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = brightness,
                onValueChange = { applyHsv(hue, saturation, it) },
                valueRange = 0f..1f,
            )

            Text(
                text = stringResource(R.string.harmony),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HarmonyMode.values().forEach { mode ->
                    GlassChip(
                        text = harmonyLabel(mode),
                        selected = harmony == mode,
                        onClick = { harmony = mode },
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                harmonyHues(hue, harmony).forEach { h ->
                    val swatch = android.graphics.Color.HSVToColor(
                        floatArrayOf(
                            h,
                            maxOf(saturation, 0.62f),
                            maxOf(brightness, 0.5f),
                        )
                    )
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(swatch))
                            .border(1.dp, GlassColors.GlassStroke, CircleShape)
                            .clickable {
                                applyHsv(
                                    h,
                                    maxOf(saturation, 0.62f),
                                    maxOf(brightness, 0.5f),
                                )
                            }
                    )
                }
            }

            Text(
                text = stringResource(R.string.presets),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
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

private fun harmonyHues(baseHue: Float, mode: HarmonyMode): List<Float> {
    val offsets = when (mode) {
        HarmonyMode.ANALOGOUS -> listOf(0f, 30f, -30f, 60f, -60f)
        HarmonyMode.COMPLEMENTARY -> listOf(0f, 180f)
        HarmonyMode.TRIADIC -> listOf(0f, 120f, 240f)
        HarmonyMode.SPLIT -> listOf(0f, 150f, 210f)
        HarmonyMode.TETRADIC -> listOf(0f, 90f, 180f, 270f)
    }
    return offsets.map { offset -> ((baseHue + offset) % 360f + 360f) % 360f }
}

@Composable
private fun harmonyLabel(mode: HarmonyMode): String = when (mode) {
    HarmonyMode.ANALOGOUS -> stringResource(R.string.harmony_analogous)
    HarmonyMode.COMPLEMENTARY -> stringResource(R.string.harmony_complementary)
    HarmonyMode.TRIADIC -> stringResource(R.string.harmony_triadic)
    HarmonyMode.SPLIT -> stringResource(R.string.harmony_split)
    HarmonyMode.TETRADIC -> stringResource(R.string.harmony_tetradic)
}

// ------------------------------------------------------------------ size sheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SizeSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(SHEET_COLOR),
        contentColor = GlassColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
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
                value = vm.brushWidth.coerceIn(1f, 160f),
                onValueChange = { vm.brushWidth = it },
                valueRange = 1f..160f,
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
                            vm.applyPreset(option)
                            vm.tool = ToolMode.BRUSH
                        },
                    )
                }
            }
            Text(
                text = stringResource(R.string.brush_studio),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )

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
    BrushPreset.WATERCOLOR -> stringResource(R.string.preset_watercolor)
    BrushPreset.OIL -> stringResource(R.string.preset_oil)
    BrushPreset.CHARCOAL -> stringResource(R.string.preset_charcoal)
    BrushPreset.PASTEL -> stringResource(R.string.preset_pastel)
    BrushPreset.INK -> stringResource(R.string.preset_ink)
}

// ------------------------------------------------------------ brush studio sheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrushStudioSheet(
    vm: AppViewModel,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(vm.brush) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf(vm.brush.name) }

    val importedMessage = stringResource(R.string.brush_imported)
    val importFailed = stringResource(R.string.brush_import_failed)
    val exportFailed = stringResource(R.string.brush_export_failed)
    val savedMessage = stringResource(R.string.brush_saved)
    val previewColor = remember(vm.color) {
        val r = android.graphics.Color.red(vm.color)
        val g = android.graphics.Color.green(vm.color)
        val b = android.graphics.Color.blue(vm.color)
        val luminance = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        if (luminance < 0.18f) 0xFFFFFFFF.toInt() else vm.color
    }

    fun update(transform: (BrushSpec) -> BrushSpec) {
        val next = transform(draft).sanitized()
        draft = next
        vm.useBrush(next)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val specs = withContext(Dispatchers.IO) {
                try {
                    val bytes = context.contentResolver.openInputStream(uri)
                        ?.use { it.readBytes() } ?: return@withContext null
                    val text = String(bytes, Charsets.UTF_8)
                    if (text.trimStart().startsWith("{")) {
                        listOfNotNull(BrushStore.decode(text))
                    } else {
                        AbrReader.decode(bytes)
                    }
                } catch (t: Throwable) {
                    null
                }
            }
            if (specs.isNullOrEmpty()) {
                onMessage(importFailed)
            } else {
                var last = draft
                specs.forEach { spec -> last = vm.importBrush(spec) }
                draft = last
                nameInput = last.name
                if (specs.size > 1) {
                    onMessage(
                        context.getString(R.string.brush_imported_count, specs.size)
                    )
                } else {
                    onMessage(importedMessage)
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val payload = BrushStore.encode(draft.sanitized())
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()
                        ?.use { it.write(payload) }
                    true
                } catch (t: Throwable) {
                    false
                }
            }
            if (!ok) onMessage(exportFailed)
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.save_brush)) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(stringResource(R.string.brush_name)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val saved = vm.saveBrush(draft.copy(name = nameInput))
                    draft = saved
                    nameInput = saved.name
                    showSaveDialog = false
                    onMessage(savedMessage)
                }) { Text(stringResource(R.string.save_brush)) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(SHEET_COLOR),
        contentColor = GlassColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.brush_studio),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.done))
                }
            }

            BrushPreview(
                spec = draft,
                color = previewColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp),
            )

            Text(
                text = stringResource(R.string.my_brushes),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                vm.brushes.forEach { spec ->
                    GlassChip(
                        text = spec.name,
                        selected = spec.id == draft.id,
                        onClick = {
                            draft = spec
                            nameInput = spec.name
                            vm.useBrush(spec)
                        },
                    )
                }
            }

            LabeledSlider(
                label = stringResource(R.string.size),
                value = draft.size,
                range = 1f..160f,
                display = "${draft.size.toInt()} px",
            ) { update { brush -> brush.copy(size = it) } }
            LabeledSlider(
                label = stringResource(R.string.opacity),
                value = draft.opacity,
                range = 0.05f..1f,
                display = percent(draft.opacity),
            ) { update { brush -> brush.copy(opacity = it) } }
            LabeledSlider(
                label = stringResource(R.string.softness),
                value = draft.softness,
                range = 0f..1f,
                display = percent(draft.softness),
            ) { update { brush -> brush.copy(softness = it) } }

            Text(
                text = stringResource(R.string.grain),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GrainType.values().forEach { grain ->
                    GlassChip(
                        text = grainLabel(grain),
                        selected = draft.grain == grain,
                        onClick = { update { brush -> brush.copy(grain = grain) } },
                    )
                }
            }
            if (draft.grain != GrainType.NONE) {
                LabeledSlider(
                    label = stringResource(R.string.grain_scale),
                    value = draft.grainScale,
                    range = 0.2f..4f,
                    display = String.format("%.1fx", draft.grainScale),
                ) { update { brush -> brush.copy(grainScale = it) } }
                LabeledSlider(
                    label = stringResource(R.string.grain_strength),
                    value = draft.grainStrength,
                    range = 0f..1f,
                    display = percent(draft.grainStrength),
                ) { update { brush -> brush.copy(grainStrength = it) } }
            }

            LabeledSlider(
                label = stringResource(R.string.scatter),
                value = draft.scatter,
                range = 0f..1f,
                display = percent(draft.scatter),
            ) { update { brush -> brush.copy(scatter = it) } }
            LabeledSlider(
                label = stringResource(R.string.jitter),
                value = draft.jitter,
                range = 0f..1f,
                display = percent(draft.jitter),
            ) { update { brush -> brush.copy(jitter = it) } }
            LabeledSlider(
                label = stringResource(R.string.spacing),
                value = draft.spacing,
                range = 0.03f..0.9f,
                display = percent(draft.spacing),
            ) { update { brush -> brush.copy(spacing = it) } }
            LabeledSlider(
                label = stringResource(R.string.pressure),
                value = draft.pressureSize,
                range = 0f..1f,
                display = percent(draft.pressureSize),
            ) { update { brush -> brush.copy(pressureSize = it) } }
            LabeledSlider(
                label = stringResource(R.string.velocity),
                value = draft.velocitySize,
                range = 0f..1f,
                display = percent(draft.velocitySize),
            ) { update { brush -> brush.copy(velocitySize = it) } }
            LabeledSlider(
                label = stringResource(R.string.smoothing),
                value = draft.smoothing,
                range = 0f..0.85f,
                display = percent(draft.smoothing),
            ) { update { brush -> brush.copy(smoothing = it) } }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassChip(
                    text = stringResource(R.string.dual_brush),
                    selected = draft.dual,
                    onClick = { update { brush -> brush.copy(dual = !brush.dual) } },
                )
                GlassChip(
                    text = stringResource(R.string.glow),
                    selected = draft.glow,
                    onClick = { update { brush -> brush.copy(glow = !brush.glow) } },
                )
            }
            if (draft.dual) {
                LabeledSlider(
                    label = stringResource(R.string.dual_scale),
                    value = draft.dualScale,
                    range = 0.1f..1f,
                    display = percent(draft.dualScale),
                ) { update { brush -> brush.copy(dualScale = it) } }
                LabeledSlider(
                    label = stringResource(R.string.dual_offset),
                    value = draft.dualOffset,
                    range = 0f..2f,
                    display = String.format("%.2f", draft.dualOffset),
                ) { update { brush -> brush.copy(dualOffset = it) } }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        nameInput = draft.name
                        showSaveDialog = true
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = GlassColors.Accent),
                ) { Text(stringResource(R.string.save_brush)) }
                OutlinedButton(
                    onClick = {
                        val safe = draft.name
                            .trim()
                            .ifEmpty { "custom" }
                            .replace(Regex("[^A-Za-z0-9._-]"), "_")
                            .take(40)
                        exportLauncher.launch("$safe.brush")
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.export_brush)) }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.import_brush)) }
                if (!draft.id.startsWith("factory_")) {
                    OutlinedButton(
                        onClick = {
                            vm.deleteBrush(draft)
                            draft = vm.brush
                            nameInput = draft.name
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.delete_brush)) }
                }
            }

            Text(
                text = stringResource(R.string.abr_readonly_hint),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun BrushPreview(
    spec: BrushSpec,
    color: Int,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(spec, color) {
        try {
            val w = 420
            val h = 96
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(0xFF1B2030.toInt())
            val points = ArrayList<Offset>()
            val pressures = ArrayList<Float>()
            val speeds = ArrayList<Float>()
            for (i in 0..71) {
                val t = i / 71f
                points.add(
                    Offset(
                        16f + t * (w - 32f),
                        h / 2f + sin(t * 9.42f) * h * 0.2f,
                    )
                )
                pressures.add(0.35f + 0.65f * sin((t * Math.PI).toFloat()))
                speeds.add(if (t in 0.25f..0.55f) 0.85f else 0.15f)
            }
            RenderEngine.render(
                canvas = canvas,
                width = w.toFloat(),
                height = h.toFloat(),
                layers = listOf(Layer(7L, "preview")),
                items = listOf(
                    StrokeItem(
                        layerId = 7L,
                        points = points,
                        style = BrushStyle(color, spec.size),
                        eraser = false,
                        preset = spec.preset,
                        pressures = pressures,
                        speeds = speeds,
                        brush = spec,
                    )
                ),
                preview = emptyList(),
                background = null,
            )
            bmp
        } catch (t: Throwable) {
            null
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1B2030))
            .border(1.dp, GlassColors.GlassStroke, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
        } else {
            Text(
                text = spec.name,
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = display,
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.height(34.dp),
        )
    }
}

private fun percent(value: Float): String = "${(value * 100).toInt()}%"

@Composable
private fun grainLabel(grain: GrainType): String = when (grain) {
    GrainType.NONE -> stringResource(R.string.grain_none)
    GrainType.PAPER -> stringResource(R.string.grain_paper)
    GrainType.CANVAS -> stringResource(R.string.grain_canvas)
    GrainType.NOISE -> stringResource(R.string.grain_noise)
    GrainType.SPRAY -> stringResource(R.string.grain_spray)
}

// ---------------------------------------------------------------- canvas sheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanvasSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(SHEET_COLOR),
        contentColor = GlassColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.canvas_settings),
                style = MaterialTheme.typography.titleLarge,
            )

            Text(
                text = stringResource(R.string.symmetry),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SymmetryMode.values().forEach { mode ->
                    GlassChip(
                        text = symmetryLabel(mode),
                        selected = vm.symmetry == mode,
                        onClick = { vm.applySymmetry(mode) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.symmetry_hint),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
            GlassChip(
                text = stringResource(R.string.kaleidoscope),
                selected = vm.kaleidoscope,
                onClick = { vm.updateKaleidoscope(!vm.kaleidoscope) },
            )

            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.vision_preview),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VisionMode.values().forEach { mode ->
                    GlassChip(
                        text = visionLabel(mode),
                        selected = vm.vision == mode,
                        onClick = { vm.updateVision(mode) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.vision_hint),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) { Text(stringResource(R.string.done)) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun symmetryLabel(mode: SymmetryMode): String = when (mode) {
    SymmetryMode.NONE -> stringResource(R.string.symmetry_none)
    SymmetryMode.VERTICAL -> stringResource(R.string.symmetry_vertical)
    SymmetryMode.HORIZONTAL -> stringResource(R.string.symmetry_horizontal)
    SymmetryMode.QUAD -> stringResource(R.string.symmetry_quad)
    SymmetryMode.RADIAL6 -> stringResource(R.string.symmetry_radial, 6)
    SymmetryMode.RADIAL8 -> stringResource(R.string.symmetry_radial, 8)
    SymmetryMode.RADIAL12 -> stringResource(R.string.symmetry_radial, 12)
}

@Composable
private fun visionLabel(mode: VisionMode): String = when (mode) {
    VisionMode.NORMAL -> stringResource(R.string.vision_normal)
    VisionMode.PROTANOPIA -> stringResource(R.string.vision_protanopia)
    VisionMode.DEUTERANOPIA -> stringResource(R.string.vision_deuteranopia)
    VisionMode.TRITANOPIA -> stringResource(R.string.vision_tritanopia)
}

// ---------------------------------------------------------------- layers sheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayersSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    val activeLayer = vm.layers.firstOrNull { it.id == vm.activeLayerId }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(SHEET_COLOR),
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

                Text(
                    text = stringResource(R.string.blend_mode),
                    color = GlassColors.TextMuted,
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LayerBlend.values().forEach { blend ->
                        GlassChip(
                            text = blendLabel(blend),
                            selected = activeLayer.blend == blend,
                            onClick = { vm.setLayerBlend(activeLayer.id, blend) },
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

@Composable
private fun blendLabel(blend: LayerBlend): String = when (blend) {
    LayerBlend.NORMAL -> stringResource(R.string.blend_normal)
    LayerBlend.MULTIPLY -> stringResource(R.string.blend_multiply)
    LayerBlend.SCREEN -> stringResource(R.string.blend_screen)
    LayerBlend.OVERLAY -> stringResource(R.string.blend_overlay)
    LayerBlend.DARKEN -> stringResource(R.string.blend_darken)
    LayerBlend.LIGHTEN -> stringResource(R.string.blend_lighten)
    LayerBlend.ADD -> stringResource(R.string.blend_add)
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

// ---------------------------------------------------------------- export sheet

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
        scope.launch {
            val bitmap = withContext(Dispatchers.Default) {
                vm.buildBitmap(backgroundForMode(), scaleFactor)
            }
            if (bitmap == null) {
                onMessage(if (share) shareFailed else saveFailed)
                return@launch
            }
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
        containerColor = Color(SHEET_COLOR),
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
