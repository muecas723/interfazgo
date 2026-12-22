package com.netxxus.go.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.netxxus.go.network.model.Canal
import com.netxxus.go.ui.UiLoadState
import com.netxxus.go.ui.components.ChannelCard
import com.netxxus.go.ui.components.StateMessageBox

/**
 * Lista real de canales con filtro por búsqueda, categoría y país (sin EPG ficticia).
 */
@Composable
fun LiveTvScreen(
    canalesState: UiLoadState<List<Canal>>,
    onRetry: () -> Unit,
    onPlayCanal: (Canal) -> Unit,
) {
    when (canalesState) {
        UiLoadState.Idle, UiLoadState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        is UiLoadState.Error -> {
            StateMessageBox("Error al cargar canales", canalesState.message, isError = true, onRetry = onRetry)
        }
        is UiLoadState.Success -> {
            val all = canalesState.data
            if (all.isEmpty()) {
                StateMessageBox("Sin canales disponibles", "No se recibieron señales en vivo.", onRetry = onRetry)
                return
            }

            val categorias = remember(all) { listOf("Todos") + all.map { it.categoria }.filter { it.isNotBlank() }.distinct().sorted() }
            val paises = remember(all) { listOf("Todos") + all.map { it.pais }.filter { it.isNotBlank() }.distinct().sorted() }
            var selectedCat by remember { mutableStateOf("Todos") }
            var selectedPais by remember { mutableStateOf("Todos") }
            var query by remember { mutableStateOf("") }

            val filtered = remember(all, selectedCat, selectedPais, query) {
                val q = query.trim()
                all.filter { ch ->
                    (selectedCat == "Todos" || ch.categoria == selectedCat) &&
                        (selectedPais == "Todos" || ch.pais == selectedPais) &&
                        (q.isEmpty() || ch.nombre.contains(q, ignoreCase = true) || ch.categoria.contains(q, ignoreCase = true))
                }
            }

            Column(Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filtrar canal...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Clear, "Limpiar") }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
                if (categorias.size > 2) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(categorias, key = { it }) { cat ->
                            FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat) })
                        }
                    }
                }
                if (paises.size > 2) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(paises, key = { it }) { pais ->
                            FilterChip(selected = selectedPais == pais, onClick = { selectedPais = pais }, label = { Text(pais) })
                        }
                    }
                }
                Text(
                    text = "${filtered.size} ${if (filtered.size == 1) "canal" else "canales"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                if (filtered.isEmpty()) {
                    StateMessageBox("Sin coincidencias", "Probá quitando algún filtro o cambiando tu búsqueda.")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(
                            filtered,
                            key = { idx, c -> "$idx-${c.slug.ifBlank { c.nombre }}" },
                            contentType = { _, _ -> "channel_card" },
                        ) { _, canal ->
                            ChannelCard(canal = canal, onClick = { onPlayCanal(canal) })
                        }
                    }
                }
            }
        }
    }
}
