package com.netxxus.go.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.netxxus.go.core.crypto.ServidoresDecryptor
import com.netxxus.go.network.model.AgendaItem
import com.netxxus.go.network.model.Canal
import com.netxxus.go.util.channelLogoCandidates
import com.netxxus.go.util.displayLabel
import com.netxxus.go.util.metaLabel
import com.netxxus.go.util.safeInitials

@Composable
fun NetxxusMark(
    size: Dp = 32.dp,
    showWordmark: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(modifier = Modifier.size(size)) {
            drawCircle(color = primary)
            val strokeWidth = this.size.width * 0.085f
            val inset = this.size.width * 0.24f
            drawArc(
                color = onPrimary,
                startAngle = -35f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - inset * 2, this.size.height - inset * 2),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            val path = Path().apply {
                moveTo(this@Canvas.size.width * 0.44f, this@Canvas.size.height * 0.36f)
                lineTo(this@Canvas.size.width * 0.65f, this@Canvas.size.height * 0.50f)
                lineTo(this@Canvas.size.width * 0.44f, this@Canvas.size.height * 0.64f)
                close()
            }
            drawPath(path = path, color = onPrimary)
        }
        if (showWordmark) {
            Row {
                Text("Netxxus ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text("Go", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = primary)
            }
        }
    }
}

/**
 * Imagen remota con fallback encadenado de candidatos (logos de canales y posters TMDB).
 */
@Composable
fun RemoteArtwork(
    candidates: List<String>,
    fallbackTitle: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    var candidateIndex by remember(candidates) { mutableIntStateOf(0) }
    val currentUrl = candidates.getOrNull(candidateIndex)
    val top = MaterialTheme.colorScheme.surfaceContainerHigh
    val accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    val bottom = MaterialTheme.colorScheme.surfaceContainerLowest
    val context = LocalContext.current
    val initials = remember(fallbackTitle) { safeInitials(fallbackTitle) }
    val imageRequest = remember(context, currentUrl) {
        currentUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(false)
                .allowHardware(true)
                .precision(Precision.INEXACT)
                .diskCachePolicy(CachePolicy.ENABLED)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .build()
        }
    }

    Box(
        modifier = modifier.background(Brush.linearGradient(listOf(top, accent, bottom))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
        )
        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = fallbackTitle,
                contentScale = contentScale,
                onError = {
                    if (candidateIndex + 1 < candidates.size) {
                        candidateIndex += 1
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun StateMessageBox(
    title: String,
    subtitle: String,
    isError: Boolean = false,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (isError) Icons.Outlined.CloudOff else Icons.Outlined.LiveTv,
            contentDescription = null,
            tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp),
        )
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (onRetry != null) {
            Spacer(Modifier.height(4.dp))
            FilledTonalButton(onClick = onRetry) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reintentar")
            }
        }
    }
}

@Composable
fun PosterCard(
    title: String,
    subtitle: String,
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        focused -> MaterialTheme.colorScheme.primary
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
        else -> Color.Transparent
    }

    Card(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        border = if (focused || selected) BorderStroke(2.dp, borderColor) else null,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box(Modifier.fillMaxSize()) {
            RemoteArtwork(
                candidates = listOfNotNull(imageUrl),
                fallbackTitle = title,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f)), startY = 120f)),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun ChannelCard(
    canal: Canal,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val logos = remember(canal.logo, canal.slug) { channelLogoCandidates(canal.logo, canal.slug) }
    var focused by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            ) {
                RemoteArtwork(
                    candidates = logos,
                    fallbackTitle = canal.nombre,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFE11D48).copy(alpha = 0.9f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text("VIVO", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    if (canal.pais.isNotBlank()) {
                        Text(
                            text = canal.pais,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.58f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.PlayArrow, "Reproducir", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                }
            }
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(canal.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = listOf(canal.categoria.ifBlank { "TV en vivo" }, canal.streamType)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun AgendaCard(
    item: AgendaItem,
    onOpenEmbed: (title: String, url: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val badgeColor = when {
        item.isLive -> Color(0xFFE11D48)
        item.isFinished -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
    val badgeLabel = when {
        item.isLive -> "EN VIVO"
        item.isFinished -> "FINALIZADO"
        else -> item.status.ifBlank { "PRÓXIMO" }.uppercase()
    }
    val validEmbeds = remember(item.embeds) { item.embeds.filter { it.embedUrl.isNotBlank() } }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (!item.country.logoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.country.logoUrl,
                            contentDescription = item.country.name,
                            modifier = Modifier.size(18.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Text(
                        text = listOf(item.country.name, item.date, item.hour)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(badgeLabel, color = badgeColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!item.team1Logo.isNullOrBlank()) {
                    AsyncImage(model = item.team1Logo, contentDescription = null, modifier = Modifier.size(32.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(item.description, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (item.scoreDisplay.isNotBlank()) {
                        Text(item.scoreDisplay, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                    }
                }
                if (!item.team2Logo.isNullOrBlank()) {
                    AsyncImage(model = item.team2Logo, contentDescription = null, modifier = Modifier.size(32.dp))
                }
            }

            if (validEmbeds.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(validEmbeds, key = { idx, e -> "$idx-${e.embedUrl}" }) { idx, embed ->
                        FilledTonalButton(
                            onClick = { onOpenEmbed("${item.description} · Señal ${idx + 1}", embed.embedUrl) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Señal ${idx + 1}", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServerRowList(
    servers: List<ServidoresDecryptor.Server>,
    onSelect: (ServidoresDecryptor.Server) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        servers.forEachIndexed { idx, server ->
            val label = server.displayLabel().ifBlank { "Servidor ${idx + 1}" }
            var focused by remember { mutableStateOf(false) }
            ListItem(
                headlineContent = { Text(label, fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(server.metaLabel()) },
                trailingContent = { Icon(Icons.Filled.PlayArrow, "Reproducir", tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(
                    containerColor = if (focused) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = if (focused) 2.dp else 1.dp,
                        color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .onFocusChanged { focused = it.isFocused }
                    .clickable { onSelect(server) },
            )
        }
    }
}
