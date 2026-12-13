package com.marzuki.movietv.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Menyimpan posisi terakhir tiap film supaya muncul baris "Lanjutkan menonton". */
class WatchHistory(context: Context) {
    private val prefs = context.getSharedPreferences("watch_history", Context.MODE_PRIVATE)

    data class Entry(
        val movie: Movie,
        val positionMs: Long,
        val updatedAt: Long,
    )

    fun entries(): List<Entry> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val obj = array.optJSONObject(index) ?: continue
                    val movie = obj.optJSONObject("movie")?.let(::toMovie) ?: continue
                    add(Entry(movie, obj.optLong("positionMs"), obj.optLong("updatedAt")))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun positionOf(movieId: String): Long =
        entries().firstOrNull { it.movie.id == movieId }?.positionMs ?: 0L

    fun save(movie: Movie, positionMs: Long) {
        if (positionMs <= 0L) return
        val now = System.currentTimeMillis()
        val updated = entries().filterNot { it.movie.id == movie.id } +
            Entry(movie, positionMs, now)
        val trimmed = updated.sortedByDescending { it.updatedAt }.take(MAX_ENTRIES)

        val array = JSONArray()
        trimmed.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("positionMs", entry.positionMs)
                    put("updatedAt", entry.updatedAt)
                    put("movie", toJson(entry.movie))
                },
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    private fun toJson(movie: Movie): JSONObject = JSONObject().apply {
        put("id", movie.id)
        put("title", movie.title)
        put("videoUri", movie.videoUri)
        put("overview", movie.overview)
        put("posterUrl", movie.posterUrl.orEmpty())
        put("year", movie.year.orEmpty())
        put("kind", movie.kind.name)
        put("source", movie.source.name)
        put("folder", movie.folder.orEmpty())
        put("episodeNumber", movie.episodeNumber ?: -1)
        put("durationMs", movie.durationMs)
        put("relativePath", movie.relativePath.orEmpty())
        put("localPath", movie.localPath.orEmpty())
        put("addedAt", movie.addedAt)
    }

    private fun toMovie(obj: JSONObject): Movie = Movie(
        id = obj.optString("id"),
        title = obj.optString("title"),
        videoUri = obj.optString("videoUri"),
        overview = obj.optString("overview"),
        posterUrl = obj.optString("posterUrl").takeIf { it.isNotBlank() },
        year = obj.optString("year").takeIf { it.isNotBlank() },
        kind = runCatching { Movie.Kind.valueOf(obj.optString("kind")) }
            .getOrDefault(Movie.Kind.MOVIE),
        source = runCatching { Movie.Source.valueOf(obj.optString("source")) }
            .getOrDefault(Movie.Source.DEVICE),
        folder = obj.optString("folder").takeIf { it.isNotBlank() },
        episodeNumber = obj.optInt("episodeNumber", -1).takeIf { it > 0 },
        durationMs = obj.optLong("durationMs"),
        relativePath = obj.optString("relativePath").takeIf { it.isNotBlank() },
        localPath = obj.optString("localPath").takeIf { it.isNotBlank() },
        addedAt = obj.optLong("addedAt"),
    )

    companion object {
        private const val KEY = "entries"
        private const val MAX_ENTRIES = 15
    }
}
