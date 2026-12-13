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
    data class Detail(val movie: Movie) : Screen
    data class Player(val movie: Movie, val startPositionMs: Long) : Screen
    data class Embed(val movie: Movie) : Screen
}

@Composable
fun AppRoot() {
    var screen by remember { mutableStateOf<Screen>(Screen.Splash) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var updateVersion by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val info = withContext(Dispatchers.IO) {
            runCatching { com.marzuki.movietv.data.AppUpdate.latestRelease() }.getOrNull()
        }
        if (info != null && com.marzuki.movietv.data.AppUpdate.isNewer(info.version)) {
            updateVersion = info.version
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
            onOpenDetail = { movie -> screen = Screen.Detail(movie) },
            onPlayNow = { movie, position ->
                if (movie.source == Movie.Source.YOUTUBE) {
                    screen = Screen.Embed(movie)
                } else {
                    screen = Screen.Player(movie, position)
                }
            },
        )

        Screen.Profile -> ProfileScreen(
            onBack = { screen = Screen.Home },
        )

        is Screen.Detail -> DetailScreen(
            movie = current.movie,
            onBack = { screen = Screen.Home },
            onPlay = { movie, position ->
                if (movie.source == Movie.Source.YOUTUBE) {
                    screen = Screen.Embed(movie)
                } else {
                    screen = Screen.Player(movie, position)
                }
            },
        )

        is Screen.Embed -> EmbedPlayerScreen(
            movie = current.movie,
            onExit = { screen = Screen.Detail(current.movie) },
        )

        is Screen.Player -> PlayerScreen(
            movie = current.movie,
            startPositionMs = current.startPositionMs,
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
