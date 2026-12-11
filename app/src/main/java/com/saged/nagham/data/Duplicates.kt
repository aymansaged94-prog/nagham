package com.saged.nagham.data

/** What is left after duplicate copies are merged, and how many were hidden. */
data class DedupeResult(
    val visible: List<Song>,
    val hidden: List<Song>,
) {
    val hiddenCount: Int get() = hidden.size
}

/**
 * Finds the same song stored more than once.
 *
 * The key is the normalised title, the normalised artist and the duration rounded
 * to a couple of seconds. A file with no tags at all falls back to its file name
 * without the extension, which is what untagged music usually has.
 *
 * This is deliberately a cheap comparison over the list already in memory: no
 * reading of files, no hashing of contents, nothing that would slow down a scan of
 * a few thousand tracks.
 */
object Duplicates {

    /** How close two durations must be, in milliseconds, to count as the same song. */
    private const val DURATION_TOLERANCE_MS = 2_000L

    fun resolve(songs: List<Song>, hideDuplicates: Boolean): DedupeResult {
        if (!hideDuplicates || songs.size < 2) return DedupeResult(songs, emptyList())

        val best = LinkedHashMap<String, Song>()
        songs.forEach { song ->
            val key = keyOf(song)
            val current = best[key]
            if (current == null || isBetterCopy(song, current)) {
                best[key] = song
            }
        }

        val keep = best.values.mapTo(HashSet(best.size)) { it.id }
        val visible = songs.filter { it.id in keep }
        val hidden = songs.filterNot { it.id in keep }
        return DedupeResult(visible, hidden)
    }

    /** Hidden copies per folder, so the folder browser can say what it is not showing. */
    fun hiddenPerFolder(hidden: List<Song>): Map<String, Int> =
        hidden.groupingBy { it.folder }.eachCount()

    private fun keyOf(song: Song): String {
        val title = normalise(song.title)
        val artist = normalise(song.artist)
        val duration = (song.durationMs / DURATION_TOLERANCE_MS)

        // Without an artist tag there is nothing reliable to match on but the file
        // name, so that is what we use.
        val base = if (artist.isEmpty()) {
            normalise(song.fileName.substringBeforeLast('.'))
        } else {
            "$title|$artist"
        }
        return "$base|$duration"
    }

    /**
     * Which copy to keep when several match: something under Music/ first, because
     * that is where a person keeps their library, then the largest file, then the
     * newest one.
     */
    private fun isBetterCopy(candidate: Song, current: Song): Boolean {
        val candidateInMusic = candidate.folder.startsWith("Music", ignoreCase = true)
        val currentInMusic = current.folder.startsWith("Music", ignoreCase = true)
        if (candidateInMusic != currentInMusic) return candidateInMusic
        if (candidate.sizeBytes != current.sizeBytes) return candidate.sizeBytes > current.sizeBytes
        return candidate.dateAddedSeconds > current.dateAddedSeconds
    }

    /** Lower case, punctuation and repeated spaces removed, so small tag differences still match. */
    private fun normalise(value: String): String = value
        .lowercase()
        .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}
