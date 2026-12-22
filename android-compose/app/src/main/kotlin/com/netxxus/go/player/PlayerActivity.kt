package com.netxxus.go.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Base64
import android.util.Rational
import android.view.LayoutInflater
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.DefaultLoadControl
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.PlaybackException
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.audio.AudioAttributes
import com.google.android.exoplayer2.drm.DefaultDrmSessionManager
import com.google.android.exoplayer2.drm.ExoMediaDrm
import com.google.android.exoplayer2.drm.FrameworkMediaDrm
import com.google.android.exoplayer2.drm.MediaDrmCallback
import com.google.android.exoplayer2.source.MediaSource
import com.google.android.exoplayer2.source.ProgressiveMediaSource
import com.google.android.exoplayer2.source.dash.DashMediaSource
import com.google.android.exoplayer2.source.hls.HlsMediaSource
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout
import com.google.android.exoplayer2.ui.StyledPlayerView
import com.google.android.exoplayer2.upstream.DefaultDataSource
import com.google.android.exoplayer2.upstream.DefaultHttpDataSource
import com.netxxus.go.R
import com.netxxus.go.core.network.FlowTokenResolver
import com.netxxus.go.core.security.NativeVault
import com.netxxus.go.data.PelisJuanitaRepository
import com.netxxus.go.network.model.Canal
import com.netxxus.go.ui.theme.NetxxusGoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject
import kotlin.math.roundToInt

@AndroidEntryPoint
class PlayerActivity : ComponentActivity() {

    @Inject lateinit var flowResolver: FlowTokenResolver
    @Inject lateinit var repository: PelisJuanitaRepository
    private var isPlaybackActive = false
    private var isInPipMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NativeVault.checkpoint()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setImmersiveMode()

        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_URL
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Netxxus Go"
        val slug = intent.getStringExtra(EXTRA_SLUG)
        val canal = if (mode == MODE_CANAL) {
            Canal(
                nombre = title,
                slug = slug.orEmpty(),
                dash = intent.getStringExtra(EXTRA_DASH).orEmpty(),
                m3u8 = intent.getStringExtra(EXTRA_M3U8).orEmpty(),
                key = intent.getStringExtra(EXTRA_KEY).orEmpty(),
                key2 = intent.getStringExtra(EXTRA_KEY2).orEmpty(),
                embed = intent.getStringExtra(EXTRA_EMBED).orEmpty(),
            )
        } else null
        val url = intent.getStringExtra(EXTRA_URL)

        setContent {
            NetxxusGoTheme(darkTheme = true) {
                PlayerScreen(
                    title = title,
                    mode = mode,
                    canal = canal,
                    url = url,
                    slug = slug,
                    isInPipMode = isInPipMode,
                    flowResolver = flowResolver,
                    repository = repository,
                    onPlaybackActiveChanged = { isPlaybackActive = it },
                )
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isFinishing && isPlaybackActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
        if (!isInPictureInPictureMode) setImmersiveMode()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !isInPipMode) setImmersiveMode()
    }

    private fun setImmersiveMode() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.setDecorFitsSystemWindows(false)
                window.insetsController?.hide(WindowInsets.Type.systemBars())
                window.insetsController?.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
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
                putExtra(EXTRA_SLUG, canal.slug)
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
    isInPipMode: Boolean,
    flowResolver: FlowTokenResolver,
    repository: PelisJuanitaRepository,
    onPlaybackActiveChanged: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var status by remember { mutableStateOf("Preparando reproducción…") }
    var isBuffering by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var retryTrigger by remember { mutableIntStateOf(0) }

    var player by remember { mutableStateOf<ExoPlayer?>(null) }
    var playerView by remember { mutableStateOf<StyledPlayerView?>(null) }
    var controlsVisible by remember { mutableStateOf(true) }
    var touchLocked by remember { mutableStateOf(false) }
    var showBrightness by remember { mutableStateOf(false) }
    var showVolume by remember { mutableStateOf(false) }

    val initialBrightness = remember(activity) { activity?.window?.attributes?.screenBrightness ?: -1f }
    var brightness by remember {
        mutableFloatStateOf(
            if (initialBrightness in 0.05f..1f) initialBrightness
            else runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
            }.getOrDefault(0.6f).coerceIn(0.05f, 1f),
        )
    }
    var brightnessChanged by remember { mutableStateOf(false) }
    var volume by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume,
        )
    }
    var aspectIndex by remember { mutableIntStateOf(0) }
    val aspectModes = remember {
        listOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT,
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
            AspectRatioFrameLayout.RESIZE_MODE_FILL,
        )
    }
    val aspectLabels = remember { listOf("Ajustar", "Zoom", "Llenar") }
    val retryHandler = remember { Handler(Looper.getMainLooper()) }
    val retryFocusRequester = remember { FocusRequester() }

    // Al estar bloqueado, el botón Atrás desbloquea en vez de salir por accidente.
    BackHandler(enabled = touchLocked) {
        touchLocked = false
        controlsVisible = true
    }

    // Auto-ocultar barra superior tras 4.5s cuando reproduce sin diálogos abiertos.
    LaunchedEffect(controlsVisible, isPlaying, touchLocked, showBrightness, showVolume, error) {
        if (controlsVisible && isPlaying && !touchLocked && !showBrightness && !showVolume && error == null) {
            delay(4500L)
            controlsVisible = false
        }
    }

    // Foco automático para control remoto D-pad en Android TV cuando hay error.
    LaunchedEffect(error) {
        if (error != null) {
            runCatching { retryFocusRequester.requestFocus() }
        }
    }

    // Pausar cuando la app pasa a segundo plano fuera de PiP.
    DisposableEffect(lifecycleOwner, player, isInPipMode) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (!isInPipMode) {
                        player?.playWhenReady = false
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(mode, canal?.slug, url, slug, retryTrigger) {
        retryHandler.removeCallbacksAndMessages(null)
        player?.release()
        player = null
        error = null
        isBuffering = false
        status = "Resolviendo señal…"
        controlsVisible = true

        try {
            val result = withContext(Dispatchers.IO) {
                when (mode) {
                    "canal" -> {
                        val c = canal ?: error("Canal inválido")
                        val finalUrl = when {
                            c.hasDash -> flowResolver.resolve(c.dash)
                            c.hasM3u8 -> c.m3u8
                            c.hasEmbed -> c.embed
                            else -> error("Canal sin señal disponible")
                        }
                        PlayRequest(finalUrl, c.key, c.key2, c.hasDash, fromEmbedFallback = !c.hasDash && !c.hasM3u8 && c.hasEmbed)
                    }
                    "movie" -> {
                        val detail = repository.getMovieDetail(slug ?: error("Slug vacío"))
                        val server = detail.servers.firstOrNull { it.url.isNotBlank() }
                            ?: error("No hay servidores disponibles")
                        PlayRequest(server.url, null, null, server.url.contains(".mpd"))
                    }
                    "serie" -> {
                        val detail = repository.getSerieDetail(slug ?: error("Slug vacío"))
                        val episodes = repository.getSerieEpisodios(detail.serie.slug, 1)
                        val ep = episodes.episodios.firstOrNull() ?: error("No hay episodios")
                        val servers = repository.getSerieServidores(detail.serie.slug, 1, ep.numero)
                        val server = servers.firstOrNull { it.url.isNotBlank() }
                            ?: error("No hay servidores disponibles")
                        PlayRequest(server.url, null, null, server.url.contains(".mpd"))
                    }
                    else -> {
                        val direct = url ?: error("URL vacía")
                        PlayRequest(direct, null, null, direct.contains(".mpd"))
                    }
                }
            }

            // Si el canal solo tiene embed web (sin dash ni m3u8), delegar a AgendaEmbedActivity en lugar de fallar en ExoPlayer.
            if (result.fromEmbedFallback) {
                context.startActivity(AgendaEmbedActivity.intent(context, title, result.url))
                activity?.finish()
                return@LaunchedEffect
            }

            status = "Iniciando reproductor…"
            val ua = NativeVault.secret("ua_flow")
            val isLiveChannel = mode == "canal"
            val contentOrigin = if (isLiveChannel) {
                NativeVault.secret("flow_portal_origin")
            } else {
                NativeVault.secret("site_base_url")
            }
            val headers = mapOf(
                "Referer" to "$contentOrigin/",
                "Origin" to contentOrigin,
                "Accept-Language" to NativeVault.secret("accept_lang"),
            )
            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(ua)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(if (isLiveChannel) 15000 else 10000)
                .setReadTimeoutMs(if (isLiveChannel) 30000 else 15000)
                .setDefaultRequestProperties(headers)

            val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
            val mediaPath = Uri.parse(result.url).path.orEmpty().lowercase()
            val isDash = result.isDash || mediaPath.endsWith(".mpd")
            val isHls = mediaPath.endsWith(".m3u8")
            val mediaItem = MediaItem.fromUri(Uri.parse(result.url))

            val hasDrm = !result.keyId.isNullOrBlank() && !result.key.isNullOrBlank()
            val source: MediaSource = if (hasDrm) {
                val apiKidB64 = toBase64UrlHex(result.keyId!!)
                val apiKeyB64 = toBase64UrlHex(result.key!!)
                val callback = object : MediaDrmCallback {
                    override fun executeProvisionRequest(
                        uuid: UUID,
                        request: ExoMediaDrm.ProvisionRequest,
                    ): ByteArray = throw UnsupportedOperationException("ClearKey no requiere provisioning")

                    override fun executeKeyRequest(
                        uuid: UUID,
                        request: ExoMediaDrm.KeyRequest,
                    ): ByteArray {
                        val requestedKids = mutableListOf<String>()
                        runCatching {
                            val kids = JSONObject(String(request.data, Charsets.UTF_8)).optJSONArray("kids")
                            if (kids != null) {
                                for (i in 0 until kids.length()) {
                                    requestedKids.add(kids.getString(i))
                                }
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
                    isDash -> DashMediaSource.Factory(dataSourceFactory)
                        .setDrmSessionManagerProvider { drmMgr }
                        .createMediaSource(drmMediaItem)
                    isHls -> HlsMediaSource.Factory(dataSourceFactory)
                        .setDrmSessionManagerProvider { drmMgr }
                        .createMediaSource(drmMediaItem)
                    else -> ProgressiveMediaSource.Factory(dataSourceFactory)
                        .setDrmSessionManagerProvider { drmMgr }
                        .createMediaSource(drmMediaItem)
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
                    if (isLiveChannel) 2200 else 5000,
                )
                .build()
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build()

            val exo = ExoPlayer.Builder(context)
                .setTrackSelector(DefaultTrackSelector(context))
                .setLoadControl(loadControl)
                .setAudioAttributes(audioAttrs, true)
                .setHandleAudioBecomingNoisy(true)
                .build().apply {
                    videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                }

            var retryCount = 0
            exo.addListener(object : Player.Listener {
                override fun onPlayerError(err: PlaybackException) {
                    isBuffering = false
                    if (retryCount < 3) {
                        retryCount++
                        status = "Reconectando… ($retryCount/3)"
                        error = null
                        retryHandler.removeCallbacksAndMessages(null)
                        retryHandler.postDelayed({
                            if (player === exo) {
                                exo.prepare()
                                exo.playWhenReady = true
                            }
                        }, 1000L * retryCount)
                    } else {
                        status = ""
                        controlsVisible = true
                        error = "No se pudo recuperar la reproducción (${err.errorCodeName})"
                    }
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    onPlaybackActiveChanged(playing)
                    if (!playing && error == null) controlsVisible = true
                }

                override fun onRenderedFirstFrame() {
                    retryCount = 0
                    status = ""
                    isBuffering = false
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING && status.isBlank() && error == null
                    if (playbackState == Player.STATE_READY) {
                        status = ""
                        isBuffering = false
                    }
                }
            })

            exo.setMediaSource(source)
            exo.prepare()
            exo.playWhenReady = true
            player = exo
            status = ""
        } catch (e: Exception) {
            error = e.message ?: "Error al iniciar la señal"
            status = ""
            isBuffering = false
            controlsVisible = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            retryHandler.removeCallbacksAndMessages(null)
            player?.release()
            player = null
            onPlaybackActiveChanged(false)
            if (brightnessChanged) {
                activity?.let { a ->
                    a.window.attributes = a.window.attributes.apply {
                        screenBrightness = initialBrightness
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val p = player
        if (p != null) {
            AndroidView(
                factory = { ctx ->
                    (LayoutInflater.from(ctx).inflate(R.layout.activity_player, null, false) as StyledPlayerView).apply {
                        this.player = p
                        resizeMode = aspectModes[aspectIndex]
                        useController = !touchLocked && !isInPipMode
                        setControllerVisibilityListener(
                            StyledPlayerView.ControllerVisibilityListener { visibility ->
                                if (!touchLocked && !isInPipMode) {
                                    controlsVisible = visibility == View.VISIBLE
                                }
                            },
                        )
                        playerView = this
                    }
                },
                update = { view ->
                    view.player = p
                    view.resizeMode = aspectModes[aspectIndex]
                    view.useController = !touchLocked && !isInPipMode
                    playerView = view
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Ocultar overlays al estar en PiP para dejar solo el video limpio.
        if (!isInPipMode) {
            // Capa de toque para volver a mostrar controles si están ocultos.
            if (!touchLocked && !controlsVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = {
                                controlsVisible = true
                                playerView?.showController()
                            })
                        },
                )
            }

            // Gradiente y barra superior animada.
            AnimatedVisibility(
                visible = !touchLocked && controlsVisible,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.84f), Color.Transparent),
                            ),
                        )
                        .displayCutoutPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerActionIcon(
                            onClick = { activity?.finish() },
                            containerColor = Color.White.copy(alpha = 0.12f),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = Color.White,
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (mode == "canal") {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                }
                                val subtitle = when (mode) {
                                    "canal" -> "EN VIVO"
                                    "movie" -> "Película"
                                    "serie" -> "Serie"
                                    else -> "Reproduciendo"
                                }
                                Text(
                                    text = subtitle,
                                    color = if (mode == "canal") {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White.copy(alpha = 0.72f)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (mode == "canal") FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Black.copy(alpha = 0.42f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlayerActionIcon(onClick = { showBrightness = true }) {
                                    Icon(Icons.Filled.Brightness6, "Brillo", tint = Color.White)
                                }
                                PlayerActionIcon(onClick = {
                                    volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
                                    showVolume = true
                                }) {
                                    Icon(
                                        if (volume <= 0.01f) Icons.AutoMirrored.Filled.VolumeOff
                                        else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Volumen",
                                        tint = Color.White,
                                    )
                                }
                                PlayerActionIcon(onClick = {
                                    aspectIndex = (aspectIndex + 1) % aspectModes.size
                                    playerView?.resizeMode = aspectModes[aspectIndex]
                                }) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            Icons.Filled.AspectRatio,
                                            contentDescription = "Relación de aspecto",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = aspectLabels[aspectIndex],
                                            color = Color.White.copy(alpha = 0.9f),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                                PlayerActionIcon(onClick = {
                                    touchLocked = true
                                    controlsVisible = false
                                    playerView?.hideController()
                                }) {
                                    Icon(Icons.Filled.Lock, "Bloquear controles", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Bloqueo táctil real: oculta el controlador y captura toques hasta desbloquear.
            if (touchLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) { detectTapGestures(onTap = {}) },
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .displayCutoutPadding()
                        .padding(16.dp),
                ) {
                    PlayerActionIcon(
                        onClick = {
                            touchLocked = false
                            controlsVisible = true
                            playerView?.showController()
                        },
                        containerColor = Color.Black.copy(alpha = 0.65f),
                    ) {
                        Icon(Icons.Filled.LockOpen, "Desbloquear controles", tint = Color.White)
                    }
                }
            }

            if (showBrightness) {
                AlertDialog(
                    onDismissRequest = { showBrightness = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = { Text("Brillo · ${(brightness * 100).roundToInt()}%") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Ajustá el brillo de la pantalla",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = brightness,
                                onValueChange = { value ->
                                    brightness = value
                                    brightnessChanged = true
                                    activity?.let { a ->
                                        a.window.attributes = a.window.attributes.apply {
                                            screenBrightness = value
                                        }
                                    }
                                },
                                valueRange = 0.05f..1f,
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            brightnessChanged = false
                            activity?.let { a ->
                                a.window.attributes = a.window.attributes.apply {
                                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                                }
                            }
                            showBrightness = false
                        }) { Text("Auto") }
                    },
                    confirmButton = { Button(onClick = { showBrightness = false }) { Text("Listo") } },
                )
            }

            if (showVolume) {
                AlertDialog(
                    onDismissRequest = { showVolume = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = { Text("Volumen · ${(volume * 100).roundToInt()}%") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Ajustá el volumen de reproducción",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = volume,
                                onValueChange = { value ->
                                    volume = value
                                    audioManager.setStreamVolume(
                                        AudioManager.STREAM_MUSIC,
                                        (value * maxVolume).roundToInt().coerceIn(0, maxVolume),
                                        0,
                                    )
                                },
                                valueRange = 0f..1f,
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            val next = if (volume > 0.01f) 0f else 0.5f
                            volume = next
                            audioManager.setStreamVolume(
                                AudioManager.STREAM_MUSIC,
                                (next * maxVolume).roundToInt().coerceIn(0, maxVolume),
                                0,
                            )
                        }) { Text(if (volume > 0.01f) "Silenciar" else "Activar") }
                    },
                    confirmButton = { Button(onClick = { showVolume = false }) { Text("Listo") } },
                )
            }

            // Indicador de carga inicial / reconexión / buffering.
            if ((status.isNotBlank() || isBuffering) && error == null) {
                Box(modifier = Modifier.align(Alignment.Center).padding(24.dp)) {
                    if (status.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.Black.copy(alpha = 0.62f))
                                .padding(horizontal = 26.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(status, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text(
                                title,
                                color = Color.White.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Estado de error con reintento real (vuelve a resolver stream si player == null).
            val errorText = error
            if (errorText != null) {
                Box(modifier = Modifier.align(Alignment.Center).padding(24.dp)) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF14171C).copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 26.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                "No se pudo reproducir",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                errorText,
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                title,
                                color = Color.White.copy(alpha = 0.55f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val activePlayer = player
                                        if (activePlayer != null) {
                                            error = null
                                            status = "Reintentando…"
                                            activePlayer.prepare()
                                            activePlayer.playWhenReady = true
                                        } else {
                                            retryTrigger++
                                        }
                                    },
                                    modifier = Modifier.focusRequester(retryFocusRequester),
                                ) {
                                    Icon(
                                        Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reintentar")
                                }
                                OutlinedButton(onClick = { activity?.finish() }) {
                                    Text("Volver", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerActionIcon(
    onClick: () -> Unit,
    containerColor: Color = Color.Transparent,
    content: @Composable () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(14.dp),
            )
            .onFocusChanged { focused = it.isFocused },
    ) {
        content()
    }
}

private data class PlayRequest(
    val url: String,
    val keyId: String?,
    val key: String?,
    val isDash: Boolean,
    val fromEmbedFallback: Boolean = false,
)

private fun toBase64UrlHex(hex: String): String {
    val clean = hex.trim().replace(Regex("[^0-9a-fA-F]"), "")
    require(clean.isNotEmpty() && clean.length % 2 == 0) { "Clave ClearKey hexadecimal inválida" }
    val bytes = clean.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
}
