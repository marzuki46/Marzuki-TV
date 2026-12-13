package com.marzuki.movietv.data

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Year

/**
 * Smart Cognitive Reasoning & Anti-Halusinasi.
 *
 * Mesin ini menjaga katalog tetap akurat dan tidak berulang:
 * 1. Sinkronisasi waktu aktual: tahun aktif selalu tahun berjalan (2026), tidak
 *    pernah memakai tahun lampau yang sudah tidak relevan.
 * 2. Verifikasi durasi: hanya film/episode utuh (minimal 15 menit) yang lolos.
 *    Klip, trailer, promosi, dan YouTube Shorts dibuang sebelum tampil.
 * 3. Memori topik jangka panjang: judul yang sudah ditonton disimpan dan tidak
 *    diulang sebagai rekomendasi, supaya saran selalu segar.
 * 4. Anti-duplikasi: judul dinormalisasi, lalu setiap judul hanya muncul sekali
 *    di beranda meskipun dipublikasikan di beberapa baris/kanal.
 */
object CognitiveEngine {
    const val MIN_FILM_SECONDS = 15 * 60

    private const val PREFS = "smart_engine"
    private const val KEY_DURATIONS = "durations"
    private const val KEY_WATCHED = "watched"
    private const val MAX_DURATIONS = 2000
    private const val MAX_WATCHED = 600

    private const val PLAYER_API =
        "https://www.youtube.com/youtubei/v1/player?key=AIzaSyAO_FJ2SlqU8Q4STEHLGCilw_Y9_11qcW8"
    private const val CLIENT_VERSION = "2.20241201.00.00"
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 11) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"

    private val lock = Any()

    /** Tahun berjalan, dipakai sebagai batas atas filter "terbaru". */
    fun currentYear(): Int = Year.now().value

    /** Kunci pembanding judul: huruf kecil, tanpa tanda baca, spasi dirapikan. */
    fun titleKey(title: String): String = title.lowercase()
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()

    /** Buang judul kembar; yang paling baru dipertahankan oleh pemanggil. */
    fun dedupe(movies: List<Movie>): List<Movie> {
        val seenIds = HashSet<String>()
        val seenTitles = HashSet<String>()
        return movies.filter { movie ->
            val key = titleKey(movie.title)
            val idBaru = seenIds.add(movie.id)
            val judulBaru = key.isBlank() || seenTitles.add(key)
            idBaru && judulBaru
        }
    }

    fun isFreshYear(year: String?): Boolean {
        val value = year?.toIntOrNull() ?: return false
        return value in AppSettings.RECENT_FROM..currentYear()
    }

    /** Metadata durasi yang sudah terverifikasi (detik), null kalau belum ada. */
    fun cachedDurationSeconds(context: Context, videoId: String): Int? = synchronized(lock) {
        durations(context)[videoId]
    }

    /**
     * Verifikasi durasi lewat endpoint player publik YouTube. Responsnya kecil
     * (bukan halaman watch penuh), jadi aman dipanggil untuk banyak video.
     * Hasil disimpan permanen agar refresh berikutnya tidak memanggil ulang.
     */
    fun verifyDurationSeconds(context: Context, videoId: String): Int? {
        cachedDurationSeconds(context, videoId)?.let { return it }
        val seconds = fetchDurationSeconds(videoId) ?: return null
        synchronized(lock) {
            val map = durations(context)
            map[videoId] = seconds
            trimDurations(map)
            saveDurations(context, map)
        }
        return seconds
    }

    /**
     * Lolos verifikasi kalau durasi >= 15 menit. Kalau server metadata gagal
     * dihubungi, hanya judul dengan penanda "full" yang diterima sebagai
     * cadangan supaya katalog tidak kosong total saat jaringan bermasalah.
     */
    fun isFullFilm(context: Context, videoId: String, title: String): Boolean {
        val seconds = verifyDurationSeconds(context, videoId)
        if (seconds != null) return seconds >= MIN_FILM_SECONDS

        val lower = title.lowercase()
        return STRONG_FULL_MARKERS.any { lower.contains(it) }
    }

    fun markWatched(context: Context, movie: Movie) {
        if (movie.id.isBlank()) return
        synchronized(lock) {
            val prefs = prefs(context)
            val current = prefs.getStringSet(KEY_WATCHED, emptySet())
                ?.toMutableSet() ?: mutableSetOf()
            current.add(movie.id)
            if (current.size > MAX_WATCHED) {
                val trimmed = current.toList().takeLast(MAX_WATCHED).toMutableSet()
                prefs.edit().putStringSet(KEY_WATCHED, trimmed).apply()
            } else {
                prefs.edit().putStringSet(KEY_WATCHED, current).apply()
            }
        }
    }

    fun watchedIds(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_WATCHED, emptySet())?.toSet() ?: emptySet()

    /**
     * Urutkan kandidat untuk "video berikutnya" berdasarkan kategori yang sedang
     * diputar: kanal sama paling diprioritaskan, lalu irisan kategori, lalu tahun
     * yang sama. Judul yang sudah pernah ditonton diturunkan keras supaya antrean
     * selalu segar (memori topik jangka panjang).
     */
    fun rankedByCategory(
        context: Context,
        current: Movie,
        poolSource: List<Movie>,
        limit: Int = 20,
    ): List<Movie> {
        val watched = watchedIds(context)
        val pool = dedupe(poolSource).filter { it.id != current.id }
        return pool
            .map { candidate ->
                var score = 0
                if (candidate.overview == current.overview && current.overview.isNotBlank()) {
                    score += 100
                }
                score += candidate.categories.count { it in current.categories } * 20
                if (candidate.year != null && candidate.year == current.year) score += 5
                if (candidate.id in watched) score -= 250
                candidate to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit)
            .ifEmpty { pool.sortedByDescending { it.addedAt }.take(limit) }
    }

    fun clearWatched(context: Context) {
        prefs(context).edit().remove(KEY_WATCHED).apply()
    }

    private fun fetchDurationSeconds(videoId: String): Int? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(PLAYER_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 9000
                readTimeout = 9000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Origin", "https://www.youtube.com")
            }
            val payload = JSONObject().apply {
                put(
                    "context",
                    JSONObject().put(
                        "client",
                        JSONObject().apply {
                            put("clientName", "WEB")
                            put("clientVersion", CLIENT_VERSION)
                            put("hl", "id")
                            put("gl", "ID")
                        },
                    ),
                )
                put("videoId", videoId)
            }.toString()

            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            if (connection.responseCode !in 200..299) return null
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            JSONObject(text)
                .optJSONObject("videoDetails")
                ?.optString("lengthSeconds")
                ?.toIntOrNull()
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun durations(context: Context): MutableMap<String, Int> {
        val raw = prefs(context).getString(KEY_DURATIONS, null).orEmpty()
        val result = mutableMapOf<String, Int>()
        if (raw.isNotBlank()) {
            runCatching {
                val obj = JSONObject(raw)
                obj.keys().forEach { key ->
                    val value = obj.optInt(key, -1)
                    if (value > 0) result[key] = value
                }
            }
        }
        return result
    }

    private fun saveDurations(context: Context, map: Map<String, Int>) {
        val obj = JSONObject()
        map.forEach { (key, value) -> obj.put(key, value) }
        prefs(context).edit().putString(KEY_DURATIONS, obj.toString()).apply()
    }

    private fun trimDurations(map: MutableMap<String, Int>) {
        if (map.size <= MAX_DURATIONS) return
        val keep = map.keys.toList().takeLast(MAX_DURATIONS).toSet()
        map.keys.retainAll(keep)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val STRONG_FULL_MARKERS = listOf(
        "full movie", "full film", "full episode", "film lengkap",
        "episode", "sinetron", "full comedy special",
    )
}
