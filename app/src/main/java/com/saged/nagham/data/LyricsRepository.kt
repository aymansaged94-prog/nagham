package com.saged.nagham.data

import android.content.Context
import android.os.Environment
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Finds the words for a song, in the order the design asks for:
 *
 *  1. a lyrics frame written into the audio file itself, which is an ID3 USLT
 *     frame in an MP3 or a LYRICS / UNSYNCEDLYRICS tag in a FLAC file;
 *  2. a .lrc or .txt file sitting next to the audio file with the same name;
 *  3. nothing, and the player says so in plain words.
 *
 * MediaMetadataRetriever does not expose the lyrics frame, so the tag is read out
 * of the file's own header here. Reading is bounded to the first two megabytes,
 * which is where an ID3 or FLAC tag lives, and every failure ends in "no lyrics"
 * rather than an error.
 */
class LyricsRepository(private val context: Context) {

    suspend fun load(song: Song): Lyrics? = withContext(Dispatchers.IO) {
        val fromTag = runCatching { readEmbedded(song) }
            .onFailure { Log.d(TAG, "No embedded lyrics: ${it.message}") }
            .getOrNull()
        fromTag ?: runCatching { readSidecar(song) }
            .onFailure { Log.d(TAG, "No sidecar lyrics: ${it.message}") }
            .getOrNull()
    }

    // ---------------------------------------------------------------- embedded

    private fun readEmbedded(song: Song): Lyrics? {
        val bytes = context.contentResolver.openInputStream(song.uri)?.use { stream ->
            readAtMost(stream, MAX_TAG_BYTES)
        } ?: return null
        if (bytes.size < 10) return null

        val isId3 = bytes[0] == 'I'.code.toByte() &&
            bytes[1] == 'D'.code.toByte() &&
            bytes[2] == '3'.code.toByte()
        if (isId3) return parseId3(bytes)

        val isFlac = bytes[0] == 'f'.code.toByte() &&
            bytes[1] == 'L'.code.toByte() &&
            bytes[2] == 'a'.code.toByte() &&
            bytes[3] == 'C'.code.toByte()
        if (isFlac) return parseFlac(bytes)

        return null
    }

    private fun parseId3(bytes: ByteArray): Lyrics? {
        val version = bytes[3].toInt() and 0xFF
        val flags = bytes[5].toInt() and 0xFF
        var position = 10

        // Extended header, when the tag says there is one.
        if (flags and 0x40 != 0 && position + 4 <= bytes.size) {
            val size = if (version >= 4) synchsafe(bytes, position) else readIntBigEndian(bytes, position) + 4
            position += size.coerceAtLeast(0)
        }

        val tagEnd = minOf(bytes.size, 10 + synchsafe(bytes, 6))

        while (position + 10 <= tagEnd) {
            val frameId = String(bytes, position, 4, Charsets.ISO_8859_1)
            if (frameId.isBlank() || frameId[0] == '\u0000') break

            val frameSize = if (version >= 4) {
                synchsafe(bytes, position + 4)
            } else {
                readIntBigEndian(bytes, position + 4)
            }
            val body = position + 10
            if (frameSize <= 0 || body + frameSize > bytes.size) break

            if (frameId == "USLT" || frameId == "ULT") {
                val text = decodeUslt(bytes, body, frameSize, version)
                LrcParser.parse(text)?.let { return it.copy(origin = "tag") }
            }
            position = body + frameSize
        }
        return null
    }

    /** USLT: one encoding byte, a three letter language, a description, then the words. */
    private fun decodeUslt(bytes: ByteArray, offset: Int, size: Int, version: Int): String {
        if (size < 5) return ""
        val encoding = bytes[offset].toInt() and 0xFF
        var position = offset + 4
        val end = offset + size

        when (encoding) {
            1, 2 -> {
                while (position + 1 < end &&
                    !(bytes[position] == 0.toByte() && bytes[position + 1] == 0.toByte())
                ) {
                    position += 2
                }
                position += 2
            }
            else -> {
                while (position < end && bytes[position] != 0.toByte()) position += 1
                position += 1
            }
        }
        if (position >= end) return ""

        val charset = when (encoding) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            else -> Charsets.UTF_8
        }
        val body = bytes.copyOfRange(position, end)
        if (version < 4 && encoding == 0) {
            return String(body, charset).trimEnd('\u0000', '\n', '\r', ' ')
        }
        return String(body, charset).replace("\u0000", "").trim()
    }

    private fun parseFlac(bytes: ByteArray): Lyrics? {
        var position = 4
        while (position + 4 <= bytes.size) {
            val header = bytes[position].toInt() and 0xFF
            val isLast = header and 0x80 != 0
            val type = header and 0x7F
            val length = ((bytes[position + 1].toInt() and 0xFF) shl 16) or
                ((bytes[position + 2].toInt() and 0xFF) shl 8) or
                (bytes[position + 3].toInt() and 0xFF)
            val start = position + 4
            if (start + length > bytes.size) return null

            if (type == 4) {
                val text = readVorbisComment(bytes, start, length)
                if (text != null) LrcParser.parse(text)?.let { return it.copy(origin = "tag") }
            }
            if (isLast) return null
            position = start + length
        }
        return null
    }

    private fun readVorbisComment(bytes: ByteArray, offset: Int, length: Int): String? {
        var position = offset
        val end = offset + length
        if (position + 4 > end) return null

        val vendorLength = readIntLittleEndian(bytes, position)
        position += 4 + vendorLength
        if (position + 4 > end) return null

        val count = readIntLittleEndian(bytes, position)
        position += 4

        repeat(count.coerceIn(0, 512)) {
            if (position + 4 > end) return null
            val entryLength = readIntLittleEndian(bytes, position)
            position += 4
            if (entryLength <= 0 || position + entryLength > end) return null

            val entry = String(bytes, position, entryLength, Charsets.UTF_8)
            position += entryLength

            val key = entry.substringBefore('=', "").uppercase()
            if (key == "LYRICS" || key == "UNSYNCEDLYRICS" || key == "UNSYNCED LYRICS") {
                return entry.substringAfter('=', "")
            }
        }
        return null
    }

    // ----------------------------------------------------------------- sidecar

    /**
     * A .lrc or .txt next to the song, with the same base name.
     *
     * From Android 13 the app's audio permission no longer covers text files, so
     * the read is allowed to fail: the screen then says there are no lyrics for
     * this song instead of reporting an error nobody can act on.
     */
    private fun readSidecar(song: Song): Lyrics? {
        val base = song.fileName.substringBeforeLast('.', song.fileName)
        if (base.isBlank()) return null

        val root = @Suppress("DEPRECATION") Environment.getExternalStorageDirectory().path
        val folders = buildList {
            if (song.folder.isNotBlank()) add(root + "/" + song.folder)
            add(root)
            context.getExternalFilesDir(null)?.absolutePath?.let { add(it) }
        }

        for (folder in folders) {
            for (extension in SIDECAR_EXTENSIONS) {
                val file = File(folder, "$base.$extension")
                if (!file.isFile || !file.canRead()) continue
                val text = runCatching { file.readText() }.getOrNull() ?: continue
                val lyrics = LrcParser.parse(text)
                if (lyrics != null) return lyrics.copy(origin = "file")
            }
        }
        return null
    }

    // ------------------------------------------------------------------ bytes

    private fun readAtMost(stream: java.io.InputStream, limit: Int): ByteArray {
        val buffer = ByteArray(64 * 1024)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        while (total < limit) {
            val read = stream.read(buffer, 0, minOf(buffer.size, limit - total))
            if (read <= 0) break
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    /** ID3 frame sizes are stored seven bits per byte. */
    private fun synchsafe(bytes: ByteArray, offset: Int): Int {
        if (offset + 4 > bytes.size) return 0
        return ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)
    }

    private fun readIntBigEndian(bytes: ByteArray, offset: Int): Int {
        if (offset + 4 > bytes.size) return 0
        return ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)
    }

    private fun readIntLittleEndian(bytes: ByteArray, offset: Int): Int {
        if (offset + 4 > bytes.size) return 0
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }

    private companion object {
        const val TAG = "Nova"
        const val MAX_TAG_BYTES = 2 * 1024 * 1024
        val SIDECAR_EXTENSIONS = listOf("lrc", "LRC", "txt", "TXT")
    }
}
