package com.netxxus.go.util

import android.content.Context
import android.widget.Toast
import com.netxxus.go.core.NativeVault
import com.netxxus.go.core.ServidoresDecryptor
import com.netxxus.go.network.model.Canal
import com.netxxus.go.network.model.HomeItem
import com.netxxus.go.player.AgendaEmbedActivity
import com.netxxus.go.player.PlayerActivity

private val DIRECT_STREAM_EXTENSIONS = listOf(
    ".m3u8", ".mpd", ".mp4", ".m4v", ".webm", ".ts",
)

/**
 * Conserva la lógica real de Netxxus Go usando NativeVault.secret("tmdb_img_base").
 */
fun tmdbImageUrl(path: String?, size: String = "w500"): String? {
    val clean = path?.trim().orEmpty()
    if (clean.isEmpty()) return null
    if (clean.startsWith("http://") || clean.startsWith("https://")) return clean
    val base = runCatching { NativeVault.secret("tmdb_img_base") }
        .getOrDefault("https://image.tmdb.org/t/p/")
        .trimEnd('/')
    val normalized = if (clean.startsWith("/")) clean else "/$clean"
    return "$base/$size$normalized"
}

/**
 * Conserva la lógica real de candidatos de logos de canales usando NativeVault.secret("site_base_url") y "logo_base".
 */
fun channelLogoCandidates(logo: String?, slug: String?): List<String> = buildList {
    val cleanLogo = logo?.trim().orEmpty()
    val cleanSlug = slug?.trim().orEmpty()
    val siteBase = runCatching { NativeVault.secret("site_base_url") }.getOrDefault("").trimEnd('/')
    val logoBase = runCatching { NativeVault.secret("logo_base") }.getOrDefault("").trimEnd('/')

    if (cleanLogo.isNotEmpty()) {
        if (cleanLogo.startsWith("http://") || cleanLogo.startsWith("https://")) {
            add(cleanLogo)
        } else {
            if (logoBase.isNotEmpty()) add("$logoBase/${cleanLogo.trimStart('/')}")
            if (siteBase.isNotEmpty()) add("$siteBase/${cleanLogo.trimStart('/')}")
        }
    }
    if (cleanSlug.isNotEmpty()) {
        if (logoBase.isNotEmpty()) {
            add("$logoBase/$cleanSlug.png")
            add("$logoBase/$cleanSlug.webp")
        }
        if (siteBase.isNotEmpty()) {
            add("$siteBase/logos/$cleanSlug.png")
        }
    }
}.distinct()

fun isDirectStreamUrl(url: String): Boolean {
    val clean = url.substringBefore('?').substringBefore('#').lowercase()
    return DIRECT_STREAM_EXTENSIONS.any { clean.endsWith(it) }
}

/**
 * Regla real de reproducción de Netxxus Go:
 * - Si URL directa termina en .m3u8/.mpd/.mp4/.m4v/.webm/.ts -> PlayerActivity.startUrl(...)
 * - Sino -> AgendaEmbedActivity.intent(...)
 */
fun openVideoServer(context: Context, title: String, url: String) {
    val cleanUrl = url.trim()
    if (cleanUrl.isEmpty()) {
        Toast.makeText(context, "Señal no disponible", Toast.LENGTH_SHORT).show()
        return
    }
    if (isDirectStreamUrl(cleanUrl)) {
        PlayerActivity.startUrl(context, cleanUrl, title)
    } else {
        context.startActivity(AgendaEmbedActivity.intent(context, title, cleanUrl))
    }
}

fun openCanal(context: Context, canal: Canal) {
    PlayerActivity.startCanal(context, canal)
}

/**
 * Detecta si un HomeItem corresponde a un canal en vivo real.
 */
fun HomeItem.isChannelItem(): Boolean =
    dash.isNotBlank() || m3u8.isNotBlank() || embed.isNotBlank() ||
        tipo.equals("canal", ignoreCase = true) ||
        tipo.equals("tv", ignoreCase = true) ||
        tipo.equals("live", ignoreCase = true)

fun HomeItem.displayTitle(): String =
    titulo.ifBlank { nombre }.ifBlank { slug }

fun HomeItem.toCanal(): Canal = Canal(
    nombre = nombre.ifBlank { titulo },
    slug = slug,
    m3u8 = m3u8,
    dash = dash,
    key = key,
    key2 = key2,
    categoria = categoria,
    pais = pais,
    embed = embed,
    logo = logo.ifBlank { imgLogo },
    tipo = tipo,
)

/**
 * Detecta si un HomeItem / SearchItem corresponde a una serie.
 */
fun HomeItem.isSerieItem(): Boolean =
    tipo.equals("serie", ignoreCase = true) ||
        tipo.equals("series", ignoreCase = true) ||
        tipo.equals("tvshow", ignoreCase = true)

fun isSerieSearchType(tipo: String): Boolean =
    tipo.equals("serie", ignoreCase = true) ||
        tipo.equals("series", ignoreCase = true)

/**
 * Helpers aislados para ServidoresDecryptor.Server.
 * Declarado en README_INTEGRACION.md: ajustar estos 3 nombres de campo si difieren en tu clase real.
 */
fun ServidoresDecryptor.Server.displayLabel(): String =
    runCatching { this.nombre }.getOrNull()?.takeIf { it.isNotBlank() }
        ?: "Servidor"

fun ServidoresDecryptor.Server.streamUrl(): String =
    runCatching { this.url }.getOrDefault("")

fun ServidoresDecryptor.Server.metaLabel(): String =
    listOfNotNull(
        runCatching { this.idioma }.getOrNull()?.takeIf { it.isNotBlank() },
        runCatching { this.calidad }.getOrNull()?.takeIf { it.isNotBlank() },
        if (isDirectStreamUrl(streamUrl())) "Directo" else "Embed",
    ).joinToString(" · ")
