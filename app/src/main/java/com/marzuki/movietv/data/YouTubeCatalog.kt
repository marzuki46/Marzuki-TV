package com.marzuki.movietv.data

import android.content.Context
import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Instant

data class YouTubeChannel(
    val id: String,
    val name: String,
    val category: String,
)

/**
 * Kategori YouTube memakai RSS resmi YouTube (tanpa API key):
 * https://www.youtube.com/feeds/videos.xml?channel_id=...
 * Video dibuka di aplikasi YouTube (bukan di-embed) supaya tetap sesuai ketentuan YouTube.
 */
object YouTubeCatalog {
    private const val CACHE_MS = 2 * 60 * 1000L

    @Volatile
    private var cache: Pair<Long, List<CatalogRow>>? = null

    fun channels(context: Context): List<YouTubeChannel> {
        val raw = context.assets.open("youtube_channels.json")
            .bufferedReader()
            .use { it.readText() }
        val array = JSONObject(raw).optJSONArray("channels") ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val obj = array.optJSONObject(index) ?: continue
                val id = obj.optString("id")
                if (id.isBlank()) continue
                add(
                    YouTubeChannel(
                        id = id,
                        name = obj.optString("name").ifBlank { "YouTube" },
                        category = obj.optString("category"),
                    ),
                )
            }
        }
    }

    suspend fun rows(context: Context): List<CatalogRow> = withContext(Dispatchers.IO) {
        cache?.takeIf { System.currentTimeMillis() - it.first < CACHE_MS }?.let {
            return@withContext it.second
        }

        val channels = runCatching { channels(context) }.getOrDefault(emptyList())
        val loaded = coroutineScope {
            channels.map { channel ->
                async {
                    channel to runCatching { videos(channel) }.getOrDefault(emptyList())
                }
            }.awaitAll()
        }

        val rows = loaded.mapNotNull { (channel, items) ->
            if (items.isEmpty()) null else CatalogRow(channel.name, items)
        }
        cache = System.currentTimeMillis() to rows
        rows
    }

    private fun videos(channel: YouTubeChannel): List<Movie> {
        val body = Http.get(
            "https://www.youtube.com/feeds/videos.xml?channel_id=${channel.id}",
            timeoutMs = 15000,
        )
        val movies = mutableListOf<Movie>()
        for (entry in ENTRY.findAll(body)) {
            val block = entry.groupValues[1]
            val videoId = VIDEO_ID.find(block)?.groupValues?.get(1) ?: continue
            val rawTitle = TITLE.find(block)?.groupValues?.get(1) ?: continue
            val published = PUBLISHED.find(block)?.groupValues?.get(1)
            val title = decode(rawTitle)
            if (!looksLikeFullContent(title)) continue

            movies += Movie(
                id = "youtube:$videoId",
                title = title,
                overview = channel.name,
                posterUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                videoUri = "youtube:$videoId",
                year = published?.take(4),
                addedAt = published?.let(::parseInstant) ?: 0L,
                source = Movie.Source.YOUTUBE,
            )
        }
        return movies
    }

    /** Buang cuplikan/trailer/iklan supaya baris katalog berisi film & episode utuh. */
    private fun looksLikeFullContent(title: String): Boolean {
        val lower = title.lowercase()
        return NOT_FULL_CONTENT.none { lower.contains(it) }
    }

    private fun parseInstant(value: String): Long =
        runCatching { Instant.parse(value.trim()).toEpochMilli() }.getOrDefault(0L)

    private fun decode(value: String): String = runCatching {
        Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY).toString()
    }.getOrDefault(value)

    private val ENTRY = Regex("<entry>(.*?)</entry>", setOf(RegexOption.DOT_MATCHES_ALL))
    private val VIDEO_ID = Regex("<yt:videoId>([^<]+)</yt:videoId>")
    private val TITLE = Regex("<title>([^<]*)</title>")
    private val PUBLISHED = Regex("<published>([^<]+)</published>")

    private val NOT_FULL_CONTENT = listOf(
        "preview", "trailer", "teaser", "highlight", "#shorts", "behind the scenes",
        "interview", "recap", "music video", "ost", "clip", "live stream",
    )
}
