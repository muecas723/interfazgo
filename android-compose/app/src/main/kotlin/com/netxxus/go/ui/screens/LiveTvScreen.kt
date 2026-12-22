package com.netxxus.go.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.netxxus.go.network.model.Canal
import com.netxxus.go.ui.UiLoadState
import com.netxxus.go.ui.components.ChannelCard
import com.netxxus.go.ui.components.StateMessageBox

/**
 * Lista real de canales (sin programación EPG ficticia).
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

            val filtered = remember(all, selectedCat, selectedPais) {
                all.filter { ch ->
                    (selectedCat == "Todos" || ch.categoria == selectedCat) &&
                        (selectedPais == "Todos" || ch.pais == selectedPais)
                }
            }

            Column(Modifier.fillMaxSize()) {
                if (categorias.size > 2) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(categorias) { cat ->
                            FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat) })
                        }
                    }
                }
                if (paises.size > 2) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(paises) { pais ->
                            FilterChip(selected = selectedPais == pais, onClick = { selectedPais = pais }, label = { Text(pais) })
                        }
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 180.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filtered, key = { it.slug.ifBlank { it.nombre } }) { canal ->
                        ChannelCard(canal = canal, onClick = { onPlayCanal(canal) })
                    }
                }
            }
        }
    }
}
