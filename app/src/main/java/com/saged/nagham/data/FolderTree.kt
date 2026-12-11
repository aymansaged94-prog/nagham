package com.saged.nagham.data

/**
 * A folder in the music tree, with the songs directly inside it and the folders
 * below it. Built from file paths, so it works even when a file has no tags at
 * all, which is common for music collected over the years.
 */
data class FolderNode(
    val name: String,
    val path: String,
    /** Songs in this folder and in every folder below it. */
    val totalSongs: Int,
    val folders: List<FolderNode>,
    val songs: List<Song>,
)

object FolderTree {

    fun build(songs: List<Song>): FolderNode {
        val root = MutableNode(name = "", path = "")
        songs.forEach { song ->
            val segments = song.folder.split('/').filter { it.isNotBlank() }
            var current = root
            segments.forEach { segment ->
                val parent = current
                current = parent.children.getOrPut(segment) {
                    MutableNode(
                        name = segment,
                        path = if (parent.path.isEmpty()) segment else "${parent.path}/$segment",
                    )
                }
            }
            current.songs += song
        }
        return root.toNode()
    }

    private class MutableNode(val name: String, val path: String) {
        val children = linkedMapOf<String, MutableNode>()
        val songs = mutableListOf<Song>()

        fun toNode(): FolderNode {
            val folders = children.values
                .sortedBy { it.name.lowercase() }
                .map { it.toNode() }
            val sortedSongs = songs.sortedBy { it.title.lowercase() }
            return FolderNode(
                name = name,
                path = path,
                totalSongs = sortedSongs.size + folders.sumOf { it.totalSongs },
                folders = folders,
                songs = sortedSongs,
            )
        }
    }
}

/** Where a folder node sits inside the tree, used to show a breadcrumb. */
fun FolderNode.findPath(target: String): List<FolderNode>? {
    if (path == target) return listOf(this)
    folders.forEach { child ->
        child.findPath(target)?.let { return listOf(this) + it }
    }
    return null
}
