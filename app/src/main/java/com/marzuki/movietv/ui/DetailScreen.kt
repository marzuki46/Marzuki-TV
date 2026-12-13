package com.marzuki.movietv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.marzuki.movietv.data.AppSettings
import com.marzuki.movietv.data.CatalogRepository
import com.marzuki.movietv.data.Categories
import com.marzuki.movietv.data.CognitiveEngine
import com.marzuki.movietv.data.Movie
import com.marzuki.movietv.data.WatchHistory
import com.marzuki.movietv.ui.theme.MarzukiBlack
import com.marzuki.movietv.ui.theme.MarzukiGold
import com.marzuki.movietv.ui.theme.MarzukiSurface
import com.marzuki.movietv.ui.theme.MarzukiSurfaceHigh
import com.marzuki.movietv.ui.theme.MarzukiText
import com.marzuki.movietv.ui.theme.MarzukiTextDim
import java.util.Locale

@Composable
fun DetailScreen(
    movie: Movie,
    onBack: () -> Unit,
    onPlay: (Movie, Long, List<Movie>) -> Unit,
) {
    val context = LocalContext.current
    val history = remember(movie.id) { WatchHistory(context) }
    val resumeAt = remember(movie.id) { history.positionOf(movie.id) }
    var related by remember(movie.id) { mutableStateOf<List<Movie>>(emptyList()) }

    // Rekomendasi: kategori/kanal sama, judul yang sudah ditonton diturunkan
    // prioritasnya (memori topik jangka panjang) dan judul kembar dibuang.
    LaunchedEffect(movie.id) {
        if (movie.source == Movie.Source.YOUTUBE) {
            val rows = runCatching {
                CatalogRepository(context).loadCatalog(
                    includeLocal = false,
                    onlyRecent = AppSettings(context).onlyRecent,
                )
            }.getOrDefault(emptyList())
            val watched = CognitiveEngine.watchedIds(context)
            val pool = CognitiveEngine.dedupe(rows.flatMap { it.items })
                .filter { it.id != movie.id }
            related = pool
                .map { candidate ->
                    var score = 0
                    if (candidate.overview == movie.overview) score += 100
                    score += candidate.categories.count { it in movie.categories } * 20
                    if (candidate.year != null && candidate.year == movie.year) score += 5
                    if (candidate.id in watched) score -= 250
                    candidate to score
                }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .map { it.first }
                .take(14)
                .ifEmpty { pool.sortedByDescending { it.addedAt }.take(14) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MarzukiBlack)
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 52.dp, vertical = 44.dp),
        ) {
            AsyncImage(
                model = movie.posterUrl,
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(300.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MarzukiSurfaceHigh),
            )

            Spacer(Modifier.width(36.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = MarzukiText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = metaLine(movie),
                    style = MaterialTheme.typography.labelMedium,
                    color = MarzukiGold,
                )

                val genreLine = movie.categories
                    .map { Categories.label(it) }
                    .distinct()
                    .joinToString("  •  ")
                if (genreLine.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = genreLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = MarzukiTextDim,
                    )
                }

                if (movie.overview.isNotBlank()) {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = movie.overview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MarzukiTextDim,
                        modifier = Modifier.widthIn(max = 760.dp),
                    )
                }

                Spacer(Modifier.height(22.dp))
                InfoBox()

                Spacer(Modifier.height(26.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    TvButton(
                        text = if (resumeAt > 0) "Lanjutkan ${formatTime(resumeAt)}" else "Putar sekarang",
                        onClick = { onPlay(movie, resumeAt, related) },
                    )
                    if (resumeAt > 0) {
                        TvButton(
                            text = "Dari awal",
                            onClick = { onPlay(movie, 0L, related) },
                            filled = false,
                        )
                    }
                    TvButton(text = "Kembali", onClick = onBack, filled = false)
                }
            }
        }

        if (related.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 40.dp)) {
                Text(
                    text = "Rekomendasi untuk kamu",
                    style = MaterialTheme.typography.titleLarge,
                    color = MarzukiText,
                    modifier = Modifier.padding(start = 52.dp),
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(related, key = { it.id }) { item ->
                        MediaCard(item) {
                            CognitiveEngine.markWatched(context, item)
                            onPlay(item, history.positionOf(item.id), related)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoBox() {
    Column(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MarzukiSurface)
            .padding(18.dp),
    ) {
        Text(
            text = "Subtitle",
            style = MaterialTheme.typography.titleMedium,
            color = MarzukiText,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Aplikasi otomatis memilih track subtitle Indonesia (id) yang menempel di file, " +
                "lalu file .id.srt / .srt di folder yang sama. Kalau tidak ada, subtitle tidak ditampilkan.",
            style = MaterialTheme.typography.bodyMedium,
            color = MarzukiTextDim,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Video diputar langsung di dalam aplikasi ini.",
            style = MaterialTheme.typography.labelMedium,
            color = MarzukiGold,
        )
    }
}

private fun metaLine(movie: Movie): String {
    val parts = mutableListOf<String>()
    movie.year?.takeIf { it.isNotBlank() }?.let { parts += it }
    parts += when (movie.kind) {
        Movie.Kind.EPISODE -> "Episode ${movie.episodeNumber ?: "-"}"
        Movie.Kind.MOVIE -> "Film"
    }
    movie.folder?.takeIf { it.isNotBlank() }?.let { parts += it }
    if (movie.durationMs > 0) parts += formatTime(movie.durationMs)
    return parts.joinToString("  •  ")
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
