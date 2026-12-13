package com.marzuki.movietv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.marzuki.movietv.data.AppUpdate
import com.marzuki.movietv.ui.theme.MarzukiGold
import com.marzuki.movietv.ui.theme.MarzukiText
import com.marzuki.movietv.ui.theme.MarzukiTextDim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Banner pembaruan otomatis: muncul sendiri di Home begitu versi baru terdeteksi.
 * Unduhan dan pembukaan pemasang APK dilakukan langsung dari sini.
 */
@Composable
fun UpdateBanner(version: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var progress by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 52.dp, end = 52.dp, top = 18.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x33E8B44F))
            .border(1.dp, MarzukiGold, RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Versi baru v$version sudah tersedia",
                style = MaterialTheme.typography.titleMedium,
                color = MarzukiGold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message ?: "Perbarui sekarang agar film terbaru dan perbaikan langsung aktif.",
                style = MaterialTheme.typography.bodyMedium,
                color = if (message != null) MarzukiText else MarzukiTextDim,
            )
        }
        Spacer(Modifier.width(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvButton(
                text = when {
                    progress == null -> "Perbarui sekarang"
                    progress == 100 -> "Membuka pemasang..."
                    else -> "Mengunduh ${progress}%"
                },
                onClick = {
                    if (!AppUpdate.canInstall(context)) {
                        message = "Izinkan \"Pasang aplikasi tidak dikenal\" untuk Marzuki TV, lalu tekan lagi."
                        AppUpdate.openInstallPermission(context)
                    } else if (progress == null) {
                        progress = 0
                        message = null
                        scope.launch {
                            val latest = withContext(Dispatchers.IO) {
                                runCatching { AppUpdate.latestRelease() }.getOrNull()
                            }
                            if (latest == null) {
                                message = "Gagal memeriksa pembaruan. Coba lagi nanti."
                                progress = null
                                return@launch
                            }
                            val result = runCatching {
                                AppUpdate.download(context, latest.apkUrl) { percent ->
                                    progress = percent
                                }
                            }
                            result.onSuccess { file ->
                                progress = 100
                                message = "Unduhan selesai. Ikuti perintah pasang di layar."
                                if (!AppUpdate.install(context, file)) {
                                    message = "Gagal membuka pemasang APK. Coba lagi."
                                    progress = null
                                }
                            }.onFailure {
                                message = it.message ?: "Unduhan gagal."
                                progress = null
                            }
                        }
                    }
                },
            )
            TvButton(text = "Nanti", onClick = onDismiss, filled = false)
        }
    }
}
