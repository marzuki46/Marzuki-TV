package com.marzuki.movietv.data

data class Movie(
    val id: String,
    val title: String,
    val videoUri: String,
    val overview: String = "",
    val posterUrl: String? = null,
    val year: String? = null,
    val kind: Kind = Kind.MOVIE,
    val source: Source = Source.DEVICE,
    val folder: String? = null,
    val episodeNumber: Int? = null,
    val durationMs: Long = 0L,
    val relativePath: String? = null,
    val localPath: String? = null,
    val addedAt: Long = 0L,
    val categories: List<String> = emptyList(),
) {
    enum class Kind { MOVIE, EPISODE }

    enum class Source { DEVICE, ARCHIVE, YOUTUBE }
}

data class CatalogRow(
    val title: String,
    val items: List<Movie>,
)

data class SubtitleTrack(
    val uri: String,
    val language: String,
    val label: String,
    val mimeType: String,
)

data class Playable(
    val title: String,
    val videoUri: String,
    val subtitles: List<SubtitleTrack> = emptyList(),
)
