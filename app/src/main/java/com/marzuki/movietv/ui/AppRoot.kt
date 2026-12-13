package com.marzuki.movietv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.marzuki.movietv.Brand
import com.marzuki.movietv.data.Movie
import com.marzuki.movietv.ui.theme.MarzukiBlack
import com.marzuki.movietv.ui.theme.MarzukiGold
import com.marzuki.movietv.ui.theme.MarzukiText
import com.marzuki.movietv.ui.theme.MarzukiTextDim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Splash : Screen
    data object Home : Screen
    data object Profile : Screen
    data class Category(val slug: String) : Screen
    data class Detail(val movie: Movie) : Screen
    data class Player(
        val movie: Movie,
        val startPositionMs: Long,
        val upNext: List<Movie> = emptyList(),
    ) : Screen

    data class Embed(
        val movie: Movie,
        val upNext: List<Movie> = emptyList(),
    ) : Screen
}

@Composable
fun AppRoot() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var screen by remember { mutableStateOf<Screen>(Screen.Splash) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var updateVersion by remember { mutableStateOf<String?>(null) }

    // Cek pembaruan otomatis saat aplikasi dibuka dan setiap 5 menit,
    // supaya versi baru muncul sendiri tanpa harus membuka Profil.
    LaunchedEffect(Unit) {
        while (true) {
            val info = withContext(Dispatchers.IO) {
                runCatching { com.marzuki.movietv.data.AppUpdate.latestRelease() }.getOrNull()
            }
            updateVersion = info
                ?.takeIf { com.marzuki.movietv.data.AppUpdate.isNewer(it.version) }
                ?.version
            delay(5 * 60 * 1000L)
        }
    }

    LaunchedEffect(Unit) {
        delay(1200)
        if (screen is Screen.Splash) screen = Screen.Home
    }

    BackHandler(enabled = screen !is Screen.Home) {
        screen = Screen.Home
        refreshKey++
    }

    when (val current = screen) {
        Screen.Splash -> SplashScreen()

        Screen.Home -> HomeScreen(
            refreshKey = refreshKey,
            updateVersion = updateVersion,
            onOpenProfile = { screen = Screen.Profile },
            onOpenCategory = { slug -> screen = Screen.Category(slug) },
            onOpenDetail = { movie -> screen = Screen.Detail(movie) },
            onPlayNow = { movie, position, queue ->
                if (movie.source == Movie.Source.YOUTUBE) {
                    screen = Screen.Embed(movie, queue)
                } else {
                    screen = Screen.Player(movie, position, queue)
                }
            },
        )

        Screen.Profile -> ProfileScreen(
            onBack = { screen = Screen.Home },
        )

        is Screen.Category -> CategoryScreen(
            slug = current.slug,
            onBack = { screen = Screen.Home },
            onPlayNow = { movie, position, queue ->
                com.marzuki.movietv.data.CognitiveEngine.markWatched(context, movie)
                if (movie.source == Movie.Source.YOUTUBE) {
                    screen = Screen.Embed(movie, queue)
                } else {
                    screen = Screen.Player(movie, position, queue)
                }
            },
        )

        is Screen.Detail -> DetailScreen(
            movie = current.movie,
            onBack = { screen = Screen.Home },
            onPlay = { movie, position, queue ->
                com.marzuki.movietv.data.CognitiveEngine.markWatched(context, movie)
                if (movie.source == Movie.Source.YOUTUBE) {
                    screen = Screen.Embed(movie, queue)
                } else {
                    screen = Screen.Player(movie, position, queue)
                }
            },
        )

        is Screen.Embed -> EmbedPlayerScreen(
            movie = current.movie,
            upNext = current.upNext,
            onExit = { finished -> screen = Screen.Detail(finished) },
        )

        is Screen.Player -> PlayerScreen(
            movie = current.movie,
            startPositionMs = current.startPositionMs,
            upNext = current.upNext,
            onExit = { screen = Screen.Detail(it) },
        )
    }
}

@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier.fillMaxSize().background(MarzukiBlack),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp),
        ) {
            AsyncImage(
                model = Brand.OWNER_PHOTO,
                contentDescription = Brand.OWNER_NAME,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(148.dp)
                    .clip(CircleShape)
                    .border(3.dp, MarzukiGold, CircleShape),
            )
            Spacer(Modifier.height(22.dp))
            Text(
                Brand.APP_NAME,
                style = MaterialTheme.typography.displaySmall,
                color = MarzukiGold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                Brand.OWNER_TAGLINE,
                style = MaterialTheme.typography.bodyMedium,
                color = MarzukiTextDim,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "oleh ${Brand.OWNER_NAME}",
                style = MaterialTheme.typography.titleMedium,
                color = MarzukiText,
            )
            Spacer(Modifier.height(30.dp))
            CircularProgressIndicator(
                color = MarzukiGold,
                strokeWidth = 3.dp,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}
