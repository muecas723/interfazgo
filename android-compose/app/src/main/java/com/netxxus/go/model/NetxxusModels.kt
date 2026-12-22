package com.netxxus.go.model

import androidx.compose.ui.graphics.Color

enum class NavTab(val label: String) {
    HOME("Inicio"),
    LIVE("TV en vivo"),
    MY_LIST("Mi Netxxus"),
    CATALOG("Catálogo"),
}

enum class HomeCategory(val label: String) {
    PELIS_SERIES("Pelis y Series"),
    DEPORTES("Deportes"),
    MUSICA("Música"),
    KIDS("Kids"),
}

enum class MyListTab(val label: String) {
    LIST("Mi lista"),
    CONTINUE("Continuar viendo"),
    RECORDINGS("Grabaciones"),
}

enum class ThemeMode(val label: String) {
    DARK("Oscuro"),
    LIGHT("Claro"),
    SYSTEM("Sistema"),
}

enum class AppUiMode(val label: String) {
    AUTO("Automático"),
    PHONE("Celular (Vertical)"),
    TV("TV (Horizontal)"),
}

enum class TvNavTab(val label: String) {
    HOME("Inicio"),
    MY_NETXXUS("Mi Netxxus"),
    SEARCH("Buscar"),
}

enum class TvCategory(val label: String) {
    PROGRAMAS("Programas"),
    PELIS_SERIES("Pelis y Series"),
    DEPORTES("Deportes"),
    MUSICA("Música"),
    KIDS("Kids"),
}

enum class DynamicPaletteId(val title: String, val subtitle: String, val swatch: Color) {
    ESMERALDA("Esmeralda Netxxus", "Verde original Netxxus", Color(0xFF17D496)),
    ZAFIRO("Zafiro Nocturno", "Azul cine nocturno", Color(0xFF6CB0FF)),
    AMBAR("Ámbar Solar", "Dorado cálido solar", Color(0xFFF5B942)),
    CORAL("Coral Expresivo", "Coral vibrante M3", Color(0xFFFF8C75)),
    VIOLETA("Violeta Estudio", "Violeta suave estudio", Color(0xFFBAA3FF)),
}

enum class ContentKind { MOVIE, SERIES, CONCERT, KIDS, SPORT }

enum class ChannelCategory(val label: String) {
    TODOS("Todos"),
    NOTICIAS("Noticias"),
    DEPORTES("Deportes"),
    CINE("Cine y Series"),
    MUSICA("Música"),
    KIDS("Kids"),
}

enum class AgeRating(val label: String, val order: Int) {
    ATP("ATP", 0),
    R7("7+", 1),
    R13("13+", 2),
    R16("16+", 3),
    R18("18+", 4),
}

enum class StreamingQuality(val label: String) {
    AUTO("Auto"),
    UHD_4K("4K UHD"),
    HD_1080("1080p HD"),
    HD_720("720p"),
    SD_480("480p"),
}

data class Profile(
    val id: String,
    val name: String,
    val avatarBg: Color,
    val isKids: Boolean = false,
    val maxRating: AgeRating = AgeRating.R18,
    val pinProtected: Boolean = false,
)

data class ProgramItem(
    val id: String,
    val title: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val timeLabel: String,
    val category: String,
    val description: String,
    val isLive: Boolean = false,
)

data class LiveChannel(
    val id: String,
    val number: String,
    val name: String,
    val shortMark: String,
    val category: ChannelCategory,
    val accentColor: Color,
    val surfaceTint: Color,
    val isFavorite: Boolean = false,
    val programs: List<ProgramItem>,
    val streamUrl: String = "", // TODO: cablear URL HLS/DASH real
)

data class Episode(
    val id: String,
    val season: Int,
    val number: Int,
    val title: String,
    val durationMin: Int,
    val synopsis: String,
    val streamUrl: String = "", // TODO: cablear URL del episodio
)

data class MediaItem(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val kind: ContentKind,
    val homeCategory: HomeCategory,
    val genres: List<String>,
    val year: Int,
    val durationLabel: String,
    val durationSec: Int,
    val rating: AgeRating,
    val score: Double,
    val audioLabel: String,
    val qualityLabel: String,
    val synopsis: String,
    val cast: List<String>,
    val posterColors: List<Color>,
    val imageUrl: String? = null, // TODO: cargar con Coil AsyncImage
    val isHero: Boolean = false,
    val isTrending: Boolean = false,
    val isNew: Boolean = false,
    val episodes: List<Episode> = emptyList(),
)

data class SportsMatch(
    val id: String,
    val tournament: String,
    val isClausura: Boolean,
    val channelId: String,
    val channelName: String,
    val homeTeam: String,
    val homeShort: String,
    val homeColor: Color,
    val awayTeam: String,
    val awayShort: String,
    val awayColor: Color,
    val dateTimeLabel: String,
    val statusLabel: String,
    val isLive: Boolean,
    val scoreText: String? = null,
    val hasReminder: Boolean = false,
)

enum class RecordingStatus { RECORDING, COMPLETED, SCHEDULED }

data class RecordingItem(
    val id: String,
    val title: String,
    val channelName: String,
    val dateLabel: String,
    val durationLabel: String,
    val sizeGb: Double,
    val status: RecordingStatus,
    val category: String,
)

data class CastDevice(
    val id: String,
    val name: String,
    val room: String,
    val available: Boolean,
)

data class ContinueWatchingEntry(
    val mediaId: String,
    val progressSec: Int,
    val episodeLabel: String? = null,
)

data class AppSettings(
    val uiMode: AppUiMode = AppUiMode.AUTO,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicPalette: DynamicPaletteId = DynamicPaletteId.ESMERALDA,
    val useSystemDynamicColor: Boolean = true,
    val expressiveMotion: Boolean = true,
    val wifiQuality: StreamingQuality = StreamingQuality.UHD_4K,
    val autoplayNext: Boolean = true,
    val skipIntro: Boolean = true,
    val wifiOnlyDownloads: Boolean = true,
    val parentalPin: String = "1234",
    val requirePinForAdult: Boolean = false,
    val pushReminders: Boolean = true,
)

data class PlaybackSession(
    val title: String,
    val subtitle: String,
    val mediaId: String? = null,
    val channelId: String? = null,
    val isLive: Boolean = false,
    val durationSec: Int = 3600,
    val initialProgressSec: Int = 0,
    val gradientColors: List<Color>,
    val streamUrl: String = "",
)
