package com.marzuki.movietv.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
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
    onPlay: (Movie, Long) -> Unit,
) {
    val context = LocalContext.current
    val history = remember(movie.id) { WatchHistory(context) }
    val resumeAt = remember(movie.id) { history.positionOf(movie.id) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MarzukiBlack)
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

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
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
            InfoBox(movie)

            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                TvButton(
                    text = if (resumeAt > 0) "Lanjutkan ${formatTime(resumeAt)}" else "Putar sekarang",
                    onClick = { onPlay(movie, resumeAt) },
                )
                if (resumeAt > 0) {
                    TvButton(
                        text = "Dari awal",
                        onClick = { onPlay(movie, 0L) },
                        filled = false,
                    )
                }
                TvButton(text = "Kembali", onClick = onBack, filled = false)
            }
        }
    }
}

@Composable
private fun InfoBox(movie: Movie) {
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
            text = when (movie.source) {
                Movie.Source.ARCHIVE -> "Sumber: Internet Archive (koleksi publik domain / bebas lisensi)"
                Movie.Source.YOUTUBE -> "Sumber: kanal YouTube resmi — diputar di aplikasi YouTube"
                Movie.Source.DEVICE -> "Sumber: berkas pribadi di perangkat ini"
            },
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
