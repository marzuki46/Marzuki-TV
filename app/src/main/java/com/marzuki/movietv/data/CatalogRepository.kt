package com.marzuki.movietv.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CatalogRepository(private val context: Context) {
    private val library = MediaLibrary(context)

    suspend fun loadCatalog(includeLocal: Boolean, onlyRecent: Boolean = true): List<CatalogRow> =
        withContext(Dispatchers.IO) {
        val rows = mutableListOf<CatalogRow>()

        if (includeLocal) {
            val local = runCatching { library.scan() }.getOrDefault(emptyList())
            val movies = local.filter { it.kind == Movie.Kind.MOVIE }
            val episodes = local.filter { it.kind == Movie.Kind.EPISODE }

            if (movies.isNotEmpty()) {
                rows += CatalogRow("Film di perangkat", movies)
            }
            if (episodes.isNotEmpty()) {
                episodes.groupBy { it.folder ?: "Drama & Serial" }
                    .forEach { (folder, list) ->
                        rows += CatalogRow(
                            folder,
                            list.sortedBy { it.episodeNumber ?: Int.MAX_VALUE },
                        )
                    }
            }
        }

        val youtubeRows = runCatching { YouTubeCatalog.rows(context) }.getOrDefault(emptyList())
        val filteredYouTube = youtubeRows.mapNotNull { row ->
            val items = if (onlyRecent) {
                row.items.filter { AppSettings.isRecent(it.year) }
            } else {
                row.items
            }
            if (items.isEmpty()) null else CatalogRow(row.title, items)
        }.map { row ->
            CatalogRow(row.title, CognitiveEngine.dedupe(row.items.sortedByDescending { it.addedAt }))
        }

        // Anti-duplikasi lintas baris: satu judul hanya tampil sekali di Home.
        val seenTitles = mutableSetOf<String>()
        fun uniqueFrom(candidates: List<Movie>, limit: Int = 20): List<Movie> {
            val result = mutableListOf<Movie>()
            for (movie in candidates) {
                val key = CognitiveEngine.titleKey(movie.title)
                if (key.isNotBlank() && !seenTitles.add(key)) continue
                result += movie
                if (result.size >= limit) break
            }
            return result
        }

        val allItems = CognitiveEngine.dedupe(
            filteredYouTube.flatMap { it.items }.sortedByDescending { it.addedAt },
        )

        // Baris kategori lebih dulu supaya konten Indonesia dan genre pilihan
        // langsung terlihat, tanpa mengulang judul yang sama di baris lain.
        listOf("film-indonesia", "anak", "lucu", "cinta", "persahabatan").forEach { slug ->
            val items = uniqueFrom(allItems.filter { slug in it.categories })
            val minimum = if (slug == "film-indonesia") 1 else 2
            if (items.size >= minimum) {
                val title = if (slug == "film-indonesia") {
                    "Film Indonesia terbaru"
                } else {
                    Categories.label(slug)
                }
                rows += CatalogRow(title, items)
            }
        }

        filteredYouTube.forEach { row ->
            val items = uniqueFrom(row.items.sortedByDescending { it.addedAt })
            if (items.isNotEmpty()) rows += CatalogRow(row.title, items)
        }

        // Film publik domain hampir semuanya sebelum 2020. Default: hanya tampil
        // kalau pengguna memilih "Semua tahun", atau sebagai cadangan saat katalog kosong.
        val archived = runCatching { ArchiveOrg.featureFilms(1) }.getOrDefault(emptyList())
        val includeArchive = archived.isNotEmpty() && (!onlyRecent || rows.isEmpty())
        if (includeArchive) {
            rows += CatalogRow("Film klasik publik domain", archived)
        }
        rows
    }

    suspend fun resolve(movie: Movie): Playable = withContext(Dispatchers.IO) {
        if (movie.source == Movie.Source.YOUTUBE) {
            error("Video YouTube dibuka di aplikasi YouTube resmi.")
        } else if (movie.source == Movie.Source.ARCHIVE) {
            ArchiveOrg.resolve(movie.videoUri.removePrefix("archive:"), movie.title)
                ?: error("Tidak ada berkas video untuk \"${movie.title}\" di Internet Archive.")
        } else {
            Playable(
                title = movie.title,
                videoUri = movie.videoUri,
                subtitles = runCatching { library.sidecarSubtitles(movie) }
                    .getOrDefault(emptyList()),
            )
        }
    }
}
