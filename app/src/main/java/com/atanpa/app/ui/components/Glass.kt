package com.atanpa.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.atanpa.app.ui.theme.GlassColors

@Composable
fun GlassBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        GlassColors.BackgroundTop,
                        GlassColors.BackgroundMid,
                        GlassColors.BackgroundBottom,
                    )
                )
            )
    ) {
        Box(
            Modifier
                .size(340.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x558B5CF6), Color.Transparent)
                    )
                )
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(320.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x4422D3EE), Color.Transparent)
                    )
                )
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .size(300.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x33D81B60), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(GlassColors.GlassFillTop, GlassColors.GlassFillBottom)
                )
            )
            .border(1.dp, GlassColors.GlassStroke, shape),
        content = content,
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    size: Dp = 46.dp,
) {
    val tint = when {
        !enabled -> GlassColors.TextMuted.copy(alpha = 0.35f)
        selected -> Color.White
        else -> GlassColors.TextPrimary
    }
    val fill = if (selected) {
        Modifier.background(Brush.linearGradient(listOf(GlassColors.Accent, GlassColors.Accent2)))
    } else {
        Modifier.background(
            Brush.verticalGradient(listOf(Color(0x26FFFFFF), Color(0x0FFFFFFF)))
        )
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(fill)
            .border(1.dp, if (selected) Color.Transparent else GlassColors.GlassStroke, CircleShape)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
fun GlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    val fill = if (selected) {
        Modifier.background(Brush.linearGradient(listOf(GlassColors.Accent, GlassColors.Accent2)))
    } else {
        Modifier.background(
            Brush.verticalGradient(listOf(Color(0x1FFFFFFF), Color(0x0AFFFFFF)))
        )
    }
    Box(
        modifier = modifier
            .clip(shape)
            .then(fill)
            .border(1.dp, if (selected) Color.Transparent else GlassColors.GlassStroke, shape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else GlassColors.TextPrimary,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
