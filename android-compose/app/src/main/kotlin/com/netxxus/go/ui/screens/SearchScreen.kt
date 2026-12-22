package com.netxxus.go.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netxxus.go.network.model.SearchItem
import com.netxxus.go.ui.UiLoadState
import com.netxxus.go.ui.components.RemoteArtwork
import com.netxxus.go.ui.components.StateMessageBox
import com.netxxus.go.util.isSerieSearchType
import com.netxxus.go.util.tmdbImageUrl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    query: String,
    searchState: UiLoadState<List<SearchItem>>,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onSelectItem: (SearchItem) -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        SearchBar(
            inputField = {
                SearchBarDefaults.InputField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = { onQueryChange(query) },
                    expanded = true,
                    onExpandedChange = { if (!it) onClose() },
                    placeholder = { Text("Buscar películas o series...") },
                    leadingIcon = { IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Cerrar") } },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Filled.Close, "Limpiar") }
                        }
                    },
                )
            },
            expanded = true,
            onExpandedChange = { if (!it) onClose() },
        ) {
            when (searchState) {
                UiLoadState.Idle -> StateMessageBox("Buscar en Netxxus Go", "Escribí al menos 2 caracteres para buscar.")
                UiLoadState.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                is UiLoadState.Error -> StateMessageBox("Error al buscar", searchState.message, isError = true)
                is UiLoadState.Success -> {
                    if (searchState.data.isEmpty()) {
                        StateMessageBox("Sin resultados", "No encontramos resultados para \"$query\".")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(
                                searchState.data,
                                key = { idx, it -> "$idx-${it.tipo}-${it.slug.ifBlank { it.id.toString() }}" },
                            ) { _, item ->
                                ListItem(
                                    leadingContent = {
                                        RemoteArtwork(
                                            candidates = listOfNotNull(tmdbImageUrl(item.imgFrente, "w185")),
                                            fallbackTitle = item.titulo,
                                            modifier = Modifier
                                                .size(width = 48.dp, height = 72.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                        )
                                    },
                                    headlineContent = { Text(item.titulo, fontWeight = FontWeight.SemiBold) },
                                    supportingContent = {
                                        Text(
                                            listOf(
                                                if (isSerieSearchType(item.tipo)) "Serie" else "Película",
                                                item.fechaEstreno,
                                                item.genero,
                                            ).filter { it.isNotBlank() }.joinToString(" · "),
                                        )
                                    },
                                    trailingContent = { Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.primary) },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectItem(item) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
