package com.marzuki.movietv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.marzuki.movietv.data.AppSettings
import com.marzuki.movietv.data.Categories
import com.marzuki.movietv.data.CognitiveEngine
import com.marzuki.movietv.data.Movie
import com.marzuki.movietv.data.WatchHistory
import com.marzuki.movietv.data.YouTubeCatalog
import com.marzuki.movietv.ui.theme.MarzukiBlack
import com.marzuki.movietv.ui.theme.MarzukiText
import com.marzuki.movietv.ui.theme.MarzukiTextDim

/** Halaman kategori: menampilkan semua judul yang masuk kategori terpilih. */
@Composable
fun CategoryScreen(
    slug: String,
    onBack: () -> Unit,
    onPlayNow: (Movie, Long, List<Movie>) -> Unit,
) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    val history = remember { WatchHistory(context) }
    var movies by remember(slug) { mutableStateOf<List<Movie>>(emptyList()) }
    var loading by remember(slug) { mutableStateOf(true) }

    LaunchedEffect(slug) {
        loading = true
        val loaded = runCatching { YouTubeCatalog.moviesForCategory(context, slug) }
            .getOrDefault(emptyList())
        movies = if (settings.onlyRecent) {
            loaded.filter { AppSettings.isRecent(it.year) }
        } else {
            loaded
        }
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize().background(MarzukiBlack)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 52.dp, end = 52.dp, top = 34.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Kategori ${Categories.label(slug)}",
                    style = MaterialTheme.typography.displaySmall,
                    color = MarzukiText,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (loading) {
                        "Mengambil semua judul di kategori ini..."
                    } else {
                        "${movies.size} judul siap ditonton"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MarzukiTextDim,
                )
            }
            TvButton(text = "Kembali", onClick = onBack, filled = false)
        }

        Spacer(Modifier.height(18.dp))

        when {
            loading -> LoadingStrip()

            movies.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 52.dp, vertical = 12.dp)
                    .background(com.marzuki.movietv.ui.theme.MarzukiSurface)
                    .padding(24.dp),
            ) {
                Text(
                    text = "Belum ada judul di kategori ini. Coba \"Muat ulang\" di Home " +
                        "atau pilih kategori lain.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MarzukiTextDim,
                )
            }

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 182.dp),
                contentPadding = PaddingValues(horizontal = 48.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(movies, key = { it.id }) { movie ->
                    MediaCard(movie) {
                        CognitiveEngine.markWatched(context, movie)
                        onPlayNow(movie, history.positionOf(movie.id), movies)
                    }
                }
            }
        }
    }
}
