package com.atanpa.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.atanpa.app.R
import com.atanpa.app.model.CanvasPreset
import com.atanpa.app.model.ProjectSummary
import com.atanpa.app.ui.components.GlassBackground
import com.atanpa.app.ui.components.GlassChip
import com.atanpa.app.ui.components.GlassIconButton
import com.atanpa.app.ui.components.GlassPanel
import com.atanpa.app.ui.theme.GlassColors
import com.atanpa.app.viewmodel.AppViewModel
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(vm: AppViewModel) {
    var showNew by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ProjectSummary?>(null) }
    var menuFor by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize()) {
        GlassBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = GlassColors.TextPrimary,
                    )
                    Text(
                        text = stringResource(R.string.gallery_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = GlassColors.TextMuted,
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.new_artwork),
                    onClick = { showNew = true },
                    size = 52.dp,
                )
            }
            Spacer(Modifier.height(20.dp))

            if (vm.projects.isEmpty()) {
                EmptyGallery(onNew = { showNew = true }, modifier = Modifier.weight(1f))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                ) {
                    items(vm.projects, key = { it.id }) { summary ->
                        ProjectCard(
                            summary = summary,
                            onOpen = { vm.openProject(summary.id) },
                            onMenu = { menuFor = summary.id },
                        )
                    }
                }
            }
        }

        if (showNew) {
            NewProjectSheet(vm = vm, onDismiss = { showNew = false })
        }

        val menuSummary = vm.projects.firstOrNull { it.id == menuFor }
        if (menuSummary != null) {
            AlertDialog(
                onDismissRequest = { menuFor = null },
                title = { Text(menuSummary.name) },
                text = {
                    Column {
                        TextButton(
                            onClick = {
                                menuFor = null
                                vm.duplicateProject(menuSummary.id)
                            }
                        ) { Text(stringResource(R.string.duplicate)) }
                        TextButton(
                            onClick = {
                                menuFor = null
                                pendingDelete = menuSummary
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.delete),
                                color = GlassColors.Danger,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { menuFor = null }) {
                        Text(stringResource(R.string.close))
                    }
                },
            )
        }

        val toDelete = pendingDelete
        if (toDelete != null) {
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text(stringResource(R.string.delete_project_title)) },
                text = { Text(stringResource(R.string.delete_project_body)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            vm.deleteProject(toDelete.id)
                            pendingDelete = null
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.delete),
                            color = GlassColors.Danger,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDelete = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun EmptyGallery(onNew: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        GlassPanel(Modifier.padding(20.dp)) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Brush,
                    contentDescription = null,
                    tint = GlassColors.Accent2,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.no_artworks_title),
                    color = GlassColors.TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.no_artworks_body),
                    color = GlassColors.TextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(18.dp))
                GlassChip(
                    text = stringResource(R.string.new_artwork),
                    selected = true,
                    onClick = onNew,
                )
            }
        }
    }
}

@Composable
private fun ProjectCard(
    summary: ProjectSummary,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
) {
    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() },
    ) {
        Column(Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0E1220)),
            ) {
                val image = remember(summary.previewPath, summary.updatedAt) {
                    summary.previewPath?.let { path ->
                        BitmapFactory.decodeFile(path)?.asImageBitmap()
                    }
                }
                if (image != null) {
                    Image(
                        bitmap = image,
                        contentDescription = summary.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Brush,
                        contentDescription = null,
                        tint = GlassColors.TextMuted,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(36.dp),
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = null,
                    onClick = onMenu,
                    size = 32.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = summary.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = GlassColors.TextPrimary,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(R.string.updated, formatDate(summary.updatedAt)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewProjectSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    val nextNumber = vm.projects.size + 1
    val defaultName = stringResource(R.string.artwork_default, nextNumber)
    var name by remember { mutableStateOf("") }
    var preset by remember { mutableStateOf(CanvasPreset.PORTRAIT) }
    var background by remember { mutableStateOf(0xFFFFFFFF.toInt()) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.new_artwork),
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.project_name)) },
                placeholder = { Text(defaultName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = stringResource(R.string.canvas_size),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassChip(stringResource(R.string.portrait), preset == CanvasPreset.PORTRAIT) {
                    preset = CanvasPreset.PORTRAIT
                }
                GlassChip(stringResource(R.string.square), preset == CanvasPreset.SQUARE) {
                    preset = CanvasPreset.SQUARE
                }
                GlassChip(stringResource(R.string.landscape), preset == CanvasPreset.LANDSCAPE) {
                    preset = CanvasPreset.LANDSCAPE
                }
            }

            Text(
                text = stringResource(R.string.background),
                color = GlassColors.TextMuted,
                style = MaterialTheme.typography.labelLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BackgroundSwatch(0xFFFFFFFF.toInt(), background) { background = it }
                BackgroundSwatch(0xFF0B0D14.toInt(), background) { background = it }
                BackgroundSwatch(0xFFF5E9D7.toInt(), background) { background = it }
                BackgroundSwatch(0xFF102A2E.toInt(), background) { background = it }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
                Spacer(Modifier.size(8.dp))
                Button(
                    onClick = {
                        vm.newProject(name.ifBlank { defaultName }, preset, background)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlassColors.Accent),
                ) {
                    Text(stringResource(R.string.create))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun BackgroundSwatch(color: Int, selected: Int, onSelect: (Int) -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(color))
            .border(
                width = if (color == selected) 3.dp else 1.dp,
                color = if (color == selected) GlassColors.Accent2 else GlassColors.GlassStroke,
                shape = CircleShape,
            )
            .clickable { onSelect(color) },
    )
}

private fun formatDate(updatedAt: Long): String = try {
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        .format(Date(updatedAt))
} catch (t: Throwable) {
    ""
}
