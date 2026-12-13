package com.marzuki.movietv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.marzuki.movietv.data.AppUpdate
import com.marzuki.movietv.data.UpdateInfo
import com.marzuki.movietv.ui.theme.MarzukiGold
import com.marzuki.movietv.ui.theme.MarzukiSurface
import com.marzuki.movietv.ui.theme.MarzukiText
import com.marzuki.movietv.ui.theme.MarzukiTextDim
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import java.io.File

@Composable
fun UpdateCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var checking by remember { mutableStateOf(false) }
    var release by remember { mutableStateOf<UpdateInfo?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<Int?>(null) }
    var needsPermission by remember { mutableStateOf(!AppUpdate.canInstall(context)) }
    var readiness by remember { mutableIntStateOf(0) }

    val check: () -> Unit = {
        checking = true
        error = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { AppUpdate.latestRelease() }
            }
            result.onSuccess { release = it }
            result.onFailure { error = it.message ?: "Gagal memeriksa pembaruan." }
            checking = false
        }
    }

    LaunchedEffect(readiness) { check() }

    val latest = release
    val available = latest != null && AppUpdate.isNewer(latest.version)

    Column(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MarzukiSurface)
            .padding(18.dp),
    ) {
        Text(
            text = "Pembaruan aplikasi",
            style = MaterialTheme.typography.titleMedium,
            color = MarzukiText,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Versi terpasang: v${AppUpdate.currentVersion}",
            style = MaterialTheme.typography.bodyMedium,
            color = MarzukiTextDim,
        )

        when {
            checking -> {
                Spacer(Modifier.height(10.dp))
                Text("Memeriksa pembaruan...", color = MarzukiGold, style = MaterialTheme.typography.bodyMedium)
            }

            error != null -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = error!!,
                    color = MarzukiText,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            available && latest != null -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Versi baru tersedia: v${latest.version}",
                    color = MarzukiGold,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (latest.notes.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = latest.notes.take(400),
                        color = MarzukiTextDim,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (progress ?: 0) / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MarzukiGold,
                    trackColor = MarzukiSurface,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton(
                        text = when {
                            progress != null -> "Mengunduh ${progress}%"
                            else -> "Unduh & pasang"
                        },
                        onClick = {
                            if (!AppUpdate.canInstall(context)) {
                                needsPermission = true
                                AppUpdate.openInstallPermission(context)
                            } else {
                                progress = 0
                                error = null
                                scope.launch {
                                    val result = runCatching {
                                        AppUpdate.download(context, latest.apkUrl) { percent ->
                                            progress = percent
                                        }
                                    }
                                    result.onSuccess { file: File ->
                                        progress = 100
                                        if (!AppUpdate.install(context, file)) {
                                            error = "Gagal membuka pemasang APK. Coba lagi atau pasang manual."
                                        }
                                    }
                                    result.onFailure {
                                        error = it.message ?: "Unduhan gagal."
                                        progress = null
                                    }
                                }
                            }
                        },
                    )
                    TvButton(text = "Cek ulang", onClick = { readiness++ }, filled = false)
                }
            }

            else -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Aplikasi sudah versi terbaru.",
                    color = MarzukiTextDim,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton(text = "Cek pembaruan", onClick = { readiness++ })
                }
            }
        }

        if (needsPermission) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Izinkan \"Pasang aplikasi tidak dikenal\" untuk Marzuki TV, lalu kembali ke sini.",
                color = MarzukiTextDim,
                style = MaterialTheme.typography.labelMedium,
            )
            Spacer(Modifier.height(8.dp))
            TvButton(
                text = "Buka izin pemasangan",
                onClick = { AppUpdate.openInstallPermission(context) },
                filled = false,
            )
        }
    }
}
