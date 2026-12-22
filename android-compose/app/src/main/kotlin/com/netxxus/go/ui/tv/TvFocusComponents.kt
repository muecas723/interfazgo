package com.netxxus.go.ui.tv

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.netxxus.go.ui.AppTab
import com.netxxus.go.ui.components.NetxxusMark
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TvAmbientBackground(content: @Composable BoxScope.() -> Unit) {
    val bg = MaterialTheme.colorScheme.background
    val glow = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .background(
                Brush.radialGradient(
                    colors = listOf(glow, Color.Transparent),
                    radius = 1050f,
                ),
            ),
        content = content,
    )
}

/**
 * Un único nodo focuseable/clickable para evitar el "doble foco" en Android TV D-pad.
 */
@Composable
fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(14.dp),
    focusedScale: Float = 1.06f,
    focusedBorderColor: Color = Color.White,
    unfocusedBorderColor: Color = Color.White.copy(alpha = 0.14f),
    borderWidth: Dp = 2.5.dp,
    onClick: () -> Unit,
): Modifier {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) focusedScale else 1f, label = "tv_scale")
    val borderColor by animateColorAsState(
        if (isFocused) focusedBorderColor else unfocusedBorderColor,
        label = "tv_border",
    )

    return this
        .zIndex(if (isFocused) 10f else 0f)
        .scale(scale)
        .clip(shape)
        .border(if (isFocused) borderWidth else 1.dp, borderColor, shape)
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(onClick = onClick)
}

@Composable
fun TvLiveClock(modifier: Modifier = Modifier) {
    var timeText by remember { mutableStateOf(formatNow()) }
    LaunchedEffect(Unit) {
        while (true) {
            timeText = formatNow()
            delay(15_000L)
        }
    }
    Text(
        text = timeText,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = Color.White.copy(alpha = 0.88f),
        modifier = modifier,
    )
}

private fun formatNow(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

@Composable
fun TvTopNavBar(
    activeTab: AppTab,
    isSearchOpen: Boolean,
    isSettingsOpen: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 36.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        NetxxusMark(
            size = 28.dp,
            showWordmark = true,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { onSelectTab(AppTab.HOME) }
                .padding(4.dp),
        )

        Surface(
            shape = CircleShape,
            color = Color(0xCC121917),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppTab.entries.forEach { tab ->
                    TvPillItem(tab.label, !isSearchOpen && !isSettingsOpen && activeTab == tab) {
                        onSelectTab(tab)
                    }
                }
                TvPillItem("Buscar", isSearchOpen, onOpenSearch)
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            var focused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            focused -> Color.White
                            isSettingsOpen -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.White.copy(alpha = 0.10f)
                        },
                    )
                    .onFocusChanged { focused = it.isFocused }
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Settings,
                    contentDescription = "Ajustes",
                    tint = if (focused) Color.Black else Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            TvLiveClock()
        }
    }
}

@Composable
private fun TvPillItem(label: String, selected: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val bg by animateColorAsState(
        when {
            focused -> Color.White
            selected -> Color.White.copy(alpha = 0.18f)
            else -> Color.Transparent
        },
        label = "tv_pill_bg",
    )
    val fg by animateColorAsState(
        when {
            focused -> Color(0xFF06110D)
            selected -> Color.White
            else -> Color.White.copy(alpha = 0.72f)
        },
        label = "tv_pill_fg",
    )

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
        )
    }
}
