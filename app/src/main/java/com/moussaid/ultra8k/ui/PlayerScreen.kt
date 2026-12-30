package com.moussaid.ultra8k.ui

import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.util.TypedValue
import android.view.KeyEvent as AndroidKeyEvent
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.moussaid.ultra8k.R
import com.moussaid.ultra8k.model.MediaSection
import com.moussaid.ultra8k.model.PlayerRequest
import com.moussaid.ultra8k.model.SubtitleSettings
import kotlinx.coroutines.delay

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    request: PlayerRequest,
    subtitles: SubtitleSettings,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var queueIndex by remember(request) { mutableIntStateOf(request.currentIndex.coerceAtLeast(0)) }
    val currentTitle = request.queue.getOrNull(queueIndex)?.name ?: request.title
    val primaryUrl = request.queue.getOrNull(queueIndex)?.streamUrl ?: request.primaryUrl
    val fallbackUrl = request.queue.getOrNull(queueIndex)?.fallbackUrl ?: request.fallbackUrl

    var activeUrl by remember(primaryUrl) { mutableStateOf(primaryUrl) }
    var triedFallback by remember(primaryUrl) { mutableStateOf(false) }
    var reconnectCount by remember(primaryUrl) { mutableIntStateOf(0) }
    var retryNonce by remember(primaryUrl) { mutableIntStateOf(0) }
    var isBuffering by remember(primaryUrl) { mutableStateOf(true) }
    var errorMessage by remember(primaryUrl) { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var showControls by remember { mutableStateOf(true) }
    var subtitleNotice by remember { mutableStateOf<String?>(null) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FILL) }
    val rootFocus = remember { FocusRequester() }

    val exoPlayer = remember {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("MOUSSAID-8K-ULTRA/1.0 (Android; ExoPlayer)")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(8000)
            .setReadTimeoutMs(14000)
        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(1000, 8000, 350, 750)
            .setTargetBufferBytes(8 * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .setLoadControl(loadControl)
            .build()
            .apply {
                playWhenReady = true
            }
    }

    LaunchedEffect(Unit) {
        runCatching { rootFocus.requestFocus() }
    }

    LaunchedEffect(subtitles) {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitles.enabled)
            .build()
    }

    LaunchedEffect(activeUrl, retryNonce) {
        if (activeUrl.isBlank()) {
            errorMessage = "URL de flux vide"
            isBuffering = false
            return@LaunchedEffect
        }
        errorMessage = null
        isBuffering = true
        exoPlayer.setMediaItem(ExoMediaItem.fromUri(activeUrl))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    DisposableEffect(exoPlayer, fallbackUrl, subtitles.enabled, primaryUrl) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                    reconnectCount = 0
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (subtitles.enabled) {
                    val hasText = tracks.groups.any { it.type == C.TRACK_TYPE_TEXT && it.length > 0 }
                    subtitleNotice = if (!hasText) "Aucun sous-titre disponible pour ce flux" else null
                } else {
                    subtitleNotice = null
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (!triedFallback && fallbackUrl.isNotBlank() && fallbackUrl != activeUrl) {
                    triedFallback = true
                    activeUrl = fallbackUrl
                    retryNonce++
                    return
                }
                if (reconnectCount < 2) {
                    reconnectCount++
                    activeUrl = if (triedFallback && primaryUrl.isNotBlank()) primaryUrl else activeUrl
                    retryNonce++
                    return
                }
                isBuffering = false
                errorMessage = "Flux temporairement indisponible. Appuyez sur Réessayer."
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        var resumeOnReturn = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    resumeOnReturn = exoPlayer.playWhenReady && exoPlayer.playerError == null
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_STOP -> {
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (resumeOnReturn && exoPlayer.playerError == null) {
                        exoPlayer.play()
                    }
                    resumeOnReturn = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    LaunchedEffect(showControls, isPlaying, errorMessage) {
        if (showControls && isPlaying && errorMessage == null) {
            delay(4000L)
            showControls = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (ev.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_INFO) {
                    showControls = !showControls
                    return@onPreviewKeyEvent true
                }
                when (ev.key) {
                    Key.Menu -> {
                        showControls = !showControls
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (!showControls && errorMessage == null) {
                            showControls = true
                            true
                        } else {
                            false
                        }
                    }
                    Key.DirectionUp -> {
                        if (!showControls && request.queue.size > 1 &&
                            (request.section == MediaSection.LIVE || request.section == MediaSection.SPORTS)
                        ) {
                            triedFallback = false
                            reconnectCount = 0
                            queueIndex = if (queueIndex - 1 < 0) request.queue.lastIndex else queueIndex - 1
                            true
                        } else false
                    }
                    Key.DirectionDown -> {
                        if (!showControls && request.queue.size > 1 &&
                            (request.section == MediaSection.LIVE || request.section == MediaSection.SPORTS)
                        ) {
                            triedFallback = false
                            reconnectCount = 0
                            queueIndex = (queueIndex + 1) % request.queue.size
                            true
                        } else false
                    }
                    Key.DirectionLeft -> {
                        if (!showControls && request.section != MediaSection.LIVE && request.section != MediaSection.SPORTS) {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10000L).coerceAtLeast(0L))
                            showControls = true
                            true
                        } else false
                    }
                    Key.DirectionRight -> {
                        if (!showControls && request.section != MediaSection.LIVE && request.section != MediaSection.SPORTS) {
                            exoPlayer.seekTo(exoPlayer.currentPosition + 10000L)
                            showControls = true
                            true
                        } else false
                    }
                    else -> false
                }
            }
            .clickable { showControls = !showControls }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    keepScreenOn = true
                    this.resizeMode = resizeMode
                }
            },
            update = { view ->
                view.resizeMode = resizeMode
                view.subtitleView?.apply {
                    visibility = if (subtitles.enabled) View.VISIBLE else View.GONE
                    setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitles.sizePt.coerceIn(12, 28).toFloat())
                    val fg = (subtitles.colorHex and 0xFFFFFFFFL).toInt()
                    val bg = (subtitles.backgroundHex and 0xFFFFFFFFL).toInt()
                    setStyle(
                        CaptionStyleCompat(
                            fg,
                            bg,
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                            AndroidColor.BLACK,
                            Typeface.DEFAULT_BOLD
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering && errorMessage == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = MoussaidColors.Gold,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        if (errorMessage != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xE6140A0B))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = errorMessage.orEmpty(),
                    color = Color(0xFFFFCCCC),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FixedFocusBox(
                        modifier = Modifier
                            .width(120.dp)
                            .height(38.dp),
                        normalBackground = Color(0xFF8A6708),
                        onClick = {
                            triedFallback = false
                            reconnectCount = 0
                            activeUrl = primaryUrl
                            retryNonce++
                            errorMessage = null
                        }
                    ) {
                        Text("Réessayer", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    FixedFocusBox(
                        modifier = Modifier
                            .width(120.dp)
                            .height(38.dp),
                        normalBackground = Color(0xFF152940),
                        onClick = onBack
                    ) {
                        Text("Retour", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (subtitleNotice != null && showControls) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 72.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC0A1828))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(text = subtitleNotice.orEmpty(), color = MoussaidColors.GoldSoft, fontSize = 12.sp)
            }
        }

        if (showControls) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xD9000000), Color.Transparent))
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FixedFocusBox(
                    modifier = Modifier
                        .width(96.dp)
                        .height(36.dp),
                    normalBackground = Color(0xCC0A1D35),
                    onClick = onBack
                ) {
                    Text("‹ Retour", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentTitle,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (activeUrl.contains(".m3u8")) "HLS" else if (activeUrl.contains(".ts")) "MPEG-TS" else "DIRECT",
                        color = MoussaidColors.Gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                FixedFocusBox(
                    modifier = Modifier
                        .width(92.dp)
                        .height(36.dp),
                    normalBackground = Color(0xCC0A1D35),
                    onClick = {
                        resizeMode = when (resizeMode) {
                            AspectRatioFrameLayout.RESIZE_MODE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            else -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        }
                    }
                ) {
                    Text(
                        text = when (resizeMode) {
                            AspectRatioFrameLayout.RESIZE_MODE_FILL -> "PLEIN"
                            AspectRatioFrameLayout.RESIZE_MODE_FIT -> "ADAPTER"
                            else -> "ZOOM"
                        },
                        color = MoussaidColors.GoldSoft,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xE0000000)))
                    )
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (request.queue.size > 1) {
                    FixedFocusBox(
                        modifier = Modifier.size(46.dp),
                        normalBackground = Color(0xCC0A1D35),
                        onClick = {
                            triedFallback = false
                            reconnectCount = 0
                            queueIndex = if (queueIndex - 1 < 0) request.queue.lastIndex else queueIndex - 1
                        }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_prev),
                            contentDescription = "Précédent",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }

                if (request.section != MediaSection.LIVE && request.section != MediaSection.SPORTS) {
                    FixedFocusBox(
                        modifier = Modifier
                            .width(64.dp)
                            .height(42.dp),
                        normalBackground = Color(0xCC0A1D35),
                        onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10000L).coerceAtLeast(0L)) }
                    ) {
                        Text("-10s", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }

                FixedFocusBox(
                    modifier = Modifier
                        .width(110.dp)
                        .height(46.dp),
                    normalBackground = Color(0xCC8A6708),
                    focusedBackground = Color(0xFFB5890E),
                    normalBorder = MoussaidColors.Gold,
                    onClick = {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    }
                ) {
                    if (isPlaying) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_pause),
                            contentDescription = "Pause",
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text("▶ LIRE", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                if (request.section != MediaSection.LIVE && request.section != MediaSection.SPORTS) {
                    Spacer(modifier = Modifier.width(12.dp))
                    FixedFocusBox(
                        modifier = Modifier
                            .width(64.dp)
                            .height(42.dp),
                        normalBackground = Color(0xCC0A1D35),
                        onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10000L) }
                    ) {
                        Text("+10s", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (request.queue.size > 1) {
                    Spacer(modifier = Modifier.width(12.dp))
                    FixedFocusBox(
                        modifier = Modifier.size(46.dp),
                        normalBackground = Color(0xCC0A1D35),
                        onClick = {
                            triedFallback = false
                            reconnectCount = 0
                            queueIndex = (queueIndex + 1) % request.queue.size
                        }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_next),
                            contentDescription = "Suivant",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
