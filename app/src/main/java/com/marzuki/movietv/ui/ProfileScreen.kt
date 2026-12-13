package com.marzuki.movietv.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.marzuki.movietv.Brand
import com.marzuki.movietv.data.AppSettings
import com.marzuki.movietv.data.WatchHistory
import com.marzuki.movietv.ui.theme.MarzukiBlack
import com.marzuki.movietv.ui.theme.MarzukiGold
import com.marzuki.movietv.ui.theme.MarzukiSurface
import com.marzuki.movietv.ui.theme.MarzukiText
import com.marzuki.movietv.ui.theme.MarzukiTextDim
import com.marzuki.movietv.util.Intents

@Composable
fun ProfileScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    var subtitleLanguage by remember { mutableStateOf(settings.subtitleLanguage) }
    var onlyRecent by remember { mutableStateOf(settings.onlyRecent) }
    var autoRefresh by remember { mutableStateOf(settings.autoRefresh) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MarzukiBlack)
            .padding(horizontal = 52.dp, vertical = 40.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(280.dp),
        ) {
            AsyncImage(
                model = Brand.OWNER_PHOTO,
                contentDescription = Brand.OWNER_NAME,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(200.dp)
                    .clip(CircleShape)
                    .border(3.dp, MarzukiGold, CircleShape),
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = Brand.OWNER_NAME,
                style = MaterialTheme.typography.headlineMedium,
                color = MarzukiText,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = Brand.OWNER_TAGLINE,
                style = MaterialTheme.typography.bodyMedium,
                color = MarzukiTextDim,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = Brand.OWNER_SITE_LABEL,
                style = MaterialTheme.typography.labelMedium,
                color = MarzukiGold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "WhatsApp ${Brand.WHATSAPP_DISPLAY}",
                style = MaterialTheme.typography.labelMedium,
                color = MarzukiText,
            )
        }

        Spacer(Modifier.width(36.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "Profil & Kontak",
                style = MaterialTheme.typography.displaySmall,
                color = MarzukiText,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Butuh website, aplikasi Android/TV, toko online, atau branding digital? " +
                    "Langsung hubungi ${Brand.OWNER_NAME}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MarzukiTextDim,
                modifier = Modifier.widthIn(max = 720.dp),
            )

            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvButton(
                    text = "Chat WhatsApp",
                    onClick = {
                        val ok = Intents.openUrl(context, Brand.whatsappUrl())
                        if (!ok) {
                            Toast.makeText(context, "WhatsApp: ${Brand.WHATSAPP_DISPLAY}", Toast.LENGTH_LONG).show()
                        }
                    },
                )
                TvButton(
                    text = Brand.OWNER_SITE_LABEL,
                    onClick = { Intents.openUrl(context, Brand.OWNER_SITE) },
                    filled = false,
                )
                TvButton(text = "Kembali", onClick = onBack, filled = false)
            }

            Spacer(Modifier.height(26.dp))
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MarzukiSurface)
                    .padding(18.dp),
            ) {
                Text(
                    text = "Layanan",
                    style = MaterialTheme.typography.titleMedium,
                    color = MarzukiGold,
                )
                Spacer(Modifier.height(8.dp))
                Brand.services.forEach { service ->
                    Text(
                        text = "•  $service",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MarzukiText,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MarzukiSurface)
                    .padding(18.dp),
            ) {
                Text(
                    text = "Bahasa subtitle",
                    style = MaterialTheme.typography.titleMedium,
                    color = MarzukiText,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(AppSettings.LANG_ID, AppSettings.LANG_EN, AppSettings.LANG_OFF).forEach { language ->
                        TvButton(
                            text = AppSettings.label(language),
                            onClick = {
                                subtitleLanguage = language
                                settings.subtitleLanguage = language
                            },
                            filled = subtitleLanguage == language,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Dipakai saat memutar video: track subtitle dengan kode bahasa ini dipilih otomatis.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MarzukiTextDim,
                )
            }

            Spacer(Modifier.height(22.dp))
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MarzukiSurface)
                    .padding(18.dp),
            ) {
                Text(
                    text = "Katalog & tahun film",
                    style = MaterialTheme.typography.titleMedium,
                    color = MarzukiText,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvButton(
                        text = "${AppSettings.RECENT_FROM}-${AppSettings.RECENT_TO}",
                        onClick = {
                            onlyRecent = true
                            settings.onlyRecent = true
                        },
                        filled = onlyRecent,
                    )
                    TvButton(
                        text = "Semua tahun",
                        onClick = {
                            onlyRecent = false
                            settings.onlyRecent = false
                        },
                        filled = !onlyRecent,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvButton(
                        text = if (autoRefresh) "Auto perbarui: Aktif" else "Auto perbarui: Mati",
                        onClick = {
                            autoRefresh = !autoRefresh
                            settings.autoRefresh = autoRefresh
                        },
                        filled = autoRefresh,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (onlyRecent) {
                        "Katalog utama hanya menampilkan film/drama terbaru 2020–2026. " +
                            "Film klasik publik domain disembunyikan (pilih \"Semua tahun\" untuk menampilkannya)."
                    } else {
                        "Semua tahun ditampilkan, termasuk film klasik publik domain."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MarzukiTextDim,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Auto perbarui mengambil unggahan terbaru dari kanal YouTube resmi setiap 5 menit.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MarzukiTextDim,
                )
                Spacer(Modifier.height(12.dp))
                TvButton(
                    text = "Hapus riwayat menonton",
                    onClick = {
                        WatchHistory(context).clear()
                        Toast.makeText(context, "Riwayat menonton dihapus", Toast.LENGTH_SHORT).show()
                    },
                    filled = false,
                )
            }

            Spacer(Modifier.height(22.dp))
            UpdateCard()

            Spacer(Modifier.height(22.dp))
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MarzukiSurface)
                    .padding(18.dp),
            ) {
                Text(
                    text = "Tentang aplikasi",
                    style = MaterialTheme.typography.titleMedium,
                    color = MarzukiText,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${Brand.APP_NAME} v${Brand.APP_VERSION} — pemutar film & drama untuk Android TV.\n" +
                        "Memutar berkas milikmu sendiri, kartu SD/USB, dan koleksi publik domain Internet Archive. " +
                        "Aplikasi ini tidak menyediakan, mengunduh, atau menyebarkan film berhak cipta.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MarzukiTextDim,
                )
                Spacer(Modifier.height(12.dp))
                TvButton(
                    text = "Beri akses semua file (opsional)",
                    onClick = {
                        if (!Intents.openAllFilesAccess(context)) {
                            Toast.makeText(
                                context,
                                "Buka Pengaturan > Aplikasi > izin penyimpanan",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    },
                    filled = false,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Diperlukan hanya kalau subtitle .srt di folder yang sama tidak terbaca di Android 13+.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MarzukiTextDim,
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "© ${Brand.OWNER_NAME} • ${Brand.OWNER_SITE_LABEL} • WhatsApp ${Brand.WHATSAPP_DISPLAY}",
                style = MaterialTheme.typography.labelMedium,
                color = MarzukiTextDim,
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}
