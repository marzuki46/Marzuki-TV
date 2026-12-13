package com.marzuki.movietv.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CatalogRepository(private val context: Context) {
    private val library = MediaLibrary(context)

    suspend fun loadCatalog(includeLocal: Boolean): List<CatalogRow> = withContext(Dispatchers.IO) {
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
        rows += youtubeRows

        val archived = runCatching { ArchiveOrg.featureFilms(1) }.getOrDefault(emptyList())
        if (archived.isNotEmpty()) {
            rows += CatalogRow("Film publik domain — legal & gratis", archived)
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
