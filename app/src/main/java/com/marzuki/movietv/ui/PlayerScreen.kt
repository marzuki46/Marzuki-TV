@file:OptIn(UnstableApi::class)

package com.marzuki.movietv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.marzuki.movietv.data.AppSettings
import com.marzuki.movietv.data.CatalogRepository
import com.marzuki.movietv.data.Movie
import com.marzuki.movietv.data.Playable
import com.marzuki.movietv.data.WatchHistory
import com.marzuki.movietv.media.toMedia3Item
import com.marzuki.movietv.ui.theme.MarzukiBlack
import com.marzuki.movietv.ui.theme.MarzukiGold
import com.marzuki.movietv.ui.theme.MarzukiText
import com.marzuki.movietv.ui.theme.MarzukiTextDim

@Composable
fun PlayerScreen(
    movie: Movie,
    startPositionMs: Long,
    upNext: List<Movie> = emptyList(),
    onExit: (Movie) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember { CatalogRepository(context) }

    var playable by remember(movie.id) { mutableStateOf<Playable?>(null) }
    var error by remember(movie.id) { mutableStateOf<String?>(null) }
    var attempt by remember(movie.id) { mutableIntStateOf(0) }
    var current by remember(movie.id) { mutableStateOf(movie) }
    var queue by remember(movie.id) {
        mutableStateOf(upNext.filter { it.id != movie.id })
    }

    LaunchedEffect(current.id, attempt) {
        playable = null
        error = null
        try {
            playable = repository.resolve(current)
        } catch (throwable: Throwable) {
            android.util.Log.e("MarzukiTV", "Gagal resolve ${current.id}", throwable)
            val detail = throwable.message?.takeIf { it.isNotBlank() }
                ?: throwable::class.java.simpleName
            error = "$detail (${current.id})"
        }
    }

    val prepared = playable
    val failure = error

    when {
        failure != null -> MessagePanel(
            title = "Tidak bisa memutar",
            message = failure,
            onBack = { onExit(current) },
            onRetry = { attempt++ },
        )

        prepared == null -> MessagePanel(
            title = current.title,
            message = "Menyiapkan video & subtitle...",
            onBack = { onExit(current) },
        )

        else -> key(current.id) {
            PlayerBody(
                movie = current,
                playable = prepared,
                startPositionMs = if (current.id == movie.id) startPositionMs else 0L,
                onExit = onExit,
                onEnded = {
                    val next = queue.firstOrNull()
                    if (next != null) {
                        queue = queue.drop(1)
                        current = next
                    } else {
                        onExit(current)
                    }
                },
            )
        }
    }
}

@Composable
private fun PlayerBody(
    movie: Movie,
    playable: Playable,
    startPositionMs: Long,
    onExit: (Movie) -> Unit,
    onEnded: () -> Unit = {},
) {
    val context = LocalContext.current
    val history = remember { WatchHistory(context) }
    val settings = remember { AppSettings(context) }

    var subtitleLanguage by remember { mutableStateOf(settings.subtitleLanguage) }
    var playerError by remember { mutableStateOf<String?>(null) }
    val latestOnExit by rememberUpdatedState(onExit)
    val latestOnEnded by rememberUpdatedState(onEnded)

    val exoPlayer = remember(playable) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val position = runCatching { exoPlayer.currentPosition }.getOrDefault(0L)
            if (position > 0L) history.save(movie, position)
            runCatching { exoPlayer.release() }
        }
    }

    LaunchedEffect(playable) {
        exoPlayer.setMediaItem(playable.toMedia3Item(), startPositionMs.coerceAtLeast(0L))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    LaunchedEffect(subtitleLanguage) {
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        if (subtitleLanguage == AppSettings.LANG_OFF) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setPreferredTextLanguage(subtitleLanguage)
        }
        exoPlayer.trackSelectionParameters = builder.build()
        settings.subtitleLanguage = subtitleLanguage
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) latestOnEnded()
            }

            override fun onPlayerError(error: PlaybackException) {
                playerError = error.message ?: "Terjadi kesalahan saat memutar video."
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    BackHandler {
        val position = runCatching { exoPlayer.currentPosition }.getOrDefault(0L)
        if (position > 0L) history.save(movie, position)
        latestOnExit(movie)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                    controllerShowTimeoutMs = 4500
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setBackgroundColor(android.graphics.Color.BLACK)
                    isFocusable = true
                    isFocusableInTouchMode = true
                    post { requestFocus() }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        Column(modifier = Modifier.align(Alignment.TopStart).padding(28.dp)) {
            Text(
                text = movie.title,
                style = MaterialTheme.typography.titleLarge,
                color = MarzukiText,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "OK: kontrol pemutar  •  Back: simpan & keluar",
                style = MaterialTheme.typography.bodyMedium,
                color = MarzukiTextDim,
            )
        }

        Row(modifier = Modifier.align(Alignment.TopEnd).padding(20.dp)) {
            TvButton(
                text = "Subtitle: ${AppSettings.label(subtitleLanguage)}",
                onClick = { subtitleLanguage = AppSettings.next(subtitleLanguage) },
                filled = false,
            )
        }

        // Watermark mengambang kanan bawah di atas area kontrol pemutar,
        // dengan margin dari tepi kanan dan bawah.
        FloatingBrandMark(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 96.dp),
        )

        if (playable.subtitles.isEmpty()) {
            Text(
                text = "Tidak ada file subtitle eksternal terdeteksi.",
                style = MaterialTheme.typography.labelMedium,
                color = MarzukiGold,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 28.dp, bottom = 90.dp),
            )
        }

        playerError?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MarzukiText,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 28.dp, end = 28.dp, bottom = 120.dp),
            )
        }
    }
}

@Composable
private fun MessagePanel(
    title: String,
    message: String,
    onBack: () -> Unit,
    onRetry: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier.fillMaxSize().background(MarzukiBlack).padding(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (onRetry == null && message.endsWith("...")) {
                CircularProgressIndicator(color = MarzukiGold, strokeWidth = 3.dp)
            }
            Spacer(Modifier.height(20.dp))
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = MarzukiText)
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MarzukiTextDim,
            )
            Spacer(Modifier.height(24.dp))
            Row {
                TvButton(text = "Kembali", onClick = onBack, filled = false)
                if (onRetry != null) {
                    Spacer(Modifier.width(12.dp))
                    TvButton(text = "Coba lagi", onClick = onRetry)
                }
            }
        }
    }
}
