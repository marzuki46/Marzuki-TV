package com.marzuki.movietv.data

import android.net.Uri
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Internet Archive — hanya konten yang memang bebas/berlisensi (public domain).
 * API resmi: https://archive.org/advancedsearch.php dan /metadata/{id}
 */
object ArchiveOrg {
    private const val BASE = "https://archive.org"

    private val VIDEO_EXTENSIONS =
        listOf(".mp4", ".m4v", ".mkv", ".webm", ".mov", ".mpg", ".mpeg", ".ogv", ".avi")

    fun featureFilms(page: Int = 1, rows: Int = 40): List<Movie> {
        // format:(MPEG4) penting: tanpa filter ini banyak item rusak tanpa berkas video.
        val query = URLEncoder.encode(
            "collection:(feature_films) AND mediatype:(movies) AND format:(MPEG4)",
            "UTF-8",
        )
        val url = "$BASE/advancedsearch.php?q=$query" +
            "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=year&fl%5B%5D=description" +
            "&sort%5B%5D=downloads+desc&rows=$rows&page=$page&output=json"

        val root = JSONObject(Http.get(url))
        val docs = root.optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
        val movies = mutableListOf<Movie>()

        for (index in 0 until docs.length()) {
            val doc = docs.optJSONObject(index) ?: continue
            val identifier = doc.optString("identifier")
            if (identifier.isBlank()) continue

            val title = doc.optString("title").ifBlank { identifier }
            val year = doc.optString("year").take(4).takeIf { it.any { char -> char.isDigit() } }

            movies += Movie(
                id = "archive:$identifier",
                title = title,
                overview = clean(doc.optString("description")),
                posterUrl = "$BASE/services/img/$identifier",
                videoUri = "archive:$identifier",
                year = year,
                source = Movie.Source.ARCHIVE,
            )
        }
        return movies
    }

    fun resolve(identifier: String, fallbackTitle: String): Playable? {
        val encodedId = Uri.encode(identifier)
        val root = JSONObject(Http.get("$BASE/metadata/$encodedId"))
        val files = root.optJSONArray("files") ?: return null

        var bestName: String? = null
        var bestSize = -1L
        val subtitles = mutableListOf<SubtitleTrack>()

        for (index in 0 until files.length()) {
            val file = files.optJSONObject(index) ?: continue
            val name = file.optString("name")
            if (name.isBlank()) continue

            val lower = name.lowercase()
            val size = file.optString("size").toLongOrNull() ?: 0L

            if (VIDEO_EXTENSIONS.any { lower.endsWith(it) } && size > bestSize) {
                bestName = name
                bestSize = size
            }
            if (lower.endsWith(".srt") || lower.endsWith(".vtt")) {
                subtitles += SubtitleTrack(
                    uri = downloadUrl(identifier, name),
                    language = detectLanguage(lower),
                    label = name,
                    mimeType = if (lower.endsWith(".vtt")) "text/vtt" else "application/x-subrip",
                )
            }
        }

        val fileName = bestName ?: return null
        return Playable(
            title = fallbackTitle,
            videoUri = downloadUrl(identifier, fileName),
            subtitles = subtitles.sortedBy { if (it.language == "id") 0 else 1 },
        )
    }

    private fun downloadUrl(identifier: String, fileName: String): String =
        "$BASE/download/${Uri.encode(identifier)}/${Uri.encode(fileName)}"

    private fun detectLanguage(lowerName: String): String = when {
        lowerName.contains(".id.") || lowerName.contains(".ind.") ||
            lowerName.contains("indonesia") || lowerName.contains("_id.") -> "id"
        lowerName.contains(".en.") || lowerName.contains("english") -> "en"
        else -> "und"
    }

    private fun clean(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val text = raw
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (text.length > 300) text.take(297) + "..." else text
    }
}
