package com.netxxus.go.ui

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.netxxus.go.data.NetxxusSeedData
import com.netxxus.go.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NetxxusUiState(
    val activeTab: NavTab = NavTab.HOME,
    val homeCategory: HomeCategory = HomeCategory.PELIS_SERIES,
    val tvNavTab: TvNavTab = TvNavTab.HOME,
    val tvCategory: TvCategory = TvCategory.PELIS_SERIES,
    val showingTvGuide: Boolean = false,
    val myListTab: MyListTab = MyListTab.LIST,
    val showingSettings: Boolean = false,
    val showingProfiles: Boolean = false,
    val showingSearch: Boolean = false,
    val showingCast: Boolean = false,
    val selectedMedia: MediaItem? = null,
    val playbackSession: PlaybackSession? = null,
    val profiles: List<Profile> = NetxxusSeedData.profiles,
    val activeProfileId: String = NetxxusSeedData.profiles.first().id,
    val channels: List<LiveChannel> = NetxxusSeedData.channels,
    val mediaItems: List<MediaItem> = NetxxusSeedData.mediaItems,
    val matches: List<SportsMatch> = NetxxusSeedData.matches,
    val myListIds: Set<String> = setOf("med-sombras", "med-costa", "med-concierto"),
    val favoriteChannelIds: Set<String> = setOf("ch-nxt-1", "ch-sport-1", "ch-cineprime"),
    val continueWatching: List<ContinueWatchingEntry> = NetxxusSeedData.continueWatching,
    val recordings: List<RecordingItem> = NetxxusSeedData.recordings,
    val devices: List<CastDevice> = NetxxusSeedData.castDevices,
    val activeCastDeviceId: String? = null,
    val recentSearches: List<String> = listOf("Sombras del Puerto", "Fútbol en vivo"),
    val settings: AppSettings = AppSettings(),
    val snackbarMessage: String? = null,
) {
    val activeProfile: Profile
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()

    val visibleMedia: List<MediaItem>
        get() = mediaItems.filter { item ->
            if (activeProfile.isKids) {
                item.rating.order <= activeProfile.maxRating.order &&
                    (item.homeCategory == HomeCategory.KIDS || item.rating == AgeRating.ATP)
            } else {
                item.rating.order <= activeProfile.maxRating.order
            }
        }

    val visibleChannels: List<LiveChannel>
        get() = if (activeProfile.isKids) {
            channels.filter { it.category == ChannelCategory.KIDS || it.category == ChannelCategory.MUSICA }
        } else {
            channels
        }
}

/**
 * ViewModel central unidireccional (MVI/MVVM).
 * TODO: Inyectar tus casos de uso / Repository con Hilt o Koin.
 */
class NetxxusViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(NetxxusUiState())
    val uiState: StateFlow<NetxxusUiState> = _uiState.asStateFlow()

    fun selectTab(tab: NavTab) = _uiState.update { it.copy(activeTab = tab, showingSettings = false) }
    fun selectHomeCategory(cat: HomeCategory) = _uiState.update { it.copy(homeCategory = cat) }
    fun selectTvNavTab(tab: TvNavTab) = _uiState.update {
        it.copy(tvNavTab = tab, showingTvGuide = false, showingSettings = false)
    }
    fun selectTvCategory(cat: TvCategory) = _uiState.update { it.copy(tvCategory = cat) }
    fun setTvGuideVisible(visible: Boolean) = _uiState.update {
        it.copy(showingTvGuide = visible, showingSettings = false)
    }
    fun selectMyListTab(tab: MyListTab) = _uiState.update { it.copy(myListTab = tab) }

    fun setSettingsVisible(visible: Boolean) = _uiState.update { it.copy(showingSettings = visible) }
    fun setProfilesVisible(visible: Boolean) = _uiState.update { it.copy(showingProfiles = visible) }
    fun setSearchVisible(visible: Boolean) = _uiState.update { it.copy(showingSearch = visible) }
    fun setCastVisible(visible: Boolean) = _uiState.update { it.copy(showingCast = visible) }
    fun openMediaDetail(item: MediaItem?) = _uiState.update { it.copy(selectedMedia = item) }

    fun selectProfile(profileId: String) = _uiState.update { state ->
        val prof = state.profiles.firstOrNull { it.id == profileId } ?: return@update state
        state.copy(
            activeProfileId = profileId,
            homeCategory = if (prof.isKids) HomeCategory.KIDS else state.homeCategory,
            showingProfiles = false,
            snackbarMessage = "Perfil activo: ${prof.name}",
        )
    }

    fun addProfile(name: String, bg: Color, isKids: Boolean, maxRating: AgeRating, pinProtected: Boolean) {
        val newProf = Profile(
            id = "prof-${System.currentTimeMillis()}",
            name = name.trim(),
            avatarBg = bg,
            isKids = isKids,
            maxRating = if (isKids) AgeRating.R7 else maxRating,
            pinProtected = pinProtected,
        )
        _uiState.update {
            it.copy(
                profiles = it.profiles + newProf,
                snackbarMessage = "Perfil creado: ${newProf.name}",
            )
        }
    }

    fun toggleMyList(mediaId: String) = _uiState.update { state ->
        val exists = mediaId in state.myListIds
        state.copy(
            myListIds = if (exists) state.myListIds - mediaId else state.myListIds + mediaId,
            snackbarMessage = if (exists) "Quitado de Mi lista" else "Agregado a Mi lista",
        )
    }

    fun toggleFavoriteChannel(channelId: String) = _uiState.update { state ->
        val exists = channelId in state.favoriteChannelIds
        state.copy(
            favoriteChannelIds = if (exists) state.favoriteChannelIds - channelId else state.favoriteChannelIds + channelId,
            snackbarMessage = if (exists) "Canal quitado de favoritos" else "Canal agregado a favoritos",
        )
    }

    fun toggleMatchReminder(matchId: String) = _uiState.update { state ->
        val updated = state.matches.map {
            if (it.id == matchId) it.copy(hasReminder = !it.hasReminder) else it
        }
        state.copy(matches = updated, snackbarMessage = "Recordatorio actualizado")
    }

    fun scheduleRecording(channel: LiveChannel, program: ProgramItem) = _uiState.update { state ->
        if (state.recordings.any { it.title == program.title }) {
            return@update state.copy(snackbarMessage = "Este programa ya está programado")
        }
        val rec = RecordingItem(
            id = "rec-${System.currentTimeMillis()}",
            title = program.title,
            channelName = channel.name,
            dateLabel = "Hoy · ${program.timeLabel}",
            durationLabel = "${(program.endMinutes - program.startMinutes).coerceAtLeast(30)} min",
            sizeGb = 2.4,
            status = RecordingStatus.SCHEDULED,
            category = program.category,
        )
        state.copy(
            recordings = listOf(rec) + state.recordings,
            snackbarMessage = "Grabación programada: ${program.title}",
        )
    }

    fun deleteRecording(recordingId: String) = _uiState.update { state ->
        state.copy(
            recordings = state.recordings.filterNot { it.id == recordingId },
            snackbarMessage = "Grabación eliminada",
        )
    }

    fun removeContinueWatching(mediaId: String) = _uiState.update { state ->
        state.copy(
            continueWatching = state.continueWatching.filterNot { it.mediaId == mediaId },
            snackbarMessage = "Quitado de Continuar viendo",
        )
    }

    fun playMedia(item: MediaItem, startSec: Int = 0, episodeLabel: String? = null) = _uiState.update {
        it.copy(
            selectedMedia = null,
            playbackSession = PlaybackSession(
                title = if (episodeLabel != null) "${item.title} · $episodeLabel" else item.title,
                subtitle = item.subtitle.ifBlank { item.genres.joinToString(" · ") },
                mediaId = item.id,
                isLive = false,
                durationSec = item.durationSec,
                initialProgressSec = startSec,
                gradientColors = item.posterColors,
            ),
        )
    }

    fun playChannel(channel: LiveChannel) = _uiState.update {
        val current = channel.programs.firstOrNull { p ->
            NetxxusSeedData.NOW_MINUTES in p.startMinutes until p.endMinutes
        } ?: channel.programs.first()
        it.copy(
            playbackSession = PlaybackSession(
                title = "${channel.name} — ${current.title}",
                subtitle = "Canal ${channel.number} · En vivo",
                channelId = channel.id,
                isLive = true,
                gradientColors = listOf(channel.surfaceTint, Color(0xFF111619), channel.accentColor.copy(alpha = 0.35f)),
                streamUrl = channel.streamUrl,
            ),
        )
    }

    fun closePlayer(finalProgressSec: Int) = _uiState.update { state ->
        val session = state.playbackSession
        val updatedContinue = if (session?.mediaId != null && !session.isLive && finalProgressSec > 10) {
            listOf(ContinueWatchingEntry(session.mediaId, finalProgressSec)) +
                state.continueWatching.filterNot { it.mediaId == session.mediaId }
        } else {
            state.continueWatching
        }
        state.copy(playbackSession = null, continueWatching = updatedContinue)
    }

    fun selectCastDevice(deviceId: String?) = _uiState.update { state ->
        val dev = state.devices.firstOrNull { it.id == deviceId }
        state.copy(
            activeCastDeviceId = deviceId,
            showingCast = false,
            snackbarMessage = if (dev != null) "Transmitiendo a ${dev.name}" else "Transmisión finalizada",
        )
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) = _uiState.update {
        it.copy(settings = transform(it.settings))
    }

    fun saveSearch(term: String) = _uiState.update { state ->
        val clean = term.trim()
        if (clean.isEmpty()) return@update state
        state.copy(recentSearches = (listOf(clean) + state.recentSearches.filterNot { it == clean }).take(6))
    }

    fun clearRecentSearches() = _uiState.update { it.copy(recentSearches = emptyList()) }
    fun clearSnackbar() = _uiState.update { it.copy(snackbarMessage = null) }
}
