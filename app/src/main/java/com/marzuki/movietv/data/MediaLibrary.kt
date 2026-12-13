package com.marzuki.movietv.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import java.io.File

/**
 * Membaca koleksi film / drama yang SUDAH ada di perangkat (internal, SD card, USB).
 * Tidak mengunduh apa pun dari internet.
 */
class MediaLibrary(private val context: Context) {

    fun requiredPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    fun hasPermission(): Boolean = requiredPermissions().all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    fun hasAllFilesAccess(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

    fun scan(): List<Movie> {
        if (!hasPermission()) return emptyList()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val columns = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.SIZE,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            columns += MediaStore.Video.Media.RELATIVE_PATH
            columns += MediaStore.Video.Media.DURATION
        } else {
            columns += MediaStore.Video.Media.DATA
        }

        val result = mutableListOf<Movie>()
        val query = context.contentResolver.query(
            collection,
            columns.toTypedArray(),
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC",
        ) ?: return emptyList()

        query.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val dateIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val relativeIndex = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
            } else {
                -1
            }
            val dataIndex = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Video.Media.DATA)
            } else {
                -1
            }
            val durationIndex = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
            } else {
                -1
            }

            while (cursor.moveToNext()) {
                val size = if (sizeIndex >= 0) cursor.getLong(sizeIndex) else 0L
                if (size > 0 && size < MIN_FILE_SIZE) continue

                val id = cursor.getLong(idIndex)
                val rawName = cursor.getString(nameIndex) ?: continue
                val relativePath = if (relativeIndex >= 0) cursor.getString(relativeIndex) else null
                val dataPath = if (dataIndex >= 0) cursor.getString(dataIndex) else null

                val folder = relativePath?.trimEnd('/')?.substringAfterLast('/')
                    ?: dataPath?.substringBeforeLast('/')?.substringAfterLast('/')
                val episode = episodeNumber(rawName)

                result += Movie(
                    id = "local:$id",
                    title = prettyTitle(rawName),
                    videoUri = ContentUris.withAppendedId(collection, id).toString(),
                    kind = if (episode != null) Movie.Kind.EPISODE else Movie.Kind.MOVIE,
                    folder = folder?.ifBlank { null } ?: "Film & Drama",
                    episodeNumber = episode,
                    durationMs = if (durationIndex >= 0) cursor.getLong(durationIndex) else 0L,
                    relativePath = relativePath,
                    localPath = dataPath,
                    addedAt = if (dateIndex >= 0) cursor.getLong(dateIndex) else 0L,
                    source = Movie.Source.DEVICE,
                )
            }
        }
        return dedupe(result)
    }

    /** Cari file subtitle (.srt / .vtt) di folder yang sama dengan video. */
    fun sidecarSubtitles(movie: Movie): List<SubtitleTrack> {
        val found = mutableListOf<SubtitleTrack>()
        found += fromMediaStore(movie)
        if (found.isEmpty() && hasAllFilesAccess()) found += fromFileSystem(movie)
        return found.sortedBy { if (it.language == "id") 0 else 1 }
    }

    private fun fromMediaStore(movie: Movie): List<SubtitleTrack> {
        val selection: String
        val args: Array<String>
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relative = movie.relativePath ?: return emptyList()
            selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
            args = arrayOf(relative)
        } else {
            val directory = movie.localPath?.substringBeforeLast('/') ?: return emptyList()
            selection = "${MediaStore.MediaColumns.DATA} LIKE ?"
            args = arrayOf("$directory/%")
        }

        val filesUri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
        )
        val tracks = mutableListOf<SubtitleTrack>()
        runCatching {
            context.contentResolver.query(filesUri, projection, selection, args, null)?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val base = baseName(movie)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIndex) ?: continue
                    if (!matchesSubtitle(name, base)) continue
                    tracks += track(
                        uri = ContentUris.withAppendedId(filesUri, cursor.getLong(idIndex)).toString(),
                        fileName = name,
                    )
                }
            }
        }
        return tracks
    }

    private fun fromFileSystem(movie: Movie): List<SubtitleTrack> {
        val videoFile = movie.localPath?.let { File(it) } ?: return emptyList()
        val parent = videoFile.parentFile ?: return emptyList()
        val base = videoFile.nameWithoutExtension.lowercase()
        return parent.listFiles()?.asSequence()
            ?.filter { it.isFile && matchesSubtitle(it.name, base) }
            ?.map { track(it.toURI().toString(), it.name) }
            ?.toList()
            ?: emptyList()
    }

    private fun baseName(movie: Movie): String =
        movie.localPath?.let { File(it).nameWithoutExtension }?.lowercase()
            ?: movie.title.lowercase()

    private fun matchesSubtitle(fileName: String, base: String): Boolean {
        val lower = fileName.lowercase()
        val isSubtitle = lower.endsWith(".srt") || lower.endsWith(".vtt")
        return isSubtitle && lower.startsWith(base)
    }

    private fun track(uri: String, fileName: String): SubtitleTrack {
        val lower = fileName.lowercase()
        val language = when {
            lower.contains(".id.") || lower.contains("indo") || lower.contains("_id.") ||
                lower.contains(".id-") || lower.endsWith("id.srt") -> "id"
            lower.contains(".en.") || lower.contains("english") || lower.contains("_en.") -> "en"
            else -> "und"
        }
        return SubtitleTrack(
            uri = uri,
            language = language,
            label = fileName,
            mimeType = if (lower.endsWith(".vtt")) "text/vtt" else "application/x-subrip",
        )
    }

    private fun prettyTitle(rawName: String): String =
        rawName.substringBeforeLast('.')
            .replace(Regex("[._]+"), " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()

    private fun episodeNumber(rawName: String): Int? {
        val name = rawName.substringBeforeLast('.')
        for (pattern in EPISODE_PATTERNS) {
            val match = pattern.find(name) ?: continue
            val number = match.groupValues.getOrNull(1)?.toIntOrNull()
            if (number != null && number in 1..999) return number
        }
        return null
    }

    private fun dedupe(list: List<Movie>): List<Movie> {
        val unique = LinkedHashMap<String, Movie>()
        for (movie in list) {
            val key = "${movie.folder}|${movie.title.lowercase()}|${movie.episodeNumber ?: 0}"
            unique.putIfAbsent(key, movie)
        }
        return unique.values.toList()
    }

    companion object {
        private const val MIN_FILE_SIZE = 20L * 1024L * 1024L

        private val EPISODE_PATTERNS = listOf(
            Regex("(?i)(?:^|[\\s._\\-\\[(])(?:ep|eps|episode)[\\s._-]*(\\d{1,4})"),
            Regex("(?i)s\\d{1,2}\\s*e(\\d{1,3})"),
            Regex("第\\s*(\\d{1,4})\\s*[集话話]"),
        )
    }
}
