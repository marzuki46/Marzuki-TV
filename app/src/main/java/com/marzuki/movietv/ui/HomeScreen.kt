package com.marzuki.movietv.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.marzuki.movietv.Brand
import com.marzuki.movietv.data.AppSettings
import com.marzuki.movietv.data.CatalogRepository
import com.marzuki.movietv.data.CatalogRow
import com.marzuki.movietv.data.Categories
import com.marzuki.movietv.data.CognitiveEngine
import com.marzuki.movietv.data.MediaLibrary
import com.marzuki.movietv.data.Movie
import com.marzuki.movietv.data.WatchHistory
import com.marzuki.movietv.ui.theme.MarzukiBlack
import com.marzuki.movietv.ui.theme.MarzukiGold
import com.marzuki.movietv.ui.theme.MarzukiSurface
import com.marzuki.movietv.ui.theme.MarzukiText
import com.marzuki.movietv.ui.theme.MarzukiTextDim
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    refreshKey: Int,
    updateVersion: String? = null,
    onOpenProfile: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenDetail: (Movie) -> Unit,
    onPlayNow: (Movie, Long, List<Movie>) -> Unit,
) {
    val context = LocalContext.current
    val library = remember { MediaLibrary(context) }
    val repository = remember { CatalogRepository(context) }
    val history = remember { WatchHistory(context) }
    val settings = remember { AppSettings(context) }

    var granted by remember { mutableStateOf(library.hasPermission()) }
    var rows by remember { mutableStateOf<List<CatalogRow>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var onlyRecent by remember { mutableStateOf(settings.onlyRecent) }
    var lastUpdated by remember { mutableStateOf<String?>(null) }
    var dismissedUpdate by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        granted = library.hasPermission()
        tick++
    }

    LaunchedEffect(Unit) {
        if (!granted) permissionLauncher.launch(library.requiredPermissions())
    }

    // Auto perbarui katalog tiap 5 menit (bisa dimatikan di Profil).
    LaunchedEffect(Unit) {
        while (true) {
            delay(5 * 60 * 1000L)
            if (settings.autoRefresh) tick++
        }
    }

    LaunchedEffect(refreshKey, tick, granted) {
        onlyRecent = settings.onlyRecent
        loading = true
        error = null
        val result = runCatching { repository.loadCatalog(granted, onlyRecent) }
        result.onFailure { error = it.message ?: "Gagal memuat katalog." }
        rows = result.getOrDefault(emptyList())
        lastUpdated = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        loading = false
    }

    val resumeEntries = remember(rows, tick) { history.entries() }
    val hero = rows.firstOrNull()?.items?.firstOrNull()

    Box(modifier = Modifier.fillMaxSize().background(MarzukiBlack)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp),
        ) {
            if (updateVersion != null && dismissedUpdate != updateVersion) {
                item(key = "update-banner") {
                    UpdateBanner(
                        version = updateVersion,
                        onDismiss = { dismissedUpdate = updateVersion },
                    )
                }
            }

            item {
                TopBar(
                    onProfile = onOpenProfile,
                    onRefresh = { tick++ },
                    updateVersion = updateVersion,
                    status = lastUpdated?.let { "Film & drama terbaru • diperbarui $it" },
                )
            }

            item {
                CategoryBar(onOpenCategory = onOpenCategory)
            }

            item {
                if (hero != null) {
                    HeroBanner(
                        movie = hero,
                        onPlay = {
                            CognitiveEngine.markWatched(context, hero)
                            onPlayNow(
                                hero,
                                history.positionOf(hero.id),
                                rows.firstOrNull()?.items ?: listOf(hero),
                            )
                        },
                        onDetail = { onOpenDetail(hero) },
                    )
                } else {
                    Spacer(Modifier.height(20.dp))
                }
            }

            if (loading) item { LoadingStrip() }
            error?.let { message -> item { NoticeCard(message) } }

            if (resumeEntries.isNotEmpty()) {
                item(key = "resume") {
                    MediaRow(
                        title = "Lanjutkan menonton",
                        movies = resumeEntries.map { it.movie },
                        onMovieClick = { movie ->
                            onPlayNow(
                                movie,
                                history.positionOf(movie.id),
                                resumeEntries.map { it.movie },
                            )
                        },
                    )
                }
            }

            rows.forEach { row ->
                item(key = row.title) {
                    MediaRow(
                        title = row.title,
                        movies = row.items,
                        onMovieClick = { movie ->
                            CognitiveEngine.markWatched(context, movie)
                            onPlayNow(movie, history.positionOf(movie.id), row.items)
                        },
                    )
                }
            }

            if (!loading && rows.isEmpty()) {
                item { EmptyState(granted = granted) }
            }

            item { OwnerFooter(onOpenProfile) }
        }
    }
}

@Composable
private fun HeroBanner(
    movie: Movie,
    onPlay: () -> Unit,
    onDetail: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().height(430.dp)) {
        AsyncImage(
            model = movie.posterUrl,
            contentDescription = movie.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    listOf(
                        MarzukiBlack,
                        MarzukiBlack.copy(alpha = 0.92f),
                        MarzukiBlack.copy(alpha = 0.25f),
                        Color.Transparent,
                    ),
                ),
            ),
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, MarzukiBlack.copy(alpha = 0.85f), MarzukiBlack),
                ),
            ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 52.dp, end = 52.dp, bottom = 34.dp)
                .widthIn(max = 720.dp),
        ) {
            Text(
                text = "SIAP DITONTON",
                style = MaterialTheme.typography.labelMedium,
                color = MarzukiGold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = movie.title,
                style = MaterialTheme.typography.displaySmall,
                color = MarzukiText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (movie.overview.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = movie.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MarzukiTextDim,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                TvButton(text = "Putar", onClick = onPlay)
                TvButton(text = "Info film", onClick = onDetail, filled = false)
            }
        }
    }
}

@Composable
private fun CategoryBar(onOpenCategory: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Text(
            text = "Kategori",
            style = MaterialTheme.typography.titleLarge,
            color = MarzukiText,
            modifier = Modifier.padding(start = 52.dp),
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(Categories.all, key = { it.slug }) { category ->
                TvChip(category.label) { onOpenCategory(category.slug) }
            }
        }
    }
}

@Composable
private fun EmptyState(granted: Boolean) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 52.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MarzukiSurface)
            .padding(24.dp),
    ) {
        Text(
            text = if (granted) "Belum ada film di perangkat ini" else "Izin akses video belum diberikan",
            style = MaterialTheme.typography.titleLarge,
            color = MarzukiText,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Cara menambah koleksi legal:\n" +
                "1. Salin film / drama milikmu (MP4, MKV) ke folder Movies di perangkat, SD card, atau USB.\n" +
                "2. Letakkan subtitle di folder yang sama, misal: Film Saya (2024).id.srt\n" +
                "3. Tekan \"Muat ulang\" supaya aplikasi memindai ulang.\n\n" +
                "Baris \"Film publik domain\" tetap bisa diputar tanpa file lokal.",
            style = MaterialTheme.typography.bodyMedium,
            color = MarzukiTextDim,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvButton(
                text = "Buka profil & kontak",
                onClick = { com.marzuki.movietv.util.Intents.openUrl(context, Brand.OWNER_SITE) },
                filled = false,
            )
        }
    }
}
