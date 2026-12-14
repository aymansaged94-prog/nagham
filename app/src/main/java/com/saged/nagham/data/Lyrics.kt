package com.saged.nagham.data

/** One line of lyrics, with the moment it should light up when the song is timed. */
data class LyricLine(val atMs: Long?, val text: String)

/**
 * The words of one song.
 *
 * [synced] is true when the lines carry timestamps, which is what lets the player
 * brighten the line that is being sung and scroll the rest along.
 */
data class Lyrics(
    val lines: List<LyricLine>,
    val synced: Boolean,
    val origin: String,
) {
    val isEmpty: Boolean get() = lines.isEmpty()

    /** The index of the line that should be bright at [positionMs], or -1. */
    fun activeLine(positionMs: Long): Int {
        if (!synced) return -1
        var found = -1
        for (index in lines.indices) {
            val at = lines[index].atMs ?: continue
            if (at <= positionMs) found = index else break
        }
        return found
    }
}

/**
 * Reads the two lyric formats the app understands.
 *
 * An LRC file is one line per lyric with a [mm:ss.xx] stamp in front, and may hold
 * several stamps on one line (a chorus repeated later in the song), plus tags like
 * [ar:] or [ti:] that are not lyrics. A plain text file is the same without the
 * stamps, and is shown without highlighting.
 */
object LrcParser {

    private val TIME_TAG = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val META_TAG = Regex("""^\[[a-zA-Z#]{1,12}:[^]]*]\s*$""")

    fun parse(raw: String): Lyrics? {
        val text = raw.replace("\r\n", "\n").replace('\r', '\n')
        if (text.isBlank()) return null

        val timed = ArrayList<LyricLine>()
        val plain = ArrayList<LyricLine>()

        text.split('\n').forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            if (META_TAG.matches(line)) return@forEach

            val stamps = TIME_TAG.findAll(line).toList()
            if (stamps.isEmpty()) {
                plain += LyricLine(null, line)
                return@forEach
            }

            val first = stamps.first().range.first
            val last = stamps.last().range.last
            val body = line.removeRange(first, last + 1).trim()
            if (body.isEmpty()) return@forEach

            stamps.forEach { stamp ->
                val minutes = stamp.groupValues[1].toLongOrNull() ?: 0L
                val seconds = stamp.groupValues[2].toLongOrNull() ?: 0L
                val fraction = stamp.groupValues[3]
                val millis = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLongOrNull()?.times(100L) ?: 0L
                    2 -> fraction.toLongOrNull()?.times(10L) ?: 0L
                    else -> fraction.take(3).toLongOrNull() ?: 0L
                }
                timed += LyricLine(minutes * 60_000L + seconds * 1_000L + millis, body)
            }
        }

        if (timed.isNotEmpty()) {
            return Lyrics(timed.sortedBy { it.atMs }, synced = true, origin = "lrc")
        }
        if (plain.isNotEmpty()) {
            return Lyrics(plain, synced = false, origin = "txt")
        }
        return null
    }
}
