package com.netxxus.go.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.netxxus.go.DeviceModeManager
import com.netxxus.go.InterfaceMode
import com.netxxus.go.core.crypto.ServidoresDecryptor
import com.netxxus.go.data.PelisJuanitaRepository
import com.netxxus.go.network.model.*
import com.netxxus.go.ui.theme.DynamicPaletteId
import com.netxxus.go.ui.theme.ThemeMode
import com.netxxus.go.util.invalidateMediaUrlCache
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AppTab(val label: String) {
    HOME("Inicio"),
    LIVE("TV en vivo"),
    MOVIES("Películas"),
    SERIES("Series"),
    AGENDA("Agenda"),
}

sealed interface UiLoadState<out T> {
    data object Idle : UiLoadState<Nothing>
    data object Loading : UiLoadState<Nothing>
    data class Success<T>(val data: T) : UiLoadState<T>
    data class Error(val message: String) : UiLoadState<Nothing>
}

sealed interface DetailTarget {
    data class MovieTarget(val slug: String, val previewTitle: String = "") : DetailTarget
    data class SerieTarget(val slug: String, val previewTitle: String = "") : DetailTarget
}

data class MovieDetailUi(
    val movie: Movie,
    val servers: List<ServidoresDecryptor.Server>,
)

data class NetxxusUiState(
    val activeTab: AppTab = AppTab.HOME,
    val showingSearch: Boolean = false,
    val showingSettings: Boolean = false,
    val interfaceMode: InterfaceMode = InterfaceMode.AUTO,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val paletteId: DynamicPaletteId = DynamicPaletteId.ESMERALDA,
    val useSystemDynamicColor: Boolean = true,
    val expressiveMotion: Boolean = true,
    val homeState: UiLoadState<List<HomeSection>> = UiLoadState.Loading,
    val canalesState: UiLoadState<List<Canal>> = UiLoadState.Loading,
    val moviesState: UiLoadState<List<Movie>> = UiLoadState.Loading,
    val moviesPage: Int = 1,
    val isLoadingMoreMovies: Boolean = false,
    val seriesState: UiLoadState<List<Serie>> = UiLoadState.Loading,
    val seriesPage: Int = 1,
    val isLoadingMoreSeries: Boolean = false,
    val agendaState: UiLoadState<List<AgendaItem>> = UiLoadState.Loading,
    val searchQuery: String = "",
    val searchState: UiLoadState<List<SearchItem>> = UiLoadState.Idle,
    val activeDetail: DetailTarget? = null,
    val movieDetailState: UiLoadState<MovieDetailUi> = UiLoadState.Idle,
    val serieDetailState: UiLoadState<Serie> = UiLoadState.Idle,
    val selectedSeason: Int = 1,
    val serieEpisodiosState: UiLoadState<List<Episode>> = UiLoadState.Idle,
    val selectedEpisodeNumber: Int? = null,
    val episodeServersState: UiLoadState<List<ServidoresDecryptor.Server>> = UiLoadState.Idle,
    val snackbarMessage: String? = null,
)

/**
 * ViewModel real de Netxxus Go conectado directamente a PelisJuanitaRepository con Hilt.
 * Sin mocks ni NetxxusSeedData.
 */
@HiltViewModel
class NetxxusViewModel @Inject constructor(
    private val repo: PelisJuanitaRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        NetxxusUiState(interfaceMode = DeviceModeManager.savedMode(context))
    )
    val uiState: StateFlow<NetxxusUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var moviesRequested = false
    private var seriesRequested = false

    init {
        // Carga inicial paralela y liviana: no espera a refreshConfig() ni descarga catálogos pesados antes de abrir Home.
        refreshConfig()
        loadHome()
        loadCanales()
        loadAgenda()
    }

    /**
     * Refresca la configuración remota de forma segura y actualiza la caché de URLs base.
     */
    fun refreshConfigAndAll() {
        viewModelScope.launch {
            runCatching { repo.refreshConfig() }
                .onSuccess { invalidateMediaUrlCache() }
            refreshAll()
        }
    }

    /**
     * Disparo seguro de refreshConfig() en el repositorio real.
     */
    fun refreshConfig() {
        viewModelScope.launch {
            runCatching { repo.refreshConfig() }
                .onSuccess { invalidateMediaUrlCache() }
        }
    }

    fun refreshAll() {
        moviesRequested = true
        seriesRequested = true
        loadHome()
        loadCanales()
        loadMovies(reset = true)
        loadSeries(reset = true)
        loadAgenda()
    }

    fun loadHome() {
        viewModelScope.launch {
            _uiState.update { it.copy(homeState = UiLoadState.Loading) }
            runCatching { repo.getHome().sections }
                .onSuccess { sections ->
                    _uiState.update { it.copy(homeState = UiLoadState.Success(sections)) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(homeState = UiLoadState.Error(err.message ?: "No se pudo cargar Inicio")) }
                }
        }
    }

    fun loadCanales() {
        viewModelScope.launch {
            _uiState.update { it.copy(canalesState = UiLoadState.Loading) }
            runCatching { repo.getCanales() }
                .onSuccess { list ->
                    _uiState.update { it.copy(canalesState = UiLoadState.Success(list)) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(canalesState = UiLoadState.Error(err.message ?: "No se pudieron cargar los canales")) }
                }
        }
    }

    fun loadMovies(reset: Boolean = false) {
        val state = _uiState.value
        val nextPage = if (reset) 1 else state.moviesPage + 1
        if (!reset && state.isLoadingMoreMovies) return

        viewModelScope.launch {
            if (reset) {
                _uiState.update { it.copy(moviesState = UiLoadState.Loading, moviesPage = 1) }
            } else {
                _uiState.update { it.copy(isLoadingMoreMovies = true) }
            }
            runCatching { repo.getMovies(orden = "recientes", pagina = nextPage).datos }
                .onSuccess { items ->
                    _uiState.update { cur ->
                        val merged = if (reset) items else {
                            val existing = (cur.moviesState as? UiLoadState.Success)?.data.orEmpty()
                            (existing + items).distinctBy { it.slug.ifBlank { it.id.toString() } }
                        }
                        cur.copy(
                            moviesState = UiLoadState.Success(merged),
                            moviesPage = nextPage,
                            isLoadingMoreMovies = false,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { cur ->
                        cur.copy(
                            moviesState = if (reset) UiLoadState.Error(err.message ?: "Error al cargar películas") else cur.moviesState,
                            isLoadingMoreMovies = false,
                            snackbarMessage = if (!reset) "No se pudieron cargar más películas" else null,
                        )
                    }
                }
        }
    }

    fun loadSeries(reset: Boolean = false) {
        val state = _uiState.value
        val nextPage = if (reset) 1 else state.seriesPage + 1
        if (!reset && state.isLoadingMoreSeries) return

        viewModelScope.launch {
            if (reset) {
                _uiState.update { it.copy(seriesState = UiLoadState.Loading, seriesPage = 1) }
            } else {
                _uiState.update { it.copy(isLoadingMoreSeries = true) }
            }
            runCatching { repo.getSeries(orden = "recientes", pagina = nextPage).datos }
                .onSuccess { items ->
                    _uiState.update { cur ->
                        val merged = if (reset) items else {
                            val existing = (cur.seriesState as? UiLoadState.Success)?.data.orEmpty()
                            (existing + items).distinctBy { it.slug.ifBlank { it.id.toString() } }
                        }
                        cur.copy(
                            seriesState = UiLoadState.Success(merged),
                            seriesPage = nextPage,
                            isLoadingMoreSeries = false,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { cur ->
                        cur.copy(
                            seriesState = if (reset) UiLoadState.Error(err.message ?: "Error al cargar series") else cur.seriesState,
                            isLoadingMoreSeries = false,
                            snackbarMessage = if (!reset) "No se pudieron cargar más series" else null,
                        )
                    }
                }
        }
    }

    fun loadAgenda() {
        viewModelScope.launch {
            _uiState.update { it.copy(agendaState = UiLoadState.Loading) }
            runCatching { repo.getAgenda() }
                .onSuccess { list ->
                    _uiState.update { it.copy(agendaState = UiLoadState.Success(list)) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(agendaState = UiLoadState.Error(err.message ?: "Error al cargar la agenda")) }
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(searchState = UiLoadState.Idle) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(320L)
            _uiState.update { it.copy(searchState = UiLoadState.Loading) }
            runCatching { repo.search(q = trimmed, pagina = 1).datos }
                .onSuccess { results ->
                    _uiState.update { it.copy(searchState = UiLoadState.Success(results)) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(searchState = UiLoadState.Error(err.message ?: "Error en la búsqueda")) }
                }
        }
    }

    fun openMovieDetail(slug: String, previewTitle: String = "") {
        _uiState.update {
            it.copy(
                activeDetail = DetailTarget.MovieTarget(slug, previewTitle),
                movieDetailState = UiLoadState.Loading,
                serieDetailState = UiLoadState.Idle,
                serieEpisodiosState = UiLoadState.Idle,
                episodeServersState = UiLoadState.Idle,
                selectedEpisodeNumber = null,
            )
        }
        viewModelScope.launch {
            runCatching { repo.getMovieDetail(slug) }
                .onSuccess { detail ->
                    _uiState.update {
                        it.copy(movieDetailState = UiLoadState.Success(MovieDetailUi(detail.movie, detail.servers)))
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(movieDetailState = UiLoadState.Error(err.message ?: "No se pudo cargar el detalle"))
                    }
                }
        }
    }

    fun openSerieDetail(slug: String, previewTitle: String = "") {
        _uiState.update {
            it.copy(
                activeDetail = DetailTarget.SerieTarget(slug, previewTitle),
                serieDetailState = UiLoadState.Loading,
                movieDetailState = UiLoadState.Idle,
                selectedSeason = 1,
                serieEpisodiosState = UiLoadState.Loading,
                episodeServersState = UiLoadState.Idle,
                selectedEpisodeNumber = null,
            )
        }
        viewModelScope.launch {
            runCatching { repo.getSerieDetail(slug).serie }
                .onSuccess { serie ->
                    _uiState.update { it.copy(serieDetailState = UiLoadState.Success(serie)) }
                    loadSerieSeason(slug, 1)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            serieDetailState = UiLoadState.Error(err.message ?: "No se pudo cargar la serie"),
                            serieEpisodiosState = UiLoadState.Idle,
                        )
                    }
                }
        }
    }

    fun loadSerieSeason(slug: String, season: Int) {
        _uiState.update {
            it.copy(
                selectedSeason = season,
                selectedEpisodeNumber = null,
                episodeServersState = UiLoadState.Idle,
                serieEpisodiosState = UiLoadState.Loading,
            )
        }
        viewModelScope.launch {
            runCatching { repo.getSerieEpisodios(slug, season).episodios }
                .onSuccess { eps ->
                    _uiState.update { it.copy(serieEpisodiosState = UiLoadState.Success(eps)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(serieEpisodiosState = UiLoadState.Error(err.message ?: "No se pudieron cargar los episodios"))
                    }
                }
        }
    }

    fun loadEpisodeServers(slug: String, season: Int, episodeNumber: Int) {
        _uiState.update {
            it.copy(
                selectedEpisodeNumber = episodeNumber,
                episodeServersState = UiLoadState.Loading,
            )
        }
        viewModelScope.launch {
            runCatching { repo.getSerieServidores(slug, season, episodeNumber) }
                .onSuccess { servers ->
                    _uiState.update { it.copy(episodeServersState = UiLoadState.Success(servers)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(episodeServersState = UiLoadState.Error(err.message ?: "Error al obtener servidores"))
                    }
                }
        }
    }

    fun closeDetail() {
        _uiState.update {
            it.copy(
                activeDetail = null,
                movieDetailState = UiLoadState.Idle,
                serieDetailState = UiLoadState.Idle,
                serieEpisodiosState = UiLoadState.Idle,
                episodeServersState = UiLoadState.Idle,
                selectedEpisodeNumber = null,
            )
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab, showingSettings = false, showingSearch = false) }
        if (tab == AppTab.MOVIES && !moviesRequested) {
            moviesRequested = true
            loadMovies(reset = true)
        } else if (tab == AppTab.SERIES && !seriesRequested) {
            seriesRequested = true
            loadSeries(reset = true)
        }
    }
    fun setSearchVisible(visible: Boolean) = _uiState.update { it.copy(showingSearch = visible, showingSettings = if (visible) false else it.showingSettings) }
    fun setSettingsVisible(visible: Boolean) = _uiState.update { it.copy(showingSettings = visible, showingSearch = if (visible) false else it.showingSearch) }

    fun setInterfaceMode(mode: InterfaceMode) {
        DeviceModeManager.saveMode(context, mode)
        _uiState.update { it.copy(interfaceMode = mode) }
    }

    fun setThemeMode(mode: ThemeMode) = _uiState.update { it.copy(themeMode = mode) }
    fun setPalette(palette: DynamicPaletteId) = _uiState.update { it.copy(paletteId = palette, useSystemDynamicColor = false) }
    fun setUseSystemDynamicColor(enabled: Boolean) = _uiState.update { it.copy(useSystemDynamicColor = enabled) }
    fun setExpressiveMotion(enabled: Boolean) = _uiState.update { it.copy(expressiveMotion = enabled) }
    fun clearSnackbar() = _uiState.update { it.copy(snackbarMessage = null) }
}
