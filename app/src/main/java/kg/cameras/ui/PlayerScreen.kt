package kg.cameras.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import kg.cameras.R
import kg.cameras.data.Camera
import kg.cameras.data.CameraRepository
import kg.cameras.data.StreamType
import kg.cameras.data.Weather
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    camera: Camera,
    isFavorite: Boolean,
    viewModel: MainViewModel,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
) {
    val lang = currentLang()
    val activity = LocalContext.current.findActivity()
    var fullscreen by rememberSaveable { mutableStateOf(false) }

    // Полноэкранный режим: горизонтальная ориентация и скрытые системные панели
    LaunchedEffect(fullscreen) { activity?.setFullscreen(fullscreen) }
    DisposableEffect(Unit) { onDispose { activity?.setFullscreen(false) } }
    androidx.activity.compose.BackHandler(enabled = fullscreen) { fullscreen = false }

    val weather by produceState<Weather?>(null, camera.id) { value = viewModel.weather(camera) }

    if (fullscreen) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            CameraView(camera, Modifier.fillMaxSize())
            IconButton(
                onClick = { fullscreen = false },
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            ) {
                Icon(Icons.Filled.FullscreenExit, stringResource(R.string.fullscreen), tint = Color.White)
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(camera.displayName(lang), maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            stringResource(if (isFavorite) R.string.remove_favorite else R.string.add_favorite),
                            tint = if (isFavorite) Color(0xFFFF5252) else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = { fullscreen = true }) {
                        Icon(Icons.Filled.Fullscreen, stringResource(R.string.fullscreen))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            CameraView(
                camera,
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
            )
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(camera.displayName(lang), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(camera.region.title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                weather?.let { w -> WeatherRow(w, showDescription = lang == "ru") }
                Spacer(Modifier.height(8.dp))
                if (camera.sourceUrl == CameraRepository.KT_BASE) {
                    KtCredit()
                } else {
                    SourceCredit(camera)
                }
            }
        }
    }
}

@Composable
private fun WeatherRow(w: Weather, showDescription: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (w.iconUrl != null) {
            AsyncImage(model = w.iconUrl, contentDescription = null, modifier = Modifier.size(40.dp))
        }
        val t = w.temperature.roundToInt()
        val sign = if (t > 0) "+" else ""
        Text("$sign$t °C", style = MaterialTheme.typography.titleMedium)
        if (showDescription && w.description != null) {
            Text(
                ", ${w.description}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SourceCredit(camera: Camera) {
    val context = LocalContext.current
    Text(
        stringResource(R.string.source_credit, camera.sourceName),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.clickable(enabled = camera.sourceUrl.startsWith("http")) {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(camera.sourceUrl)))
        },
    )
}

@Composable
private fun CameraView(camera: Camera, modifier: Modifier) {
    when (camera.type) {
        StreamType.HLS -> HlsPlayer(camera.url, camera.referer, modifier)
        StreamType.IMAGE -> RefreshingImage(camera.url, camera.refreshSeconds, modifier)
    }
}

/** Снимок, который перезагружается каждые [refreshSeconds] секунд. */
@Composable
private fun RefreshingImage(url: String, refreshSeconds: Int, modifier: Modifier) {
    val context = LocalContext.current
    var tick by remember(url) { mutableIntStateOf(0) }
    LaunchedEffect(url) {
        while (true) {
            delay(refreshSeconds * 1000L)
            tick++
        }
    }
    Box(modifier.background(Color.Black)) {
        key(tick) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(url)
                    .memoryCachePolicy(CachePolicy.DISABLED)
                    .diskCachePolicy(CachePolicy.DISABLED)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun HlsPlayer(url: String, referer: String?, modifier: Modifier) {
    val context = LocalContext.current
    var buffering by remember(url) { mutableStateOf(true) }
    var failed by remember(url) { mutableStateOf(false) }

    val player = remember(url) { buildPlayer(context, url, referer) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING || state == Player.STATE_IDLE
                if (state == Player.STATE_READY) failed = false
            }

            override fun onPlayerError(error: PlaybackException) {
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    // Отстали от прямого эфира — перескакиваем к живой точке
                    player.seekToDefaultPosition()
                    player.prepare()
                } else {
                    failed = true
                    buffering = false
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Пауза, когда приложение уходит в фон
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_START -> {
                    // в прямом эфире после паузы возвращаемся к текущему моменту
                    player.seekToDefaultPosition()
                    player.play()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier.background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                    controllerShowTimeoutMs = 2500
                    setShowNextButton(false)
                    setShowPreviousButton(false)
                    setShowFastForwardButton(false)
                    setShowRewindButton(false)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    keepScreenOn = true
                }
            },
            update = { it.player = player },
            modifier = Modifier.fillMaxSize(),
        )
        if (buffering && !failed) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
        }
        if (failed) {
            Column(
                Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.stream_error), color = Color.White, textAlign = TextAlign.Center)
                Button(onClick = {
                    failed = false
                    buffering = true
                    player.seekToDefaultPosition()
                    player.prepare()
                    player.play()
                }) { Text(stringResource(R.string.retry)) }
            }
        }
    }
}

@OptIn(UnstableApi::class)
private fun buildPlayer(context: Context, url: String, referer: String?): ExoPlayer {
    val httpFactory = DefaultHttpDataSource.Factory()
        .setUserAgent(CameraRepository.USER_AGENT)
        .setDefaultRequestProperties(if (referer != null) mapOf("Referer" to referer) else emptyMap())
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(10_000)
        .setReadTimeoutMs(15_000)
    val item = MediaItem.Builder()
        .setUri(url)
        .apply { if (url.contains(".m3u8")) setMimeType(MimeTypes.APPLICATION_M3U8) }
        .build()
    return ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
        .build()
        .apply {
            setMediaItem(item)
            playWhenReady = true
            prepare()
        }
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun Activity.setFullscreen(enabled: Boolean) {
    requestedOrientation = if (enabled) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    } else {
        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (enabled) {
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}
