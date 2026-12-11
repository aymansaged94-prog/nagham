package com.saged.nagham.ui

import com.saged.nagham.data.Song

/** Songs that share an album, ready for the album grid. */
data class AlbumGroup(
    val id: Long,
    val title: String,
    val artist: String,
    val songs: List<Song>,
)

/** Songs that share an artist name, ready for the artist list. */
data class ArtistGroup(
    val name: String,
    val songs: List<Song>,
)
