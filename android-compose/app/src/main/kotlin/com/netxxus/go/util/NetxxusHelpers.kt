package com.netxxus.go.util

import android.content.Context
import android.net.Uri
import android.widget.Toast
import com.netxxus.go.core.crypto.ServidoresDecryptor
import com.netxxus.go.core.security.NativeVault
import com.netxxus.go.network.model.Canal
import com.netxxus.go.network.model.HomeItem
import com.netxxus.go.player.AgendaEmbedActivity
import com.netxxus.go.player.PlayerActivity

private val DIRECT_STREAM_EXTENSIONS = listOf(
    ".m3u8", ".mpd", ".mp4", ".m4v", ".webm", ".ts",
)

// Caché en memoria para evitar llamadas JNI repetidas a NativeVault.secret() en cada card durante el scroll.
@Volatile private var cachedTmdbBase: String? = null
@Volatile private var cachedSiteBase: String? = null
@Volatile private var cachedLogoBase: String? = null

fun invalidateMediaUrlCache() {
    cachedTmdbBase = null
    cachedSiteBase = null
    cachedLogoBase = null
}

private fun tmdbBaseUrl(): String {
    cachedTmdbBase?.let { return it }
    val resolved = runCatching { NativeVault.secret("tmdb_img_base") }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?.trimEnd('/')
        ?: "https://image.tmdb.org/t/p"
    cachedTmdbBase = resolved
    return resolved
}

private fun siteBaseUrl(): String {
    cachedSiteBase?.let { return it }
    val resolved = runCatching { NativeVault.secret("site_base_url") }
        .getOrDefault("")
        .trimEnd('/')
    if (resolved.isNotEmpty()) cachedSiteBase = resolved
    return resolved
}

private fun logoBaseUrl(): String {
    cachedLogoBase?.let { return it }
    val resolved = runCatching { NativeVault.secret("logo_base") }
        .getOrDefault("")
        .trimEnd('/')
    if (resolved.isNotEmpty()) cachedLogoBase = resolved
    return resolved
}

/**
 * Conserva la lógica real de Netxxus Go usando NativeVault.secret("tmdb_img_base") cacheado en memoria.
 */
fun tmdbImageUrl(path: String?, size: String = "w500"): String? {
    val clean = path?.trim().orEmpty()
    if (clean.isEmpty()) return null
    if (clean.startsWith("http://") || clean.startsWith("https://")) return clean
    val base = tmdbBaseUrl()
    val normalized = if (clean.startsWith("/")) clean else "/$clean"
    return "$base/$size$normalized"
}

/**
 * Conserva la lógica real de candidatos de logos de canales usando NativeVault cacheado en memoria.
 */
fun channelLogoCandidates(logo: String?, slug: String?): List<String> = buildList {
    val cleanLogo = logo?.trim().orEmpty()
    val cleanSlug = slug?.trim().orEmpty()
    val siteBase = siteBaseUrl()
    val logoBase = logoBaseUrl()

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

private fun isHttpUrl(url: String): Boolean {
    val scheme = runCatching { Uri.parse(url).scheme?.lowercase() }.getOrNull()
    return scheme == "http" || scheme == "https"
}

/**
 * Regla real de reproducción de Netxxus Go:
 * - Solo admite URLs http/https válidas.
 * - Si URL directa termina en .m3u8/.mpd/.mp4/.m4v/.webm/.ts -> PlayerActivity.startUrl(...)
 * - Sino -> AgendaEmbedActivity.intent(...)
 */
fun openVideoServer(context: Context, title: String, url: String) {
    val cleanUrl = url.trim()
    if (cleanUrl.isEmpty() || !isHttpUrl(cleanUrl)) {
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
 * Iniciales seguras para placeholders cuando no carga imagen remota.
 */
fun safeInitials(text: String): String =
    text.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "NX" }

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
 * Helpers aislados para el contrato real ServidoresDecryptor.Server:
 * data class Server(id, slug, url, idioma, calidad, serverName, serverNameAlt) { val displayName }
 */
fun ServidoresDecryptor.Server.displayLabel(): String =
    displayName.ifBlank { "Servidor" }

fun ServidoresDecryptor.Server.streamUrl(): String =
    url.trim()

fun ServidoresDecryptor.Server.metaLabel(): String =
    listOfNotNull(
        idioma.takeIf { it.isNotBlank() },
        calidad.takeIf { it.isNotBlank() },
        if (isDirectStreamUrl(streamUrl())) "Directo" else "Embed",
    ).joinToString(" · ")
