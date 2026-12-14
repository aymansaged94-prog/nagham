package com.saged.nagham.data

/**
 * The other songs a listener is likely to want next.
 *
 * Everything here comes from the library on the phone: same artist first, then the
 * same album, then anything sharing a genre, and nothing is ever made up.
 */
object Similar {

    fun similarSongs(song: Song, library: List<Song>, limit: Int = 20): List<Song> {
        if (library.isEmpty()) return emptyList()
        val genres = song.genres.map { it.lowercase() }.toSet()
        val seen = LinkedHashSet<Long>()
        seen += song.id

        val result = ArrayList<Song>(limit)
        fun addAll(candidates: List<Song>) {
            candidates.forEach { candidate ->
                if (result.size >= limit) return
                if (seen.add(candidate.id)) result += candidate
            }
        }

        addAll(library.filter { it.artistOrUnknown.equals(song.artistOrUnknown, ignoreCase = true) })
        if (song.albumId != 0L) {
            addAll(library.filter { it.albumId == song.albumId })
        }
        if (genres.isNotEmpty()) {
            addAll(
                library.filter { candidate ->
                    candidate.genres.any { it.lowercase() in genres }
                },
            )
        }
        return result
    }

    /** The artist's own tracks, longest-played first is not known, so by name. */
    fun topSongs(artist: String, library: List<Song>, limit: Int = 6): List<Song> =
        library
            .filter { it.artistOrUnknown.equals(artist, ignoreCase = true) }
            .sortedBy { it.title.lowercase() }
            .take(limit)

    /** Albums by one artist, for the artist's row and for "more by". */
    fun albumsFor(artist: String, library: List<Song>): List<Long> =
        library
            .filter { it.artistOrUnknown.equals(artist, ignoreCase = true) }
            .map { it.albumId }
            .distinct()
            .take(8)
}
