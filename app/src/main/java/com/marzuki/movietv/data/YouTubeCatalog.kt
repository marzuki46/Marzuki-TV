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
    val categories: List<String>,
)

data class Category(val slug: String, val label: String)

/** Kategori yang bisa dipilih di Home dan dibuka sebagai halaman tersendiri. */
object Categories {
    val all = listOf(
        Category("film-indonesia", "Film Indonesia"),
        Category("anak", "Anak"),
        Category("lucu", "Lucu"),
        Category("cinta", "Cinta"),
        Category("persahabatan", "Persahabatan"),
        Category("aksi", "Aksi"),
        Category("horor", "Horor"),
        Category("drama-cina", "Drama Cina"),
        Category("animasi", "Animasi"),
        Category("dokumenter", "Dokumenter"),
        Category("film", "Film"),
    )

    fun label(slug: String): String = all.firstOrNull { it.slug == slug }?.label ?: slug
}

/**
 * Kategori YouTube memakai RSS resmi YouTube (tanpa API key):
 * https://www.youtube.com/feeds/videos.xml?channel_id=...
 * Video diputar di dalam aplikasi lewat pemutar embed resmi.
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
                val categories = mutableListOf<String>()
                obj.optJSONArray("categories")?.let { list ->
                    for (i in 0 until list.length()) {
                        val slug = list.optString(i)
                        if (slug.isNotBlank()) categories += slug
                    }
                }
                if (categories.isEmpty()) {
                    obj.optString("category").takeIf { it.isNotBlank() }?.let { categories += it }
                }
                add(
                    YouTubeChannel(
                        id = id,
                        name = obj.optString("name").ifBlank { "Kanal" },
                        categories = categories,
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
                    channel to runCatching { videos(context, channel) }.getOrDefault(emptyList())
                }
            }.awaitAll()
        }

        val rows = loaded.mapNotNull { (channel, items) ->
            if (items.isEmpty()) null else CatalogRow(channel.name, items)
        }
        cache = System.currentTimeMillis() to rows
        rows
    }

    /** Semua judul pada satu kategori, diurutkan dari yang terbaru. */
    suspend fun moviesForCategory(context: Context, slug: String): List<Movie> =
        withContext(Dispatchers.IO) {
            CognitiveEngine.dedupe(
                rows(context).flatMap { it.items }
                    .filter { slug in it.categories }
                    .sortedByDescending { it.addedAt },
            )
        }

    private suspend fun videos(context: Context, channel: YouTubeChannel): List<Movie> =
        withContext(Dispatchers.IO) {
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
                // RSS menandai Shorts lewat link /shorts/<id>; video biasa lewat /watch?v=.
                val alternate = LINK.find(block)?.groupValues?.get(1).orEmpty()
                if (alternate.contains("/shorts/")) continue
                val title = decode(rawTitle)
                if (!looksLikeFullContent(title)) continue
                // Verifikasi durasi: klip/promo < 15 menit tidak dianggap film.
                if (!CognitiveEngine.isFullFilm(context, videoId, title)) continue

                movies += Movie(
                    id = "youtube:$videoId",
                    title = title,
                    overview = channel.name,
                    posterUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                    videoUri = "youtube:$videoId",
                    year = published?.take(4),
                    addedAt = published?.let(::parseInstant) ?: 0L,
                    source = Movie.Source.YOUTUBE,
                    categories = channel.categories,
                )
            }
            movies
        }

    /** Buang cuplikan/trailer/iklan supaya baris katalog berisi film & episode utuh. */
    private fun looksLikeFullContent(title: String): Boolean {
        val lower = title.lowercase()
        if (NOT_FULL_CONTENT.any { lower.contains(it) }) return false
        return NOT_FULL_WORDS.none { it.containsMatchIn(lower) }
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
    private val LINK = Regex("<link rel=\"alternate\" href=\"([^\"]+)\"")

    private val NOT_FULL_CONTENT = listOf(
        "preview", "trailer", "teaser", "highlight", "#shorts", "shorts",
        "behind the scenes", "interview", "recap", "music video",
        "live stream", "short film", "podcast", "presscon", "press conf",
        "press conference", "di bioskop", "bioskop", "official poster",
        "poster release",
    )

    private val NOT_FULL_WORDS = listOf(
        Regex("\\bost\\b"),
        Regex("\\bbts\\b"),
        Regex("\\bclips?\\b"),
        Regex("\\btalk\\b"),
        Regex("\\bposter\\b"),
    )
}
