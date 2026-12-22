package com.netxxus.go.player

import android.content.Context
import android.content.Intent
import android.app.Activity
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.DefaultLoadControl
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.PlaybackException
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.drm.DefaultDrmSessionManager
import com.google.android.exoplayer2.drm.FrameworkMediaDrm
import com.google.android.exoplayer2.source.MediaSource
import com.google.android.exoplayer2.source.dash.DashMediaSource
import com.google.android.exoplayer2.source.hls.HlsMediaSource
import com.google.android.exoplayer2.source.ProgressiveMediaSource
import com.google.android.exoplayer2.ui.StyledPlayerView
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.google.android.exoplayer2.upstream.DefaultDataSource
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource
import com.netxxus.go.core.network.FlowTokenResolver
import com.netxxus.go.core.security.NativeVault
import com.netxxus.go.data.PelisJuanitaRepository
import com.netxxus.go.network.model.Canal
import com.netxxus.go.ui.theme.NetxxusGoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject

@AndroidEntryPoint
class PlayerActivity : ComponentActivity() {

    @Inject lateinit var flowResolver: FlowTokenResolver
    @Inject lateinit var repository: PelisJuanitaRepository
    private var isPlaybackActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NativeVault.checkpoint()
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setImmersiveMode()
        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_URL
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Netxxus Go"
        val canal = if (mode == MODE_CANAL) {
            Canal(
                nombre = intent.getStringExtra(EXTRA_TITLE) ?: "",
                dash = intent.getStringExtra(EXTRA_DASH) ?: "",
                m3u8 = intent.getStringExtra(EXTRA_M3U8) ?: "",
                key = intent.getStringExtra(EXTRA_KEY) ?: "",
                key2 = intent.getStringExtra(EXTRA_KEY2) ?: "",
                embed = intent.getStringExtra(EXTRA_EMBED) ?: ""
            )
        } else null
        val url = intent.getStringExtra(EXTRA_URL)
        val slug = intent.getStringExtra(EXTRA_SLUG)

        setContent {
            NetxxusGoTheme(darkTheme = true) {
                PlayerScreen(
                    title = title,
                    mode = mode,
                    canal = canal,
                    url = url,
                    slug = slug,
                    flowResolver = flowResolver,
                    repository = repository,
                    onPlaybackActiveChanged = { isPlaybackActive = it }
                )
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isPlaybackActive && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            try {
                val params = android.app.PictureInPictureParams.Builder()
                    .setAspectRatio(android.util.Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            } catch (_: Exception) { }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) setImmersiveMode()
    }

    private fun setImmersiveMode() {
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                window.setDecorFitsSystemWindows(false)
                window.insetsController?.hide(android.view.WindowInsets.Type.systemBars())
                window.insetsController?.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = (
                    android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                        or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    )
            }
        }
    }

    companion object {
        private const val EXTRA_MODE = "mode"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_URL = "url"
        private const val EXTRA_SLUG = "slug"
        private const val EXTRA_DASH = "dash"
        private const val EXTRA_M3U8 = "m3u8"
        private const val EXTRA_KEY = "key"
        private const val EXTRA_KEY2 = "key2"
        private const val EXTRA_EMBED = "embed"
        private const val MODE_CANAL = "canal"
        private const val MODE_MOVIE = "movie"
        private const val MODE_SERIE = "serie"
        private const val MODE_URL = "url"

        fun startCanal(context: Context, canal: Canal) {
            context.startActivity(Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_MODE, MODE_CANAL)
                putExtra(EXTRA_TITLE, canal.nombre)
                putExtra(EXTRA_DASH, canal.dash)
                putExtra(EXTRA_M3U8, canal.m3u8)
                putExtra(EXTRA_KEY, canal.key)
                putExtra(EXTRA_KEY2, canal.key2)
                putExtra(EXTRA_EMBED, canal.embed)
            })
        }

        fun startMovie(context: Context, slug: String, title: String) {
            context.startActivity(Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_MODE, MODE_MOVIE)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SLUG, slug)
            })
        }

        fun startSerie(context: Context, slug: String, title: String) {
            context.startActivity(Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_MODE, MODE_SERIE)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SLUG, slug)
            })
        }

        fun startUrl(context: Context, url: String, title: String) {
            context.startActivity(Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_MODE, MODE_URL)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_URL, url)
            })
        }
    }
}

@Composable
private fun PlayerScreen(
    title: String,
    mode: String,
    canal: Canal?,
    url: String?,
    slug: String?,
    flowResolver: FlowTokenResolver,
    repository: PelisJuanitaRepository,
    onPlaybackActiveChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var status by remember { mutableStateOf("Preparando reproduccion...") }
    var error by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<ExoPlayer?>(null) }
    var playerView by remember { mutableStateOf<StyledPlayerView?>(null) }
    var touchLocked by remember { mutableStateOf(false) }
    var showBrightness by remember { mutableStateOf(false) }
    var showVolume by remember { mutableStateOf(false) }
    var brightness by remember { mutableStateOf(0.5f) }
    var brightnessChanged by remember { mutableStateOf(false) }
    var volume by remember { mutableStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume) }
    var aspectIndex by remember { mutableStateOf(0) }
    val aspectModes = remember { listOf(AspectRatioFrameLayout.RESIZE_MODE_FIT, AspectRatioFrameLayout.RESIZE_MODE_ZOOM, AspectRatioFrameLayout.RESIZE_MODE_FILL) }
    val aspectLabels = listOf("Ajustar", "Zoom", "Llenar")
    val initialBrightness = remember(activity) { activity?.window?.attributes?.screenBrightness ?: -1f }

    LaunchedEffect(mode, canal?.slug, url, slug) {
        try {
            status = "Resolviendo stream..."
            val result = withContext(Dispatchers.IO) {
                when (mode) {
                    "canal" -> {
                        val c = canal ?: error("Canal invalido")
                        val finalUrl = when {
                            c.hasDash -> flowResolver.resolve(c.dash)
                            c.hasM3u8 -> c.m3u8
                            c.hasEmbed -> c.embed
                            else -> error("Canal sin stream")
                        }
                        PlayRequest(finalUrl, c.key, c.key2, c.hasDash)
                    }
                    "movie" -> {
                        val detail = repository.getMovieDetail(slug ?: error("Slug vacio"))
                        val server = detail.servers.firstOrNull { it.url.isNotBlank() } ?: error("No hay servidores disponibles")
                        PlayRequest(server.url, null, null, server.url.contains(".mpd"))
                    }
                    "serie" -> {
                        val detail = repository.getSerieDetail(slug ?: error("Slug vacio"))
                        val episodes = repository.getSerieEpisodios(detail.serie.slug, 1)
                        val ep = episodes.episodios.firstOrNull() ?: error("No hay episodios")
                        val servers = repository.getSerieServidores(detail.serie.slug, 1, ep.numero)
                        val server = servers.firstOrNull { it.url.isNotBlank() } ?: error("No hay servidores disponibles")
                        PlayRequest(server.url, null, null, server.url.contains(".mpd"))
                    }
                    else -> PlayRequest(url ?: error("URL vacia"), null, null, (url ?: "").contains(".mpd"))
                }
            }

            status = "Iniciando reproductor..."
            val ua = NativeVault.secret("ua_flow")
            val isLiveChannel = mode == "canal"
            val contentOrigin = if (isLiveChannel) NativeVault.secret("flow_portal_origin") else NativeVault.secret("site_base_url")
            val flowHeaders = mapOf(
                "Referer" to "$contentOrigin/",
                "Origin" to contentOrigin,
                "Accept-Language" to NativeVault.secret("accept_lang")
            )
            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(ua)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(if (isLiveChannel) 15000 else 10000)
                .setReadTimeoutMs(if (isLiveChannel) 30000 else 15000)
                .setDefaultRequestProperties(flowHeaders)

            val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
            val mediaPath = Uri.parse(result.url).path.orEmpty().lowercase()
            val isDash = result.isDash || mediaPath.endsWith(".mpd")
            val isHls = mediaPath.endsWith(".m3u8")
            val mediaItem = MediaItem.fromUri(Uri.parse(result.url))

            val hasDrm = !result.keyId.isNullOrBlank() && !result.key.isNullOrBlank()
            val source: MediaSource = if (hasDrm) {


                val apiKidB64 = toBase64UrlHex(result.keyId!!)
                val apiKeyB64 = toBase64UrlHex(result.key!!)
                val callback = object : com.google.android.exoplayer2.drm.MediaDrmCallback {
                    override fun executeProvisionRequest(
                        uuid: java.util.UUID,
                        request: com.google.android.exoplayer2.drm.ExoMediaDrm.ProvisionRequest
                    ): ByteArray = throw UnsupportedOperationException("ClearKey no requiere provisioning")

                    override fun executeKeyRequest(
                        uuid: java.util.UUID,
                        request: com.google.android.exoplayer2.drm.ExoMediaDrm.KeyRequest
                    ): ByteArray {
                        val requestedKids = mutableListOf<String>()
                        runCatching {
                            val kids = JSONObject(String(request.data, Charsets.UTF_8)).optJSONArray("kids")
                            if (kids != null) for (i in 0 until kids.length()) {
                                requestedKids.add(kids.getString(i))
                            }
                        }
                        val keys = JSONArray()


                        for (kid in (requestedKids + apiKidB64).distinct()) {
                            keys.put(JSONObject().apply {
                                put("kty", "oct")
                                put("k", apiKeyB64)
                                put("kid", kid)
                            })
                        }
                        return JSONObject().apply {
                            put("keys", keys)
                            put("type", "temporary")
                        }.toString().toByteArray(Charsets.UTF_8)
                    }
                }
                val drmMediaItem = mediaItem.buildUpon()
                    .setDrmConfiguration(MediaItem.DrmConfiguration.Builder(C.CLEARKEY_UUID).build())
                    .build()
                val drmMgr = DefaultDrmSessionManager.Builder()
                    .setUuidAndExoMediaDrmProvider(C.CLEARKEY_UUID, FrameworkMediaDrm.DEFAULT_PROVIDER)
                    .build(callback)
                when {
                    isDash -> DashMediaSource.Factory(dataSourceFactory).setDrmSessionManagerProvider { drmMgr }.createMediaSource(drmMediaItem)
                    isHls -> HlsMediaSource.Factory(dataSourceFactory).setDrmSessionManagerProvider { drmMgr }.createMediaSource(drmMediaItem)
                    else -> ProgressiveMediaSource.Factory(dataSourceFactory).setDrmSessionManagerProvider { drmMgr }.createMediaSource(drmMediaItem)
                }
            } else {
                when {
                    isDash -> DashMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem)
                    isHls -> HlsMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem)
                    else -> ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem)
                }
            }

            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    if (isLiveChannel) 3000 else 5000,
                    if (isLiveChannel) 15000 else 30000,
                    if (isLiveChannel) 1200 else 2500,
                    if (isLiveChannel) 2200 else 5000
                )
                .build()
            val trackSelector = DefaultTrackSelector(context)
            val exo = ExoPlayer.Builder(context)
                .setTrackSelector(trackSelector)
                .setLoadControl(loadControl)
                .build().apply {
                    videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                }
            var retryCount = 0
            exo.addListener(object : Player.Listener {
                override fun onPlayerError(err: PlaybackException) {
                    if (retryCount < 3) {
                        retryCount++
                        status = "Reconectando… ($retryCount/3)"
                        error = null
                        Handler(Looper.getMainLooper()).postDelayed({
                            if (player === exo) {
                                exo.prepare()
                                exo.playWhenReady = true
                            }
                        }, 1000L * retryCount)
                    } else {
                        status = ""
                        error = "No se pudo recuperar la reproducción (${err.errorCodeName})"
                    }
                }
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    onPlaybackActiveChanged(isPlaying)
                }
                override fun onRenderedFirstFrame() {
                    retryCount = 0
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        status = ""
                    }
                }
            })
            exo.setMediaSource(source)
            exo.prepare()
            exo.playWhenReady = true
            player = exo
            status = ""
        } catch (e: Exception) {
            error = e.message ?: e.toString()
            status = ""
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            player?.release()
            onPlaybackActiveChanged(false)
            if (brightnessChanged) activity?.let { a ->
                a.window.attributes = a.window.attributes.apply { screenBrightness = initialBrightness }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val p = player
        if (p != null) {
            AndroidView(
                factory = { ctx ->
                    val v = android.view.LayoutInflater.from(ctx).inflate(com.netxxus.go.R.layout.activity_player, null, false) as StyledPlayerView
                    v.player = p
                    v.resizeMode = aspectModes[aspectIndex]
                    playerView = v
                    v
                },
                update = { view ->
                    view.player = p
                    view.resizeMode = aspectModes[aspectIndex]
                    playerView = view
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top gradient scrim + title bar
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .align(Alignment.TopCenter)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                    )
                )
        )

        if (!touchLocked) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { (context as? Activity)?.finish() },
                    modifier = Modifier.background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                ) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Spacer(Modifier.size(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    val subtitle = when (mode) { "canal" -> "TV en vivo"; "movie" -> "Película"; "serie" -> "Serie"; else -> "Reproduciendo" }
                    Text(subtitle, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelMedium)
                }
                Row(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showBrightness = true }) { Icon(Icons.Filled.Brightness6, "Brillo", tint = Color.White) }
                    IconButton(onClick = { showVolume = true }) { Icon(Icons.Filled.VolumeUp, "Volumen", tint = Color.White) }
                    IconButton(onClick = {
                        aspectIndex = (aspectIndex + 1) % aspectModes.size
                        playerView?.resizeMode = aspectModes[aspectIndex]
                    }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.AspectRatio, "Relación de aspecto", tint = Color.White)
                            Text(aspectLabels[aspectIndex], color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    IconButton(onClick = { touchLocked = true }) { Icon(Icons.Filled.Lock, "Bloquear controles", tint = Color.White) }
                }
            }
        } else {
            Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = {}) })
            IconButton(
                onClick = { touchLocked = false },
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            ) {
                Icon(Icons.Filled.LockOpen, "Desbloquear controles", tint = Color.White)
            }
        }

        if (showBrightness) {
            AlertDialog(
                onDismissRequest = { showBrightness = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                title = { Text("Brillo") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ajustá el brillo de la pantalla", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(value = brightness, onValueChange = { value ->
                            brightness = value
                            brightnessChanged = true
                            activity?.let { a -> a.window.attributes = a.window.attributes.apply { screenBrightness = value } }
                        }, valueRange = 0.05f..1f)
                    }
                },
                confirmButton = { Button(onClick = { showBrightness = false }) { Text("Listo") } }
            )
        }

        if (showVolume) {
            AlertDialog(
                onDismissRequest = { showVolume = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                title = { Text("Volumen") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ajustá el volumen de reproducción", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(value = volume, onValueChange = { value ->
                            volume = value
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (value * maxVolume).toInt().coerceIn(0, maxVolume), 0)
                        }, valueRange = 0f..1f)
                    }
                },
                confirmButton = { Button(onClick = { showVolume = false }) { Text("Listo") } }
            )
        }

        if (status.isNotBlank() && error == null) {
            Box(Modifier.align(Alignment.Center).padding(24.dp)) {
                Column(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    androidx.compose.material3.CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(status, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(title, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (error != null) {
            Box(Modifier.align(Alignment.Center).padding(24.dp)) {
                Column(
                    modifier = Modifier
                        .background(Color(0xFF1A1010).copy(alpha = 0.94f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("No se pudo reproducir", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Comprueba la conexión o cambia de servidor.", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
                    Text(title, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                    Button(onClick = {
                        error = null
                        status = "Reintentando…"
                        player?.prepare()
                        player?.playWhenReady = true
                    }) { Text("Reintentar") }
                }
            }
        }
    }
}

private data class PlayRequest(
    val url: String,
    val keyId: String?,
    val key: String?,
    val isDash: Boolean
)

private fun toBase64UrlHex(hex: String): String {
    val clean = hex.trim().replace(Regex("[^0-9a-fA-F]"), "")
    require(clean.isNotEmpty() && clean.length % 2 == 0) { "Clave ClearKey hexadecimal inválida" }
    val bytes = clean.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
}
