package com.marzuki.movietv.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.marzuki.movietv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val apkUrl: String,
    val notes: String,
    val publishedAt: String,
)

/**
 * Update mandiri: membaca GitHub Release terbaru dari
 * https://github.com/marzuki46/Marzuki-TV/releases
 */
object AppUpdate {
    private const val API = "https://api.github.com/repos/marzuki46/Marzuki-TV/releases/latest"

    val currentVersion: String get() = BuildConfig.VERSION_NAME

    fun latestRelease(): UpdateInfo? {
        val json = JSONObject(Http.get(API))
        val tag = json.optString("tag_name")
        if (tag.isBlank()) return null

        val assets = json.optJSONArray("assets") ?: return null
        var apkUrl: String? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                apkUrl = asset.optString("browser_download_url")
                break
            }
        }
        val url = apkUrl ?: return null

        return UpdateInfo(
            version = tag.removePrefix("v").removePrefix("V").trim(),
            apkUrl = url,
            notes = json.optString("body").trim(),
            publishedAt = json.optString("published_at"),
        )
    }

    fun isNewer(remote: String, local: String = currentVersion): Boolean =
        compareVersions(remote, local) > 0

    private fun compareVersions(remote: String, local: String): Int {
        val a = remote.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        val b = local.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        for (index in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left.compareTo(right)
        }
        return 0
    }

    suspend fun download(context: Context, url: String, onProgress: (Int) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.getExternalFilesDir(null), "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val target = File(dir, "MarzukiTV-update.apk")

            var connection: HttpURLConnection? = null
            try {
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 20000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "MarzukiTV/${BuildConfig.VERSION_NAME}")
                }
                val code = connection.responseCode
                if (code !in 200..299) error("Unduhan gagal (HTTP $code)")

                val total = connection.contentLengthLong
                connection.inputStream.use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var written = 0L
                        var read = input.read(buffer)
                        while (read != -1) {
                            output.write(buffer, 0, read)
                            written += read
                            if (total > 0) onProgress(((written * 100) / total).toInt())
                            read = input.read(buffer)
                        }
                    }
                }
                onProgress(100)
                target
            } finally {
                connection?.disconnect()
            }
        }

    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun install(context: Context, apk: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)
}
