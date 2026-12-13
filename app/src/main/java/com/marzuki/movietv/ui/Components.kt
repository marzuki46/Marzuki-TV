package com.marzuki.movietv.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.marzuki.movietv.Brand
import com.marzuki.movietv.data.Movie
import com.marzuki.movietv.ui.theme.MarzukiGold
import com.marzuki.movietv.ui.theme.MarzukiSurface
import com.marzuki.movietv.ui.theme.MarzukiSurfaceHigh
import com.marzuki.movietv.ui.theme.MarzukiText
import com.marzuki.movietv.ui.theme.MarzukiTextDim

private fun activated(event: KeyEvent): Boolean =
    event.type == KeyEventType.KeyUp &&
        (event.key == Key.DirectionCenter || event.key == Key.Enter)

@Composable
fun TvButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.05f else 1f, label = "buttonScale")
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(if (filled) MarzukiGold else Color(0x26FFFFFF))
            .border(2.dp, if (focused) Color.White else Color.Transparent, shape)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { if (activated(it)) { onClick(); true } else false }
            .pointerInput(Unit) { detectTapGestures { onClick() } }
            .padding(horizontal = 28.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = if (filled) Color(0xFF1B1204) else MarzukiText,
        )
    }
}

@Composable
fun TvChip(text: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (focused) MarzukiGold else MarzukiSurface)
            .border(
                2.dp,
                if (focused) Color.White else Color(0x22FFFFFF),
                RoundedCornerShape(50),
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { if (activated(it)) { onClick(); true } else false }
            .pointerInput(Unit) { detectTapGestures { onClick() } }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = if (focused) Color(0xFF1B1204) else MarzukiText,
        )
    }
}

/**
 * Watermark mengambang di atas video: kepala Tri Marzuki dalam lingkaran berbingkai
 * emas di samping teks MARZUKI TV. Pemanggil mengatur posisi & margin lewat modifier.
 */
@Composable
fun FloatingBrandMark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xB3000000))
            .border(1.dp, MarzukiGold.copy(alpha = 0.65f), RoundedCornerShape(50))
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = Brand.OWNER_PHOTO,
            contentDescription = Brand.OWNER_NAME,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(30.dp).clip(CircleShape),
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = "MARZUKI TV",
            style = MaterialTheme.typography.labelLarge,
            color = MarzukiGold,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun MediaCard(movie: Movie, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, label = "cardScale")

    Column(
        modifier = Modifier
            .width(188.dp)
            .padding(4.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(14.dp))
            .background(MarzukiSurface)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) MarzukiGold else Color(0x14FFFFFF),
                shape = RoundedCornerShape(14.dp),
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .onKeyEvent { if (activated(it)) { onClick(); true } else false }
            .pointerInput(Unit) { detectTapGestures { onClick() } }
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(MarzukiSurfaceHigh),
        ) {
            AsyncImage(
                model = movie.posterUrl,
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (movie.kind == Movie.Kind.EPISODE && movie.episodeNumber != null) {
                Surface(
                    color = Color(0xCC000000),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                ) {
                    Text(
                        text = "EP ${movie.episodeNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MarzukiGold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = movie.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MarzukiText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val caption = movie.year?.takeIf { it.isNotBlank() } ?: movie.folder?.takeIf { it.isNotBlank() }
        if (caption != null) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MarzukiTextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun MediaRow(
    title: String,
    movies: List<Movie>,
    onMovieClick: (Movie) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MarzukiText,
            modifier = Modifier.padding(start = 52.dp),
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(movies, key = { it.id }) { movie ->
                MediaCard(movie) { onMovieClick(movie) }
            }
        }
    }
}

@Composable
fun TopBar(
    onProfile: () -> Unit,
    onRefresh: () -> Unit,
    updateVersion: String? = null,
    status: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 52.dp, end = 52.dp, top = 26.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "MARZUKI",
            style = MaterialTheme.typography.headlineMedium,
            color = MarzukiGold,
            fontWeight = FontWeight.Black,
        )
        Text(
            text = " TV",
            style = MaterialTheme.typography.headlineMedium,
            color = MarzukiText,
            fontWeight = FontWeight.Black,
        )
        Spacer(Modifier.width(20.dp))
        Text(
            text = status ?: "Film & drama di perangkatmu",
            style = MaterialTheme.typography.bodyMedium,
            color = MarzukiTextDim,
        )
        Spacer(Modifier.weight(1f))
        if (updateVersion != null) {
            TvButton(text = "Update v$updateVersion", onClick = onProfile)
            Spacer(Modifier.width(12.dp))
        }
        TvButton(text = "Muat ulang", onClick = onRefresh, filled = false)
        Spacer(Modifier.width(12.dp))
        TvButton(text = "Profil & Update", onClick = onProfile, filled = updateVersion == null)
    }
}

@Composable
fun NoticeCard(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 52.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x33FF6B6B))
            .border(1.dp, Color(0x66FF6B6B), RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MarzukiText,
        )
    }
}

@Composable
fun LoadingStrip() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.CircularProgressIndicator(
            color = MarzukiGold,
            strokeWidth = 3.dp,
            modifier = Modifier.size(26.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = "Memuat katalog...",
            style = MaterialTheme.typography.bodyMedium,
            color = MarzukiTextDim,
        )
    }
}

@Composable
fun OwnerFooter(onOpenProfile: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 52.dp, end = 52.dp, top = 40.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MarzukiSurface)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = Brand.OWNER_PHOTO,
            contentDescription = Brand.OWNER_NAME,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(64.dp).clip(CircleShape),
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = Brand.OWNER_NAME,
                style = MaterialTheme.typography.titleMedium,
                color = MarzukiText,
            )
            Text(
                text = Brand.OWNER_TAGLINE,
                style = MaterialTheme.typography.bodyMedium,
                color = MarzukiTextDim,
            )
            Text(
                text = "WhatsApp ${Brand.WHATSAPP_DISPLAY} • ${Brand.OWNER_SITE_LABEL}",
                style = MaterialTheme.typography.labelMedium,
                color = MarzukiGold,
            )
        }
        TvButton(text = "Kontak & Profil", onClick = onOpenProfile, filled = false)
    }
}
